package com.example.data.repository

import android.util.Log
import com.example.data.firebase.FirebaseProvider
import com.example.data.model.FirestoreSanitizers
import com.example.data.model.ReportDoc
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ReportRepository(
    private val firestoreOverride: FirebaseFirestore? = null,
    private val firebaseAuthOverride: FirebaseAuth? = null
) {
    private val firestore: FirebaseFirestore
        get() = firestoreOverride ?: FirebaseProvider.firestore

    private val firebaseAuth: FirebaseAuth
        get() = firebaseAuthOverride ?: FirebaseProvider.auth

    private val reportsCollection
        get() = firestore.collection(COLLECTION_REPORTS)

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String = ""
    ): Result<String> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to submit a report."))
        val safeReportId = FirestoreSanitizers.sanitizeId("rep_${UUID.randomUUID()}", "rep")
        val safeTargetId = FirestoreSanitizers.sanitizeId(targetId, "target")
        val doc = ReportDoc(
            reportId = safeReportId,
            reporterUid = uid,
            targetType = targetType,
            targetId = safeTargetId,
            reason = reason,
            details = details,
            status = "open"
        )
        return try {
            reportsCollection.document(safeReportId).set(doc.toCreateMap()).await()
            Result.success(safeReportId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "submitReport failed for $safeReportId: ${e.message}", e)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_REPORTS = "reports"
        private const val TAG = "ReportRepository"
    }
}
