package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class DifficultyLevel(val label: String, val code: String) {
    EASY("Easy", "EASY"),
    MEDIUM("Medium", "MEDIUM"),
    HARD("Hard", "HARD"),
    EXPERT("Expert", "EXPERT"),
    MIXED("Mixed Difficulty", "MIXED"),
    PROGRESSIVE("Progressive Difficulty", "PROGRESSIVE");

    companion object {
        fun fromCode(raw: String?): DifficultyLevel =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) } ?: MIXED
    }
}

enum class QuizMode(val title: String, val subtitle: String) {
    PRACTICE("Practice Mode", "Unlimited practice with explanations"),
    COMPETITION("Competition Mode", "Timed competition with automatic scoring"),
    KBC_CHALLENGE("KBC-Style Challenge", "Progressive ladder with reward milestones"),
    RAPID_FIRE("Rapid Fire", "High-speed timed sprint rounds"),
    TEAM_COMPETITION("Team Competition", "Multiple teams with live rotating turns"),
    MULTIPLAYER("Multiplayer Mode", "Head-to-head participant arena"),
    HOST_MODE("Host Mode", "Quizmaster controls timer, scores & answer reveal"),
    CUSTOM_QUIZ("Custom Quiz", "Organizer-curated question bank rounds");

    companion object {
        fun fromName(raw: String?): QuizMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: COMPETITION
    }
}

enum class LifelineType(val title: String, val shortLabel: String, val description: String) {
    FIFTY_FIFTY("50:50", "50:50", "Removes two incorrect options"),
    AUDIENCE_POLL("Audience Poll", "Poll", "Collect live audience votes for A, B, C & D"),
    ASK_EXPERT("Ask an Expert", "Expert", "Record live advice from a designated expert"),
    SKIP_QUESTION("Skip Question", "Skip", "Skip current question without penalty"),
    REPLACE_QUESTION("Replace Question", "Flip", "Swap with a fresh verified question"),
    EXTRA_TIME("Extra Time", "+30s", "Add 30 extra seconds to the timer"),
    DOUBLE_CHANCE("Double Chance", "2x Try", "Allows a second attempt if your first lock is wrong")
}

enum class VerificationStatus(val label: String) {
    VERIFIED("Verified"),
    PENDING_REVIEW("Pending Review"),
    REPORTED("Reported");

    companion object {
        fun fromName(raw: String?): VerificationStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: VERIFIED
    }
}

enum class QuestionOrigin(val label: String) {
    BUILTIN("Built-in Bank"),
    AI_GENERATED("AI Engine"),
    CUSTOM("Custom"),
    IMPORTED("Imported");

    companion object {
        fun fromName(raw: String?): QuestionOrigin =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BUILTIN
    }
}

enum class UserRole(val label: String) {
    PARTICIPANT("Participant"),
    QUIZMASTER("Quizmaster");

    companion object {
        fun fromName(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PARTICIPANT
    }
}

data class QuestionItem(
    val id: String,
    val topic: String,
    val subtopic: String,
    val category: String,
    val language: String,
    val difficulty: DifficultyLevel,
    val questionText: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctIndex: Int,
    val explanation: String,
    val sourceReference: String,
    val verificationStatus: VerificationStatus = VerificationStatus.VERIFIED,
    val origin: QuestionOrigin = QuestionOrigin.BUILTIN,
    val createdAtMillis: Long = System.currentTimeMillis()
) {
    val options: List<String> get() = listOf(optionA, optionB, optionC, optionD)
}

data class QuizConfig(
    val competitionName: String = "QuizArena Championship",
    val topic: String = "General Knowledge",
    val category: String = "General Knowledge & Current Affairs",
    val mode: QuizMode = QuizMode.KBC_CHALLENGE,
    val difficulty: DifficultyLevel = DifficultyLevel.PROGRESSIVE,
    val questionCount: Int = 60,
    val timePerQuestionSec: Int = 30,
    val marksCorrect: Int = 10,
    val marksIncorrect: Int = 2,
    val negativeMarkingEnabled: Boolean = false,
    val questionLanguage: String = "en",
    val lifelinesEnabled: Boolean = true,
    val lifelineLimits: Map<LifelineType, Int> = LifelineType.entries.associateWith { 1 },
    val participants: List<String> = listOf("Player 1"),
    val projectorMode: Boolean = false,
    val buzzerEnabled: Boolean = false,
    val useCustomBankOnly: Boolean = false
)

data class AnswerRecord(
    val questionIndex: Int,
    val question: QuestionItem,
    val selectedOption: Int?, // null if skipped or timed out
    val isCorrect: Boolean,
    val isSkipped: Boolean,
    val pointsDelta: Int,
    val timeSpentSec: Int,
    val answeredByParticipant: String
)

data class QuizResultSummary(
    val attemptId: String,
    val competitionName: String,
    val topic: String,
    val mode: QuizMode,
    val difficulty: DifficultyLevel,
    val language: String,
    val totalQuestions: Int,
    val attemptedCount: Int,
    val correctCount: Int,
    val incorrectCount: Int,
    val skippedCount: Int,
    val score: Int,
    val accuracyPercent: Double,
    val timeTakenSeconds: Int,
    val rankLabel: String,
    val participantScores: Map<String, Int>,
    val records: List<AnswerRecord>,
    val timestampMillis: Long = System.currentTimeMillis()
)

object KbcRewardLadder {
    val milestones: List<Pair<Int, String>> = listOf(
        1 to "₹ 1,000",
        5 to "₹ 10,000",
        10 to "₹ 40,000",
        15 to "₹ 80,000",
        20 to "₹ 1,60,000",
        25 to "₹ 3,20,000",
        30 to "₹ 6,40,000",
        35 to "₹ 12,50,000",
        40 to "₹ 25,00,000",
        45 to "₹ 50,00,000",
        50 to "₹ 1 Crore",
        55 to "₹ 3 Crore",
        60 to "₹ 7 Crore"
    )

    fun rewardForCorrectCount(correct: Int, total: Int): String {
        if (correct <= 0) return "₹ 0"
        val scaled = ((correct.toDouble() / total.coerceAtLeast(1)) * 60.0).toInt().coerceIn(1, 60)
        return milestones.lastOrNull { scaled >= it.first }?.second ?: "₹ 1,000"
    }

    fun rankForAccuracy(accuracy: Double, score: Int): String = when {
        accuracy >= 92.0 && score > 0 -> "Grandmaster Champion"
        accuracy >= 80.0 -> "Platinum Scholar"
        accuracy >= 65.0 -> "Gold Contender"
        accuracy >= 50.0 -> "Silver Challenger"
        else -> "Arena Competitor"
    }
}

// --- FIRESTORE DATA MODELS (1:1 parity with firestore.rules) ---

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Competitor",
    val role: String = "PARTICIPANT",
    val uiLanguage: String = "en",
    val questionLanguage: String = "en",
    val totalQuizzes: Long = 0L,
    val bestScore: Long = 0L,
    val totalPoints: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CloudQuestionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val subtopic: String = "",
    val category: String = "",
    val language: String = "en",
    val difficulty: String = "MEDIUM",
    val questionText: String = "",
    val optionA: String = "",
    val optionB: String = "",
    val optionC: String = "",
    val optionD: String = "",
    val correctIndex: Long = 0L,
    val explanation: String = "",
    val sourceReference: String = "",
    val verificationStatus: String = "VERIFIED",
    val origin: String = "CUSTOM",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CompetitionHistoryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val competitionName: String = "",
    val topic: String = "",
    val mode: String = "COMPETITION",
    val difficulty: String = "MIXED",
    val language: String = "en",
    val totalQuestions: Long = 60L,
    val attemptedCount: Long = 0L,
    val correctCount: Long = 0L,
    val incorrectCount: Long = 0L,
    val skippedCount: Long = 0L,
    val score: Long = 0L,
    val accuracyPercent: Double = 0.0,
    val timeTakenSeconds: Long = 0L,
    val rankLabel: String = "Arena Competitor",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ManagedCompetitionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val topic: String = "",
    val mode: String = "HOST_MODE",
    val difficulty: String = "MIXED",
    val language: String = "en",
    val questionCount: Long = 60L,
    val timePerQuestionSec: Long = 30L,
    val marksCorrect: Long = 10L,
    val marksIncorrect: Long = 2L,
    val negativeMarkingEnabled: Boolean = false,
    val lifelinesEnabled: Boolean = true,
    val status: String = "DRAFT",
    val participantNames: List<String> = emptyList(),
    val participantScores: List<Long> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntryDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Competitor",
    val topic: String = "",
    val mode: String = "COMPETITION",
    val score: Long = 0L,
    val accuracyPercent: Double = 0.0,
    val totalQuestions: Long = 60L,
    val publicVisible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
