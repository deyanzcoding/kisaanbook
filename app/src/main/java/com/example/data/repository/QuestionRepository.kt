package com.example.data.repository

import android.util.Log
import com.example.data.firebase.FirebaseProvider
import com.example.data.model.AnswerDoc
import com.example.data.model.FirestoreSanitizers
import com.example.data.model.KisaanRole
import com.example.data.model.QuestionDoc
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

class QuestionRepository(
    private val firestoreOverride: FirebaseFirestore? = null,
    private val firebaseAuthOverride: FirebaseAuth? = null
) {
    private val firestore: FirebaseFirestore
        get() = firestoreOverride ?: FirebaseProvider.firestore

    private val firebaseAuth: FirebaseAuth
        get() = firebaseAuthOverride ?: FirebaseProvider.auth

    private val questionsCollection
        get() = firestore.collection(COLLECTION_QUESTIONS)

    fun observeQuestions(limitCount: Long = 80L): Flow<List<QuestionDoc>> =
        questionsCollection
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snapshot ->
                snapshot.documents.mapNotNull { QuestionDoc.fromSnapshot(it) }
            }
            .catch { error ->
                if (error is CancellationException) throw error
                Log.e(TAG, "observeQuestions failed: ${error.message}", error)
                throw error
            }

    suspend fun fetchAnswers(questionId: String): Result<List<AnswerDoc>> {
        val cleanId = questionId.trim()
        if (!FirestoreSanitizers.isValidId(cleanId)) return Result.success(emptyList())
        return try {
            val snap = questionsCollection.document(cleanId)
                .collection(SUBCOLLECTION_ANSWERS)
                .orderBy("upvotes", Query.Direction.DESCENDING)
                .get()
                .await()
            Result.success(snap.documents.mapNotNull { AnswerDoc.fromSnapshot(it, cleanId) })
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "fetchAnswers failed for $cleanId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun createQuestion(
        questionId: String,
        authorName: String,
        authorRole: KisaanRole,
        authorDistrict: String,
        title: String,
        description: String,
        cropCategory: String,
        district: String
    ): Result<String> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to ask a question."))
        val safeId = FirestoreSanitizers.sanitizeId(questionId, "q")
        val doc = QuestionDoc(
            questionId = safeId,
            authorUid = uid,
            authorName = authorName,
            authorRole = authorRole.firestoreValue,
            authorDistrict = authorDistrict,
            title = title,
            description = description,
            cropCategory = cropCategory,
            district = district
        )
        return try {
            questionsCollection.document(safeId).set(doc.toCreateMap()).await()
            Result.success(safeId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "createQuestion failed at questions/$safeId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun addAnswer(
        questionId: String,
        authorName: String,
        authorRole: KisaanRole,
        district: String,
        text: String
    ): Result<String> {
        val uid = firebaseAuth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Must be signed in to answer."))
        val cleanQId = questionId.trim()
        if (!FirestoreSanitizers.isValidId(cleanQId)) {
            return Result.failure(IllegalArgumentException("Invalid question ID."))
        }
        val cleanText = text.trim().take(2000)
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Answer cannot be empty."))
        }
        val answerId = FirestoreSanitizers.sanitizeId(null, "ans")
        val qRef = questionsCollection.document(cleanQId)
        val aRef = qRef.collection(SUBCOLLECTION_ANSWERS).document(answerId)
        val doc = AnswerDoc(
            answerId = answerId,
            questionId = cleanQId,
            authorUid = uid,
            authorName = authorName,
            authorRole = authorRole.firestoreValue,
            district = district,
            text = cleanText
        )
        return try {
            val batch = firestore.batch()
            batch.set(aRef, doc.toCreateMap())
            batch.update(qRef, "answerCount", FieldValue.increment(1L))
            batch.commit().await()
            Result.success(answerId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "addAnswer failed for $cleanQId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun acceptAnswer(questionId: String, answerId: String): Result<Unit> {
        val cleanQId = questionId.trim()
        val cleanAId = answerId.trim()
        if (!FirestoreSanitizers.isValidId(cleanQId) || !FirestoreSanitizers.isValidId(cleanAId)) {
            return Result.failure(IllegalArgumentException("Invalid question or answer ID."))
        }
        return try {
            questionsCollection.document(cleanQId)
                .update(
                    mapOf(
                        "acceptedAnswerId" to cleanAId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "acceptAnswer failed for $cleanQId/$cleanAId: ${e.message}", e)
            Result.failure(e)
        }
    }

    suspend fun upvoteAnswer(questionId: String, answerId: String): Result<Unit> {
        val cleanQId = questionId.trim()
        val cleanAId = answerId.trim()
        if (!FirestoreSanitizers.isValidId(cleanQId) || !FirestoreSanitizers.isValidId(cleanAId)) {
            return Result.failure(IllegalArgumentException("Invalid question or answer ID."))
        }
        return try {
            questionsCollection.document(cleanQId)
                .collection(SUBCOLLECTION_ANSWERS)
                .document(cleanAId)
                .update("upvotes", FieldValue.increment(1L))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "upvoteAnswer failed for $cleanQId/$cleanAId: ${e.message}", e)
            Result.failure(e)
        }
    }

    companion object {
        const val COLLECTION_QUESTIONS = "questions"
        const val SUBCOLLECTION_ANSWERS = "answers"
        private const val TAG = "QuestionRepository"
    }
}
