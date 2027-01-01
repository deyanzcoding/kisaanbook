package com.example.data.repository

import android.util.Log
import com.example.data.firebase.FirebaseProvider
import com.example.data.model.KisaanRole
import com.example.data.model.UserProfile
import com.example.data.model.UserProfileUpdate
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

enum class FirestoreOperationType {
    CREATE,
    UPDATE,
    GET,
    SUBSCRIBE
}

class UserRepository(
    private val firestore: FirebaseFirestore = FirebaseProvider.firestore,
    private val firebaseAuth: FirebaseAuth = FirebaseProvider.auth
) {
    private val usersCollection
        get() = firestore.collection(COLLECTION_USERS)

    private fun handleFirestoreError(
        error: Throwable,
        operation: FirestoreOperationType,
        path: String
    ) {
        Log.e(
            TAG,
            "Firestore $operation failed at [$path] uid=${firebaseAuth.currentUser?.uid ?: "none"}: ${error.message}",
            error
        )
    }

    /**
     * Checks `users/{uid}` first:
     * - If the document exists, loads and returns the existing profile without duplicating or overwriting.
     * - If the document does not exist, creates it using Google account details + server timestamps.
     */
    suspend fun ensureOrLoadUserProfile(
        firebaseUser: FirebaseUser,
        preferredDisplayName: String? = null
    ): Result<UserProfile> {
        val uid = firebaseUser.uid.trim()
        if (uid.isEmpty()) {
            return Result.failure(IllegalStateException("Authenticated user UID is empty."))
        }
        val path = "$COLLECTION_USERS/$uid"
        val docRef = usersCollection.document(uid)

        return try {
            val existingSnapshot = docRef.get().await()
            if (existingSnapshot.exists()) {
                val loaded = existingSnapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: UserProfile(
                    uid = uid,
                    name = preferredDisplayName?.trim()?.takeIf { it.isNotBlank() }
                        ?: firebaseUser.displayName?.trim().orEmpty(),
                    email = firebaseUser.email?.trim().orEmpty(),
                    profileImageUrl = firebaseUser.photoUrl?.toString().orEmpty()
                )
                val normalized = loaded.copy(
                    uid = loaded.uid.ifBlank { uid },
                    name = loaded.name.ifBlank {
                        preferredDisplayName?.trim()?.takeIf { it.isNotBlank() }
                            ?: firebaseUser.displayName?.trim().orEmpty()
                                .ifBlank { firebaseUser.email?.substringBefore("@").orEmpty() }
                                .ifBlank { "Kisaan User" }
                    },
                    email = loaded.email.ifBlank { firebaseUser.email?.trim().orEmpty() },
                    profileImageUrl = loaded.profileImageUrl.ifBlank { firebaseUser.photoUrl?.toString().orEmpty() }
                )
                Result.success(normalized)
            } else {
                val googleEmail = firebaseUser.email?.trim().orEmpty()
                val resolvedName = preferredDisplayName?.trim()?.takeIf { it.isNotBlank() }
                    ?: firebaseUser.displayName?.trim().orEmpty()
                        .ifBlank { googleEmail.substringBefore("@").ifBlank { "Kisaan User" } }
                val googleName = resolvedName.take(100)
                val googlePhoto = firebaseUser.photoUrl?.toString()?.trim().orEmpty().take(1000)

                val initialProfile = UserProfile(
                    uid = uid,
                    name = googleName,
                    email = googleEmail,
                    role = KisaanRole.FARMER.firestoreValue,
                    province = "",
                    district = "",
                    village = "",
                    mainCrops = emptyList(),
                    experienceYears = 0,
                    bio = "",
                    profileImageUrl = googlePhoto
                )
                docRef.set(initialProfile.toCreateMap()).await()
                val createdSnapshot = runCatching { docRef.get().await() }.getOrNull()
                val createdProfile = createdSnapshot?.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ) ?: initialProfile
                Result.success(createdProfile)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> {
        val cleanUid = uid.trim()
        val path = "$COLLECTION_USERS/$cleanUid"
        return usersCollection.document(cleanUid)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) {
                    null
                } else {
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                handleFirestoreError(error, FirestoreOperationType.SUBSCRIBE, path)
                throw error
            }
    }

    suspend fun getUserProfile(uid: String): Result<UserProfile?> {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) return Result.success(null)
        val path = "$COLLECTION_USERS/$cleanUid"
        return try {
            val snapshot = usersCollection.document(cleanUid).get().await()
            val profile = if (snapshot.exists()) {
                snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            } else {
                null
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.GET, path)
            Result.failure(e)
        }
    }

    /**
     * Updates mutable profile fields while preserving immutable `uid`, `email`, and `createdAt`.
     * Rejects any attempt to assign an Admin role.
     */
    suspend fun updateUserProfile(uid: String, update: UserProfileUpdate): Result<UserProfile> {
        val cleanUid = uid.trim()
        if (cleanUid.isEmpty()) {
            return Result.failure(IllegalArgumentException("Cannot update profile without a user ID."))
        }
        if (KisaanRole.isForbiddenAdminRole(update.role.firestoreValue)) {
            return Result.failure(SecurityException("Users cannot assign themselves an Admin role."))
        }

        val cleanName = update.name.trim().take(100)
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Name cannot be empty."))
        }
        val cleanProvince = update.province.trim().take(80)
        val cleanDistrict = update.district.trim().take(80)
        val cleanVillage = update.village.trim().take(100)
        val cleanCrops = update.mainCrops
            .map { it.trim().take(60) }
            .filter { it.isNotEmpty() }
            .take(15)
        val cleanExperience = update.experienceYears.coerceIn(0, 100)
        val cleanBio = update.bio.trim().take(500)
        val cleanImage = com.example.data.model.FirestoreSanitizers.sanitizeHttpsUrl(update.profileImageUrl)

        val path = "$COLLECTION_USERS/$cleanUid"
        val docRef = usersCollection.document(cleanUid)

        val patch = mapOf<String, Any>(
            "name" to cleanName,
            "role" to update.role.firestoreValue,
            "province" to cleanProvince,
            "district" to cleanDistrict,
            "village" to cleanVillage,
            "mainCrops" to cleanCrops,
            "experienceYears" to cleanExperience,
            "bio" to cleanBio,
            "profileImageUrl" to cleanImage,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            docRef.update(patch).await()
            val refreshed = docRef.get().await().toObject(
                UserProfile::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: UserProfile(
                uid = cleanUid,
                name = cleanName,
                role = update.role.firestoreValue,
                province = cleanProvince,
                district = cleanDistrict,
                village = cleanVillage,
                mainCrops = cleanCrops,
                experienceYears = cleanExperience,
                bio = cleanBio,
                profileImageUrl = cleanImage
            )
            Result.success(refreshed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, FirestoreOperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_USERS = "users"
        private const val TAG = "UserRepository"
    }
}
