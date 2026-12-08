package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.LifelineType
import com.example.data.model.QuestionItem
import com.example.domain.quiz.CompetitionCountdownTimer
import com.example.domain.quiz.DoubleChanceResolution
import com.example.domain.quiz.LifelineActivationResult
import com.example.domain.quiz.LifelineEffect
import com.example.domain.quiz.LifelineEngine
import com.example.domain.quiz.LifelineUsageState
import com.example.domain.quiz.TimerCallbacks
import com.example.domain.quiz.TimerExpirationAction
import com.example.domain.quiz.TimerSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.random.Random

/**
 * Dedicated ViewModel coordinating KBC-inspired lifeline usage limits and the competition
 * countdown timer with expiration callback support for auto-submission or timeout penalties.
 */
class LifelineTimerViewModel(
    private val lifelineEngine: LifelineEngine = LifelineEngine(),
    tickIntervalMs: Long = 1000L
) : ViewModel() {

    private val countdownTimer = CompetitionCountdownTimer(
        scope = viewModelScope,
        tickIntervalMs = tickIntervalMs
    )

    private val _lifelineState = MutableStateFlow(LifelineUsageState())
    val lifelineState: StateFlow<LifelineUsageState> = _lifelineState.asStateFlow()

    val timerState: StateFlow<TimerSnapshot> = countdownTimer.state

    fun configureSession(
        lifelinesEnabled: Boolean,
        lifelineLimits: Map<LifelineType, Int>,
        timePerQuestionSeconds: Int
    ) {
        _lifelineState.value = lifelineEngine.createInitialState(lifelinesEnabled, lifelineLimits)
        countdownTimer.reset(timePerQuestionSeconds)
    }

    fun startRoundTimer(
        durationSeconds: Int,
        callbacks: TimerCallbacks,
        expirationActionProvider: () -> TimerExpirationAction
    ) {
        countdownTimer.start(durationSeconds, callbacks, expirationActionProvider)
    }

    fun pauseTimer() = countdownTimer.pause()

    fun resumeTimer() = countdownTimer.resume()

    fun stopTimer() = countdownTimer.stop()

    fun addBonusSeconds(extraSeconds: Int) = countdownTimer.addBonusSeconds(extraSeconds)

    fun activateLifeline(
        type: LifelineType,
        currentQuestion: QuestionItem?,
        isLockedOrRevealed: Boolean,
        extraTimeBonusSec: Int = 30,
        rng: Random = Random.Default
    ): LifelineActivationResult {
        val result = lifelineEngine.activate(
            state = _lifelineState.value,
            type = type,
            currentQuestion = currentQuestion,
            isLockedOrRevealed = isLockedOrRevealed,
            extraTimeBonusSec = extraTimeBonusSec,
            rng = rng
        )
        if (result is LifelineActivationResult.Activated) {
            _lifelineState.value = result.updatedState
            when (val effect = result.effect) {
                is LifelineEffect.OpenAudiencePoll,
                is LifelineEffect.OpenAskExpert -> countdownTimer.pause()
                is LifelineEffect.SkipCurrentQuestion -> countdownTimer.stop()
                is LifelineEffect.AddExtraTime -> countdownTimer.addBonusSeconds(effect.bonusSeconds)
                else -> Unit
            }
        }
        return result
    }

    fun evaluateDoubleChanceOnLock(chosenOption: Int, correctIndex: Int): DoubleChanceResolution {
        val resolution = lifelineEngine.evaluateDoubleChanceOnLock(
            state = _lifelineState.value,
            chosenOption = chosenOption,
            correctIndex = correctIndex
        )
        _lifelineState.value = resolution.updatedState
        return resolution
    }

    fun recordAudienceVote(optionIdx: Int) {
        _lifelineState.update { lifelineEngine.recordAudienceVote(it, optionIdx) }
    }

    fun finalizeAudiencePoll(resumeCountdown: Boolean = true) {
        _lifelineState.update { lifelineEngine.finalizeAudiencePoll(it) }
        if (resumeCountdown) countdownTimer.resume()
    }

    fun submitExpertAdvice(
        expertName: String,
        suggestedOption: Int?,
        note: String,
        resumeCountdown: Boolean = true
    ) {
        _lifelineState.update { lifelineEngine.submitExpertAdvice(it, expertName, suggestedOption, note) }
        if (resumeCountdown) countdownTimer.resume()
    }

    fun refundLifeline(type: LifelineType) {
        _lifelineState.update { lifelineEngine.refundUsage(it, type) }
    }

    fun resetForNextQuestion(nextDurationSeconds: Int) {
        _lifelineState.update { it.resetForNextQuestion() }
        countdownTimer.reset(nextDurationSeconds)
    }

    override fun onCleared() {
        countdownTimer.stop()
        super.onCleared()
    }
}
