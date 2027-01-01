package com.example.data.repository

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.firebase.FirebaseProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StorageRepository(
    private val storageOverride: FirebaseStorage? = null,
    private val firebaseAuthOverride: FirebaseAuth? = null
) {
    private val storage: FirebaseStorage
        get() = storageOverride ?: FirebaseProvider.storage

    private val firebaseAuth: FirebaseAuth
        get() = firebaseAuthOverride ?: FirebaseProvider.auth
    suspend fun uploadAvatar(context: Context, localOrRemoteUri: String): Result<String> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to upload avatar."))
        return uploadMediaUri(
            context = context,
            uriString = localOrRemoteUri,
            storagePath = "avatars/$uid/avatar_${UUID.randomUUID()}.jpg",
            contentType = "image/jpeg"
        )
    }

    suspend fun uploadPostImage(
        context: Context,
        postId: String,
        localOrRemoteUri: String
    ): Result<String> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to upload post image."))
        return uploadMediaUri(
            context = context,
            uriString = localOrRemoteUri,
            storagePath = "posts/$uid/$postId/image_${UUID.randomUUID()}.jpg",
            contentType = "image/jpeg"
        )
    }

    suspend fun uploadPostVoice(
        context: Context,
        postId: String,
        localOrRemoteUri: String
    ): Result<String> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to upload voice note."))
        return uploadMediaUri(
            context = context,
            uriString = localOrRemoteUri,
            storagePath = "posts/$uid/$postId/voice_${UUID.randomUUID()}.m4a",
            contentType = "audio/mp4"
        )
    }

    suspend fun uploadProductImage(
        context: Context,
        productId: String,
        localOrRemoteUri: String
    ): Result<String> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to upload product image."))
        return uploadMediaUri(
            context = context,
            uriString = localOrRemoteUri,
            storagePath = "products/$uid/$productId/image_${UUID.randomUUID()}.jpg",
            contentType = "image/jpeg"
        )
    }

    private suspend fun uploadMediaUri(
        context: Context,
        uriString: String,
        storagePath: String,
        contentType: String
    ): Result<String> {
        val clean = uriString.trim()
        if (clean.isEmpty()) return Result.success("")
        if (clean.startsWith("https://", ignoreCase = false)) return Result.success(clean)
        if (!clean.startsWith("content://") && !clean.startsWith("file://")) {
            return Result.success("")
        }

        return try {
            val uri = Uri.parse(clean)
            val resolvedType = context.contentResolver.getType(uri) ?: contentType
            val metadata = StorageMetadata.Builder()
                .setContentType(resolvedType)
                .build()
            val ref = storage.reference.child(storagePath)
            ref.putFile(uri, metadata).await()
            val downloadUrl = ref.downloadUrl.await().toString()
            Result.success(downloadUrl)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Storage upload failed at [$storagePath]: ${e.message}", e)
            Result.failure(e)
        }
    }

    private companion object {
        const val TAG = "StorageRepository"
    }
}
