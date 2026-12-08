package com.example.viewmodel

import com.example.data.model.AnswerRecord
import com.example.data.model.LifelineType
import com.example.data.model.QuestionItem
import com.example.data.model.QuizConfig
import com.example.data.model.QuizResultSummary

enum class AppScreen {
    HOME,
    TOPIC_SEARCH,
    CATEGORIES,
    QUIZ_CONFIG,
    QUIZ_ARENA,
    QUIZMASTER,
    QUESTION_BANK,
    LIVE_SCOREBOARD,
    RESULTS,
    LEADERBOARD,
    HISTORY,
    PROFILE,
    SETTINGS,
    HOW_TO_USE,
    ABOUT
}

sealed interface GenerationState {
    data object Idle : GenerationState
    data class Generating(
        val topic: String,
        val generatedSoFar: Int,
        val targetCount: Int,
        val statusText: String
    ) : GenerationState
    data class InsufficientOffline(
        val topic: String,
        val availableCount: Int,
        val requestedCount: Int,
        val reason: String
    ) : GenerationState
    data class Error(val message: String) : GenerationState
}

data class AudiencePollSession(
    val active: Boolean = false,
    val votesA: Int = 0,
    val votesB: Int = 0,
    val votesC: Int = 0,
    val votesD: Int = 0,
    val finalized: Boolean = false
) {
    val totalVotes: Int get() = votesA + votesB + votesC + votesD
    fun percent(idx: Int): Int {
        if (totalVotes == 0) return 0
        val count = when (idx) {
            0 -> votesA
            1 -> votesB
            2 -> votesC
            else -> votesD
        }
        return ((count * 100.0) / totalVotes).toInt()
    }
}

data class AskExpertSession(
    val active: Boolean = false,
    val expertName: String = "",
    val suggestedOption: Int? = null,
    val expertNote: String = "",
    val finalized: Boolean = false
)

data class LiveQuizState(
    val config: QuizConfig = QuizConfig(),
    val questions: List<QuestionItem> = emptyList(),
    val currentIndex: Int = 0,
    val selectedOption: Int? = null,
    val lockedOption: Int? = null,
    val answerRevealed: Boolean = false,
    val eliminatedOptions: Set<Int> = emptySet(),
    val wrongFirstAttemptOption: Int? = null,
    val doubleChanceArmed: Boolean = false,
    val remainingLifelines: Map<LifelineType, Int> = emptyMap(),
    val timeRemainingSec: Int = 30,
    val timerPaused: Boolean = false,
    val totalTimeSpentSec: Int = 0,
    val questionStartElapsedSec: Int = 0,
    val score: Int = 0,
    val participantScores: Map<String, Int> = emptyMap(),
    val activeParticipantIndex: Int = 0,
    val buzzerWinner: String? = null,
    val tieBreakerActive: Boolean = false,
    val records: List<AnswerRecord> = emptyList(),
    val audiencePoll: AudiencePollSession = AudiencePollSession(),
    val askExpert: AskExpertSession = AskExpertSession(),
    val replacingQuestion: Boolean = false,
    val fullScreenMode: Boolean = false,
    val hostAnswerHidden: Boolean = false,
    val finished: Boolean = false
) {
    val currentQuestion: QuestionItem? get() = questions.getOrNull(currentIndex)
    val activeParticipantName: String
        get() = config.participants.getOrElse(activeParticipantIndex) { "Player 1" }
    val correctCount: Int get() = records.count { it.isCorrect }
    val incorrectCount: Int get() = records.count { !it.isCorrect && !it.isSkipped }
    val skippedCount: Int get() = records.count { it.isSkipped }
}

sealed interface CloudUiState<out T> {
    data object Loading : CloudUiState<Nothing>
    data class Success<T>(val data: T) : CloudUiState<T>
    data class Error(val message: String) : CloudUiState<Nothing>
}

data class QuizArenaBannerMessage(
    val text: String,
    val isError: Boolean = false
)
