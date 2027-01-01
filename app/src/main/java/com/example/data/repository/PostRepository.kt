package com.example.data.repository

import android.util.Log
import com.example.data.firebase.FirebaseProvider
import com.example.data.model.CommentDoc
import com.example.data.model.FirestoreSanitizers
import com.example.data.model.KisaanRole
import com.example.data.model.PostDoc
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PostRepository(
    private val firestoreOverride: FirebaseFirestore? = null,
    private val firebaseAuthOverride: FirebaseAuth? = null
) {
    private val firestore: FirebaseFirestore
        get() = firestoreOverride ?: FirebaseProvider.firestore

    private val firebaseAuth: FirebaseAuth
        get() = firebaseAuthOverride ?: FirebaseProvider.auth

    private val postsCollection
        get() = firestore.collection(COLLECTION_POSTS)

    fun observePosts(limitCount: Long = 80L): Flow<List<PostDoc>> =
        postsCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { PostDoc.fromSnapshot(it) }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.e(TAG, "observePosts failed: ${error.message}", error)
                throw error
            }

    fun observeSavedPostIds(uid: String): Flow<Set<String>> {
        val cleanUid = uid.trim()
        return firestore.collection(UserRepository.COLLECTION_USERS)
            .document(cleanUid)
            .collection(SUBCOLLECTION_SAVED_POSTS)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { doc ->
                    doc.getString("postId")?.takeIf { it.isNotBlank() } ?: doc.id
                }.toSet()
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.e(TAG, "observeSavedPostIds failed for $cleanUid: ${error.message}", error)
                throw error
            }
    }

    /**
     * Checks `posts/{postId}/likes/{uid}` using point-gets (rules set `allow list: if false` on likes).
     */
    suspend fun fetchLikedPostIds(uid: String, postIds: List<String>): Set<String> {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty() || postIds.isEmpty()) return emptySet()
        val liked = mutableSetOf<String>()
        for (postId in postIds.take(40)) {
            if (!FirestoreSanitizers.isValidId(postId)) continue
            val exists = runCatching {
                postsCollection.document(postId)
                    .collection(SUBCOLLECTION_LIKES)
                    .document(cleanUid)
                    .get()
                    .await()
                    .exists()
            }.getOrDefault(false)
            if (exists) liked.add(postId)
        }
        return liked
    }

    fun observeComments(postId: String): Flow<List<CommentDoc>> {
        val cleanPostId = postId.trim()
        return postsCollection.document(cleanPostId)
            .collection(SUBCOLLECTION_COMMENTS)
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { CommentDoc.fromSnapshot(it, cleanPostId) }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.e(TAG, "observeComments failed for $cleanPostId: ${error.message}", error)
                throw error
            }
    }

    suspend fun fetchComments(postId: String): Result<List<CommentDoc>> {
        val cleanPostId = postId.trim()
        if (!FirestoreSanitizers.isValidId(cleanPostId)) return Result.success(emptyList())
        return try {
            val snap = postsCollection.document(cleanPostId)
                .collection(SUBCOLLECTION_COMMENTS)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .get()
                .await()
            Result.success(snap.documents.mapNotNull { CommentDoc.fromSnapshot(it, cleanPostId) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "fetchComments failed for $cleanPostId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun createPost(
        postId: String,
        authorName: String,
        authorRole: KisaanRole,
        authorDistrict: String,
        authorAvatarUrl: String,
        text: String,
        category: String,
        district: String,
        imageUrl: String,
        voiceUrl: String,
        voiceDurationSeconds: Int
    ): Result<String> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to publish a post."))
        val safePostId = FirestoreSanitizers.sanitizeId(postId, "post")
        val doc = PostDoc(
            postId = safePostId,
            authorUid = uid,
            authorName = authorName,
            authorRole = authorRole.firestoreValue,
            authorDistrict = authorDistrict,
            authorAvatarUrl = authorAvatarUrl,
            text = text,
            category = category,
            district = district,
            imageUrl = imageUrl,
            voiceUrl = voiceUrl,
            voiceDurationSeconds = voiceDurationSeconds
        )
        return try {
            postsCollection.document(safePostId).set(doc.toCreateMap()).await()
            Result.success(safePostId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "createPost failed at posts/$safePostId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val cleanId = postId.trim()
        if (!FirestoreSanitizers.isValidId(cleanId)) {
            return Result.failure(IllegalArgumentException("Invalid post ID."))
        }
        return try {
            postsCollection.document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "deletePost failed at posts/$cleanId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(postId: String, currentlyLiked: Boolean): Result<Boolean> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to like posts."))
        val cleanPostId = postId.trim()
        if (!FirestoreSanitizers.isValidId(cleanPostId)) {
            return Result.failure(IllegalArgumentException("Invalid post ID."))
        }
        val postRef = postsCollection.document(cleanPostId)
        val likeRef = postRef.collection(SUBCOLLECTION_LIKES).document(uid)

        return try {
            val likeSnap = likeRef.get().await()
            val actuallyLiked = likeSnap.exists()
            val batch = firestore.batch()
            if (!actuallyLiked) {
                batch.set(
                    likeRef,
                    mapOf(
                        "uid" to uid,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(postRef, "likeCount", FieldValue.increment(1L))
            } else {
                batch.delete(likeRef)
                batch.update(postRef, "likeCount", FieldValue.increment(-1L))
            }
            batch.commit().await()
            Result.success(!actuallyLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "toggleLike failed at posts/$cleanPostId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun toggleSavePost(postId: String, currentlySaved: Boolean): Result<Boolean> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to save posts."))
        val cleanPostId = postId.trim()
        if (!FirestoreSanitizers.isValidId(cleanPostId)) {
            return Result.failure(IllegalArgumentException("Invalid post ID."))
        }
        val savedRef = firestore.collection(UserRepository.COLLECTION_USERS)
            .document(uid)
            .collection(SUBCOLLECTION_SAVED_POSTS)
            .document(cleanPostId)

        return try {
            if (currentlySaved) {
                savedRef.delete().await()
                Result.success(false)
            } else {
                savedRef.set(
                    mapOf(
                        "postId" to cleanPostId,
                        "savedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "toggleSavePost failed for $cleanPostId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        postId: String,
        parentCommentId: String?,
        authorName: String,
        authorRole: KisaanRole,
        authorDistrict: String,
        text: String
    ): Result<String> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to comment."))
        val cleanPostId = postId.trim()
        if (!FirestoreSanitizers.isValidId(cleanPostId)) {
            return Result.failure(IllegalArgumentException("Invalid post ID."))
        }
        val cleanText = text.trim().take(1000)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Comment text cannot be empty."))
        }

        val commentId = FirestoreSanitizers.sanitizeId(null, if (parentCommentId == null) "c" else "r")
        val postRef = postsCollection.document(cleanPostId)
        val commentRef = postRef.collection(SUBCOLLECTION_COMMENTS).document(commentId)
        val doc = CommentDoc(
            commentId = commentId,
            postId = cleanPostId,
            parentCommentId = parentCommentId,
            authorUid = uid,
            authorName = authorName,
            authorRole = authorRole.firestoreValue,
            authorDistrict = authorDistrict,
            text = cleanText
        )

        return try {
            val batch = firestore.batch()
            batch.set(commentRef, doc.toCreateMap())
            batch.update(postRef, "commentCount", FieldValue.increment(1L))
            batch.commit().await()
            Result.success(commentId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "addComment failed at posts/$cleanPostId/comments/$commentId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun toggleCommentLike(postId: String, commentId: String, increment: Boolean): Result<Unit> {
        val cleanPostId = postId.trim()
        val cleanCommentId = commentId.trim()
        if (!FirestoreSanitizers.isValidId(cleanPostId) || !FirestoreSanitizers.isValidId(cleanCommentId)) {
            return Result.failure(IllegalArgumentException("Invalid post or comment ID."))
        }
        return try {
            postsCollection.document(cleanPostId)
                .collection(SUBCOLLECTION_COMMENTS)
                .document(cleanCommentId)
                .update("likeCount", FieldValue.increment(if (increment) 1L else -1L))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "toggleCommentLike failed at posts/$cleanPostId/comments/$cleanCommentId: ${e.message}", e)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_POSTS = "posts"
        const val SUBCOLLECTION_COMMENTS = "comments"
        const val SUBCOLLECTION_LIKES = "likes"
        const val SUBCOLLECTION_SAVED_POSTS = "savedPosts"
        private const val TAG = "PostRepository"
    }
}
