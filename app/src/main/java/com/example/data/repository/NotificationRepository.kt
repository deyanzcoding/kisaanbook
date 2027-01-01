package com.example.data.repository

import android.util.Log
import com.example.data.firebase.FirebaseProvider
import com.example.data.model.FirestoreSanitizers
import com.example.data.model.NotificationDoc
import com.example.model.NotificationItem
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

class NotificationRepository(
    private val firestoreOverride: FirebaseFirestore? = null,
    private val firebaseAuthOverride: FirebaseAuth? = null
) {
    private val firestore: FirebaseFirestore
        get() = firestoreOverride ?: FirebaseProvider.firestore

    private val firebaseAuth: FirebaseAuth
        get() = firebaseAuthOverride ?: FirebaseProvider.auth

    private val notificationsCollection
        get() = firestore.collection(COLLECTION_NOTIFICATIONS)

    /**
     * Always scopes query with `.whereEqualTo("recipientUid", recipientUid)` to comply
     * with `allow list: if isSignedIn() && resource.data.recipientUid == request.auth.uid;`.
     */
    fun observeUserNotifications(recipientUid: String, limitCount: Long = 100L): Flow<List<NotificationDoc>> {
        val cleanUid = recipientUid.trim()
        return notificationsCollection
            .whereEqualTo("recipientUid", cleanUid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { NotificationDoc.fromSnapshot(it) }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.e(TAG, "observeUserNotifications failed for $cleanUid: ${error.message}", error)
                throw error
            }
    }

    suspend fun createNotification(
        item: NotificationItem,
        recipientUid: String? = null
    ): Result<String> {
        val currentUid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to store notifications."))
        val targetRecipient = recipientUid?.trim()?.takeIf { it.isNotEmpty() } ?: currentUid
        val safeId = FirestoreSanitizers.sanitizeId(item.id, "notif")
        val doc = NotificationDoc(
            notificationId = safeId,
            recipientUid = targetRecipient,
            actorUid = currentUid,
            actorName = item.actorName,
            type = item.type.name,
            category = item.category.uppercase(),
            title = item.title,
            titleEn = item.titleEn,
            titlePs = item.titlePs,
            message = item.message,
            messageEn = item.messageEn,
            messagePs = item.messagePs,
            targetId = item.targetPostId?.takeIf { FirestoreSanitizers.isValidId(it) },
            isRead = false
        )
        return try {
            notificationsCollection.document(safeId).set(doc.toCreateMap()).await()
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "createNotification failed for $safeId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun markAsRead(notificationId: String): Result<Unit> {
        val cleanId = notificationId.trim()
        if (!FirestoreSanitizers.isValidId(cleanId)) return Result.success(Unit)
        return try {
            notificationsCollection.document(cleanId)
                .update(
                    mapOf(
                        "isRead" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "markAsRead failed for $cleanId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun markAllAsRead(notificationIds: List<String>): Result<Unit> {
        val validIds = notificationIds.filter { FirestoreSanitizers.isValidId(it) }
        if (validIds.isEmpty()) return Result.success(Unit)
        return try {
            val batch = firestore.batch()
            validIds.take(450).forEach { id ->
                batch.update(
                    notificationsCollection.document(id),
                    mapOf(
                        "isRead" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "markAllAsRead failed: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        val cleanId = notificationId.trim()
        if (!FirestoreSanitizers.isValidId(cleanId)) return Result.success(Unit)
        return try {
            notificationsCollection.document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "deleteNotification failed for $cleanId: ${e.message}", e)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_NOTIFICATIONS = "notifications"
        private const val TAG = "NotificationRepository"
    }
}
