package com.example.domain.quiz

import com.example.data.model.LifelineType
import com.example.data.model.QuestionItem
import com.example.viewmodel.AskExpertSession
import com.example.viewmodel.AudiencePollSession
import kotlin.random.Random

/**
 * Immutable state tracking configurable per-lifeline usage limits, remaining counts,
 * consumed counts, and active effects on the current question.
 */
data class LifelineUsageState(
    val enabled: Boolean = true,
    val maxLimits: Map<LifelineType, Int> = LifelineType.entries.associateWith { 1 },
    val remainingCounts: Map<LifelineType, Int> = LifelineType.entries.associateWith { 1 },
    val usedCounts: Map<LifelineType, Int> = LifelineType.entries.associateWith { 0 },
    val usedOnCurrentQuestion: Set<LifelineType> = emptySet(),
    val eliminatedOptions: Set<Int> = emptySet(),
    val doubleChanceArmed: Boolean = false,
    val wrongFirstAttemptOption: Int? = null,
    val audiencePoll: AudiencePollSession = AudiencePollSession(),
    val askExpert: AskExpertSession = AskExpertSession()
) {
    fun remaining(type: LifelineType): Int = if (enabled) (remainingCounts[type] ?: 0) else 0
    fun used(type: LifelineType): Int = usedCounts[type] ?: 0
    fun maxLimit(type: LifelineType): Int = if (enabled) (maxLimits[type] ?: 0) else 0

    fun canUse(type: LifelineType, isLockedOrRevealed: Boolean = false): Boolean {
        if (!enabled || isLockedOrRevealed) return false
        if (remaining(type) <= 0) return false
        if (type in usedOnCurrentQuestion && type != LifelineType.EXTRA_TIME) return false
        return true
    }

    fun resetForNextQuestion(): LifelineUsageState = copy(
        usedOnCurrentQuestion = emptySet(),
        eliminatedOptions = emptySet(),
        doubleChanceArmed = false,
        wrongFirstAttemptOption = null,
        audiencePoll = AudiencePollSession(),
        askExpert = AskExpertSession()
    )
}

enum class LifelineRejectionReason {
    LIFELINES_DISABLED,
    USAGE_LIMIT_EXHAUSTED,
    ALREADY_USED_ON_QUESTION,
    QUESTION_LOCKED_OR_REVEALED,
    NO_ACTIVE_QUESTION
}

sealed interface LifelineEffect {
    data class EliminateOptions(val removedOptionIndices: Set<Int>) : LifelineEffect
    data object OpenAudiencePoll : LifelineEffect
    data object OpenAskExpert : LifelineEffect
    data object SkipCurrentQuestion : LifelineEffect
    data object RequestQuestionReplacement : LifelineEffect
    data class AddExtraTime(val bonusSeconds: Int = 30) : LifelineEffect
    data object ArmDoubleChance : LifelineEffect
}

sealed interface LifelineActivationResult {
    data class Activated(
        val updatedState: LifelineUsageState,
        val effect: LifelineEffect
    ) : LifelineActivationResult

    data class Rejected(val reason: LifelineRejectionReason) : LifelineActivationResult
}

data class DoubleChanceResolution(
    val recoveredSecondAttempt: Boolean,
    val updatedState: LifelineUsageState
)

/**
 * Pure business logic engine for all 7 KBC-inspired lifelines:
 * 50:50, Audience Poll, Ask an Expert, Skip Question, Replace Question, Extra Time (+30s), Double Chance.
 * Strictly enforces per-lifeline usage limits and per-question guard rules.
 */
class LifelineEngine {

    fun createInitialState(
        enabled: Boolean,
        configuredLimits: Map<LifelineType, Int>
    ): LifelineUsageState {
        val normalizedLimits = LifelineType.entries.associateWith { type ->
            if (enabled) (configuredLimits[type] ?: 0).coerceAtLeast(0) else 0
        }
        return LifelineUsageState(
            enabled = enabled,
            maxLimits = normalizedLimits,
            remainingCounts = normalizedLimits,
            usedCounts = LifelineType.entries.associateWith { 0 }
        )
    }

    fun activate(
        state: LifelineUsageState,
        type: LifelineType,
        currentQuestion: QuestionItem?,
        isLockedOrRevealed: Boolean,
        extraTimeBonusSec: Int = 30,
        rng: Random = Random.Default
    ): LifelineActivationResult {
        if (!state.enabled) {
            return LifelineActivationResult.Rejected(LifelineRejectionReason.LIFELINES_DISABLED)
        }
        if (isLockedOrRevealed) {
            return LifelineActivationResult.Rejected(LifelineRejectionReason.QUESTION_LOCKED_OR_REVEALED)
        }
        if (currentQuestion == null) {
            return LifelineActivationResult.Rejected(LifelineRejectionReason.NO_ACTIVE_QUESTION)
        }
        val remaining = state.remaining(type)
        if (remaining <= 0) {
            return LifelineActivationResult.Rejected(LifelineRejectionReason.USAGE_LIMIT_EXHAUSTED)
        }
        if (type in state.usedOnCurrentQuestion && type != LifelineType.EXTRA_TIME) {
            return LifelineActivationResult.Rejected(LifelineRejectionReason.ALREADY_USED_ON_QUESTION)
        }

        val nextRemaining = state.remainingCounts.toMutableMap().apply {
            this[type] = (remaining - 1).coerceAtLeast(0)
        }
        val nextUsed = state.usedCounts.toMutableMap().apply {
            this[type] = (this[type] ?: 0) + 1
        }
        val baseUpdated = state.copy(
            remainingCounts = nextRemaining,
            usedCounts = nextUsed,
            usedOnCurrentQuestion = state.usedOnCurrentQuestion + type
        )

        return when (type) {
            LifelineType.FIFTY_FIFTY -> {
                val availableWrong = (0..3)
                    .filter { it != currentQuestion.correctIndex && it !in state.eliminatedOptions }
                    .shuffled(rng)
                    .take(2)
                    .toSet()
                val updated = baseUpdated.copy(
                    eliminatedOptions = state.eliminatedOptions + availableWrong
                )
                LifelineActivationResult.Activated(
                    updatedState = updated,
                    effect = LifelineEffect.EliminateOptions(availableWrong)
                )
            }

            LifelineType.AUDIENCE_POLL -> {
                val updated = baseUpdated.copy(
                    audiencePoll = AudiencePollSession(active = true)
                )
                LifelineActivationResult.Activated(
                    updatedState = updated,
                    effect = LifelineEffect.OpenAudiencePoll
                )
            }

            LifelineType.ASK_EXPERT -> {
                val updated = baseUpdated.copy(
                    askExpert = AskExpertSession(active = true)
                )
                LifelineActivationResult.Activated(
                    updatedState = updated,
                    effect = LifelineEffect.OpenAskExpert
                )
            }

            LifelineType.SKIP_QUESTION -> {
                LifelineActivationResult.Activated(
                    updatedState = baseUpdated,
                    effect = LifelineEffect.SkipCurrentQuestion
                )
            }

            LifelineType.REPLACE_QUESTION -> {
                LifelineActivationResult.Activated(
                    updatedState = baseUpdated,
                    effect = LifelineEffect.RequestQuestionReplacement
                )
            }

            LifelineType.EXTRA_TIME -> {
                LifelineActivationResult.Activated(
                    updatedState = baseUpdated,
                    effect = LifelineEffect.AddExtraTime(extraTimeBonusSec)
                )
            }

            LifelineType.DOUBLE_CHANCE -> {
                val updated = baseUpdated.copy(doubleChanceArmed = true)
                LifelineActivationResult.Activated(
                    updatedState = updated,
                    effect = LifelineEffect.ArmDoubleChance
                )
            }
        }
    }

    /**
     * Evaluates Double Chance when the participant locks an option.
     * If armed and the first attempt is wrong, eliminates the wrong option and allows a second lock.
     */
    fun evaluateDoubleChanceOnLock(
        state: LifelineUsageState,
        chosenOption: Int,
        correctIndex: Int
    ): DoubleChanceResolution {
        if (state.doubleChanceArmed && chosenOption != correctIndex && state.wrongFirstAttemptOption == null) {
            return DoubleChanceResolution(
                recoveredSecondAttempt = true,
                updatedState = state.copy(
                    doubleChanceArmed = false,
                    wrongFirstAttemptOption = chosenOption
                )
            )
        }
        return DoubleChanceResolution(
            recoveredSecondAttempt = false,
            updatedState = state.copy(doubleChanceArmed = false)
        )
    }

    fun recordAudienceVote(state: LifelineUsageState, optionIdx: Int): LifelineUsageState {
        val poll = state.audiencePoll
        val updatedPoll = when (optionIdx) {
            0 -> poll.copy(votesA = poll.votesA + 1)
            1 -> poll.copy(votesB = poll.votesB + 1)
            2 -> poll.copy(votesC = poll.votesC + 1)
            else -> poll.copy(votesD = poll.votesD + 1)
        }
        return state.copy(audiencePoll = updatedPoll)
    }

    fun finalizeAudiencePoll(state: LifelineUsageState): LifelineUsageState =
        state.copy(audiencePoll = state.audiencePoll.copy(active = false, finalized = true))

    fun submitExpertAdvice(
        state: LifelineUsageState,
        expertName: String,
        suggestedOption: Int?,
        note: String
    ): LifelineUsageState = state.copy(
        askExpert = AskExpertSession(
            active = false,
            expertName = expertName.trim().ifBlank { "Panel Expert" },
            suggestedOption = suggestedOption,
            expertNote = note.trim(),
            finalized = true
        )
    )

    /**
     * Refunds a lifeline usage count (for instance, if Replace Question has no replacement offline).
     */
    fun refundUsage(state: LifelineUsageState, type: LifelineType): LifelineUsageState {
        val max = state.maxLimit(type)
        val restoredRemaining = (state.remaining(type) + 1).coerceAtMost(max)
        val restoredUsed = (state.used(type) - 1).coerceAtLeast(0)
        return state.copy(
            remainingCounts = state.remainingCounts + (type to restoredRemaining),
            usedCounts = state.usedCounts + (type to restoredUsed),
            usedOnCurrentQuestion = state.usedOnCurrentQuestion - type
        )
    }
}
