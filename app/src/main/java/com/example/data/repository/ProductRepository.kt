package com.example.data.repository

import android.util.Log
import com.example.data.firebase.FirebaseProvider
import com.example.data.model.FirestoreSanitizers
import com.example.data.model.ProductContactDoc
import com.example.data.model.ProductDoc
import com.example.model.MachineryDetails
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ProductRepository(
    private val firestoreOverride: FirebaseFirestore? = null,
    private val firebaseAuthOverride: FirebaseAuth? = null
) {
    private val firestore: FirebaseFirestore
        get() = firestoreOverride ?: FirebaseProvider.firestore

    private val firebaseAuth: FirebaseAuth
        get() = firebaseAuthOverride ?: FirebaseProvider.auth

    private val productsCollection
        get() = firestore.collection(COLLECTION_PRODUCTS)

    /**
     * Streams active public marketplace listings.
     * Note: `sellerPhone` is intentionally NOT stored in `products/{productId}`.
     */
    fun observeActiveProducts(limitCount: Long = 100L): Flow<List<ProductDoc>> =
        productsCollection
            .whereEqualTo("status", "active")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { ProductDoc.fromSnapshot(it) }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.e(TAG, "observeActiveProducts failed: ${error.message}", error)
                throw error
            }

    /**
     * Reads `products/{productId}/contact/details`.
     * Strictly gated to authenticated Firebase users both client-side and in Firestore Security Rules.
     */
    suspend fun getProductContactPhone(productId: String): Result<String?> {
        if (firebaseAuth.currentUser == null) {
            return Result.failure(SecurityException("Sign in to view seller contact phone numbers."))
        }
        val cleanId = productId.trim()
        if (!FirestoreSanitizers.isValidId(cleanId)) {
            return Result.success(null)
        }
        return try {
            val snap = productsCollection.document(cleanId)
                .collection(SUBCOLLECTION_CONTACT)
                .document(DOC_DETAILS)
                .get()
                .await()
            val contact = ProductContactDoc.fromSnapshot(snap)
            Result.success(contact?.sellerPhone?.takeIf { it.isNotBlank() })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "getProductContactPhone failed for $cleanId: ${e.message}", e)
            Result.failure(e)
        }
    }

    /**
     * Atomically creates both the public listing `products/{productId}` and the
     * authenticated-only `products/{productId}/contact/details` document in one WriteBatch.
     */
    suspend fun createProduct(
        productId: String,
        sellerName: String,
        sellerDistrict: String,
        sellerBio: String,
        sellerPhone: String,
        title: String,
        category: String,
        price: Long,
        unit: String,
        description: String,
        imageUrl: String,
        availableQuantity: String?,
        isServicePerHour: Boolean,
        serviceMachineType: String?,
        machineryDetails: MachineryDetails?
    ): Result<String> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to publish a listing."))
        val cleanPhone = sellerPhone.trim().take(25)
        if (cleanPhone.length < 7) {
            return Result.failure(IllegalArgumentException("Please enter a valid contact phone number (at least 7 digits)."))
        }

        val safeProductId = FirestoreSanitizers.sanitizeId(productId, "prod")
        val productDoc = ProductDoc(
            productId = safeProductId,
            sellerUid = uid,
            sellerName = sellerName,
            sellerDistrict = sellerDistrict,
            sellerBio = sellerBio,
            title = title,
            category = category,
            price = price,
            unit = unit,
            description = description,
            imageUrl = imageUrl,
            availableQuantity = availableQuantity,
            isServicePerHour = isServicePerHour,
            serviceMachineType = serviceMachineType,
            makeModelYear = machineryDetails?.makeModelYear,
            horsepower = machineryDetails?.horsepower,
            condition = machineryDetails?.condition,
            isVerifiedSeller = false,
            status = "active"
        )
        val contactDoc = ProductContactDoc(
            productId = safeProductId,
            sellerUid = uid,
            sellerPhone = cleanPhone
        )

        return try {
            val productRef = productsCollection.document(safeProductId)
            val contactRef = productRef.collection(SUBCOLLECTION_CONTACT).document(DOC_DETAILS)
            val batch = firestore.batch()
            batch.set(productRef, productDoc.toCreateMap())
            batch.set(contactRef, contactDoc.toCreateMap())
            batch.commit().await()
            Result.success(safeProductId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "createProduct failed for $safeProductId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun deleteProduct(productId: String): Result<Unit> {
        val cleanId = productId.trim()
        if (!FirestoreSanitizers.isValidId(cleanId)) {
            return Result.failure(IllegalArgumentException("Invalid product ID."))
        }
        return try {
            val productRef = productsCollection.document(cleanId)
            val contactRef = productRef.collection(SUBCOLLECTION_CONTACT).document(DOC_DETAILS)
            val batch = firestore.batch()
            batch.delete(contactRef)
            batch.delete(productRef)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "deleteProduct failed for $cleanId: ${e.message}", e)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_PRODUCTS = "products"
        const val SUBCOLLECTION_CONTACT = "contact"
        const val DOC_DETAILS = "details"
        private const val TAG = "ProductRepository"
    }
}
