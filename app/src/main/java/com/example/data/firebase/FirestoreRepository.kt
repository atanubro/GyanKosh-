package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.CloudQuestionDoc
import com.example.data.model.CompetitionHistoryDoc
import com.example.data.model.LeaderboardEntryDoc
import com.example.data.model.ManagedCompetitionDoc
import com.example.data.model.QuestionItem
import com.example.data.model.QuizResultSummary
import com.example.data.model.UserProfileDoc
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class FirestoreRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
        return cleaned.ifBlank { "doc_${UUID.randomUUID().toString().replace("-", "").take(16)}" }
    }

    // --- USER PROFILE ---

    fun observeProfile(): Flow<UserProfileDoc?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfileDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        role: String,
        uiLanguage: String,
        questionLanguage: String
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val existing = ref.get().await()
            val safeName = displayName.trim().ifBlank { "Competitor" }.take(80)
            val safeRole = if (role == "QUIZMASTER") "QUIZMASTER" else "PARTICIPANT"
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "role" to safeRole,
                    "uiLanguage" to uiLanguage.take(12).ifBlank { "en" },
                    "questionLanguage" to questionLanguage.take(12).ifBlank { "en" },
                    "totalQuizzes" to 0L,
                    "bestScore" to 0L,
                    "totalPoints" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                ref.update(
                    mapOf(
                        "role" to safeRole,
                        "uiLanguage" to uiLanguage.take(12).ifBlank { "en" },
                        "questionLanguage" to questionLanguage.take(12).ifBlank { "en" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileStats(scoreDelta: Int, newScore: Int): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                val currentBest = (snap.get("bestScore") as? Number)?.toLong() ?: 0L
                val currentTotal = (snap.get("totalPoints") as? Number)?.toLong() ?: 0L
                val currentCount = (snap.get("totalQuizzes") as? Number)?.toLong() ?: 0L
                ref.update(
                    mapOf(
                        "totalQuizzes" to (currentCount + 1L),
                        "bestScore" to maxOf(currentBest, newScore.toLong()),
                        "totalPoints" to (currentTotal + scoreDelta.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- CLOUD QUESTION BANK ---

    fun observeCloudQuestions(): Flow<List<CloudQuestionDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/questions"
        emitAll(
            db.collection("users").document(uid).collection("questions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CloudQuestionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveCloudQuestion(q: QuestionItem): Result<Unit> {
        var path = "users/unauthenticated/questions"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(q.id)
            val ref = db.collection("users").document(uid).collection("questions").document(docId)
            path = ref.path
            val diff = when (q.difficulty.code) {
                "EASY", "MEDIUM", "HARD", "EXPERT" -> q.difficulty.code
                else -> "MEDIUM"
            }
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "topic" to q.topic.trim().ifBlank { "General Knowledge" }.take(140),
                        "subtopic" to q.subtopic.trim().take(140),
                        "category" to q.category.trim().ifBlank { "General Knowledge" }.take(140),
                        "language" to q.language.trim().ifBlank { "en" }.take(12),
                        "difficulty" to diff,
                        "questionText" to q.questionText.trim().take(1000),
                        "optionA" to q.optionA.trim().take(300),
                        "optionB" to q.optionB.trim().take(300),
                        "optionC" to q.optionC.trim().take(300),
                        "optionD" to q.optionD.trim().take(300),
                        "correctIndex" to q.correctIndex.coerceIn(0, 3).toLong(),
                        "explanation" to q.explanation.trim().take(1200),
                        "sourceReference" to q.sourceReference.trim().take(300),
                        "verificationStatus" to q.verificationStatus.name,
                        "origin" to q.origin.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "topic" to q.topic.trim().ifBlank { "General Knowledge" }.take(140),
                    "subtopic" to q.subtopic.trim().take(140),
                    "category" to q.category.trim().ifBlank { "General Knowledge" }.take(140),
                    "language" to q.language.trim().ifBlank { "en" }.take(12),
                    "difficulty" to diff,
                    "questionText" to q.questionText.trim().take(1000),
                    "optionA" to q.optionA.trim().take(300),
                    "optionB" to q.optionB.trim().take(300),
                    "optionC" to q.optionC.trim().take(300),
                    "optionD" to q.optionD.trim().take(300),
                    "correctIndex" to q.correctIndex.coerceIn(0, 3).toLong(),
                    "explanation" to q.explanation.trim().take(1200),
                    "sourceReference" to q.sourceReference.trim().take(300),
                    "verificationStatus" to q.verificationStatus.name,
                    "origin" to q.origin.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCloudQuestion(questionId: String): Result<Unit> {
        var path = "users/unauthenticated/questions/$questionId"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(questionId)
            val ref = db.collection("users").document(uid).collection("questions").document(docId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- COMPETITION HISTORY ---

    fun observeHistory(): Flow<List<CompetitionHistoryDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/history"
        emitAll(
            db.collection("users").document(uid).collection("history")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CompetitionHistoryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveHistory(summary: QuizResultSummary): Result<Unit> {
        var path = "users/unauthenticated/history"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(summary.attemptId)
            val ref = db.collection("users").document(uid).collection("history").document(docId)
            path = ref.path
            val total = summary.totalQuestions.coerceIn(1, 500)
            val payload = mapOf(
                "userId" to uid,
                "competitionName" to summary.competitionName.trim().ifBlank { "QuizArena Competition" }.take(140),
                "topic" to summary.topic.trim().ifBlank { "General Knowledge" }.take(140),
                "mode" to summary.mode.name.take(40),
                "difficulty" to summary.difficulty.code.take(40),
                "language" to summary.language.ifBlank { "en" }.take(12),
                "totalQuestions" to total.toLong(),
                "attemptedCount" to summary.attemptedCount.coerceIn(0, total).toLong(),
                "correctCount" to summary.correctCount.coerceIn(0, total).toLong(),
                "incorrectCount" to summary.incorrectCount.coerceIn(0, total).toLong(),
                "skippedCount" to summary.skippedCount.coerceIn(0, total).toLong(),
                "score" to summary.score.coerceIn(-100000, 100000000).toLong(),
                "accuracyPercent" to summary.accuracyPercent.coerceIn(0.0, 100.0),
                "timeTakenSeconds" to summary.timeTakenSeconds.coerceIn(0, 86400).toLong(),
                "rankLabel" to summary.rankLabel.trim().ifBlank { "Arena Competitor" }.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- MANAGED COMPETITIONS (QUIZMASTER DASHBOARD) ---

    fun observeManagedCompetitions(): Flow<List<ManagedCompetitionDoc>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/competitions"
        emitAll(
            db.collection("users").document(uid).collection("competitions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ManagedCompetitionDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveManagedCompetition(doc: ManagedCompetitionDoc): Result<String> {
        var path = "users/unauthenticated/competitions"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(doc.id.ifBlank { "comp_${System.currentTimeMillis()}" })
            val ref = db.collection("users").document(uid).collection("competitions").document(docId)
            path = ref.path
            val safeNames = doc.participantNames.take(20).map { it.trim().ifBlank { "Team" }.take(50) }
            val safeScores = doc.participantScores.take(20)
            val status = if (doc.status in listOf("DRAFT", "LIVE", "COMPLETED")) doc.status else "DRAFT"
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "name" to doc.name.trim().ifBlank { "Quiz Competition" }.take(140),
                        "topic" to doc.topic.trim().ifBlank { "General Knowledge" }.take(140),
                        "mode" to doc.mode.take(40),
                        "difficulty" to doc.difficulty.take(40),
                        "language" to doc.language.ifBlank { "en" }.take(12),
                        "questionCount" to doc.questionCount.coerceIn(5L, 500L),
                        "timePerQuestionSec" to doc.timePerQuestionSec.coerceIn(5L, 300L),
                        "marksCorrect" to doc.marksCorrect.coerceIn(1L, 10000L),
                        "marksIncorrect" to doc.marksIncorrect.coerceIn(0L, 10000L),
                        "negativeMarkingEnabled" to doc.negativeMarkingEnabled,
                        "lifelinesEnabled" to doc.lifelinesEnabled,
                        "status" to status,
                        "participantNames" to safeNames,
                        "participantScores" to safeScores,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "name" to doc.name.trim().ifBlank { "Quiz Competition" }.take(140),
                    "topic" to doc.topic.trim().ifBlank { "General Knowledge" }.take(140),
                    "mode" to doc.mode.take(40),
                    "difficulty" to doc.difficulty.take(40),
                    "language" to doc.language.ifBlank { "en" }.take(12),
                    "questionCount" to doc.questionCount.coerceIn(5L, 500L),
                    "timePerQuestionSec" to doc.timePerQuestionSec.coerceIn(5L, 300L),
                    "marksCorrect" to doc.marksCorrect.coerceIn(1L, 10000L),
                    "marksIncorrect" to doc.marksIncorrect.coerceIn(0L, 10000L),
                    "negativeMarkingEnabled" to doc.negativeMarkingEnabled,
                    "lifelinesEnabled" to doc.lifelinesEnabled,
                    "status" to status,
                    "participantNames" to safeNames,
                    "participantScores" to safeScores,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteManagedCompetition(compId: String): Result<Unit> {
        var path = "users/unauthenticated/competitions/$compId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid).collection("competitions").document(sanitizeDocId(compId))
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- PUBLIC LEADERBOARD (FILTERED BY publicVisible == true) ---

    fun observeLeaderboard(): Flow<List<LeaderboardEntryDoc>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("publicVisible", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LeaderboardEntryDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<LeaderboardEntryDoc> { it.score }.thenByDescending { it.accuracyPercent })
                        .take(50)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun publishLeaderboardScore(
        displayName: String,
        summary: QuizResultSummary
    ): Result<Unit> {
        var path = "leaderboard"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId("lb_${uid}_${summary.attemptId}")
            val ref = db.collection("leaderboard").document(docId)
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "displayName" to displayName.trim().ifBlank { "Competitor" }.take(80),
                "topic" to summary.topic.trim().ifBlank { "General Knowledge" }.take(140),
                "mode" to summary.mode.name.take(40),
                "score" to summary.score.coerceIn(-100000, 100000000).toLong(),
                "accuracyPercent" to summary.accuracyPercent.coerceIn(0.0, 100.0),
                "totalQuestions" to summary.totalQuestions.coerceIn(1, 500).toLong(),
                "publicVisible" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
