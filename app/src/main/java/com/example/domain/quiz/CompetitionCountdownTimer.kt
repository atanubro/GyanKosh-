package com.example.domain.quiz

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Outcome triggered when a competition round countdown reaches zero.
 */
sealed interface TimerExpirationAction {
    /** Automatically locks and submits the participant's currently highlighted option. */
    data class AutoSubmitSelected(val selectedOptionIndex: Int) : TimerExpirationAction

    /** Applies a negative marking penalty when time expires with no answer selected. */
    data class ApplyTimeoutPenalty(val penaltyPoints: Int) : TimerExpirationAction

    /** Marks the question as timed out / skipped with zero point delta. */
    data object MarkTimedOutSkipped : TimerExpirationAction
}

/**
 * Immutable snapshot of the active countdown timer state for reactive UI rendering.
 */
data class TimerSnapshot(
    val totalSeconds: Int = 30,
    val remainingSeconds: Int = 30,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isExpired: Boolean = false
) {
    val progressFraction: Float
        get() = if (totalSeconds <= 0) 0f else (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
}

/**
 * Callback interface for timer lifecycle events during a competition round.
 */
data class TimerCallbacks(
    val onTick: (remainingSeconds: Int, isWarning: Boolean, isUrgent: Boolean) -> Unit = { _, _, _ -> },
    val onExpire: (action: TimerExpirationAction) -> Unit = {}
)

/**
 * Policy resolver determining whether expiration auto-submits a selected option,
 * applies a timeout penalty, or marks the question skipped.
 */
object TimeoutPolicy {
    fun resolveExpirationAction(
        selectedOption: Int?,
        negativeMarkingEnabled: Boolean,
        penaltyMarks: Int
    ): TimerExpirationAction = when {
        selectedOption != null -> TimerExpirationAction.AutoSubmitSelected(selectedOption)
        negativeMarkingEnabled && penaltyMarks > 0 -> TimerExpirationAction.ApplyTimeoutPenalty(penaltyMarks)
        else -> TimerExpirationAction.MarkTimedOutSkipped
    }
}

/**
 * Coroutine-backed countdown timer utility with pause/resume, bonus-time injection (+30s lifeline),
 * warning/urgent tick callbacks, and expiration callbacks for auto-submission or timeout penalties.
 */
class CompetitionCountdownTimer(
    private val scope: CoroutineScope,
    private val tickIntervalMs: Long = 1000L
) {
    private val _state = MutableStateFlow(TimerSnapshot())
    val state: StateFlow<TimerSnapshot> = _state.asStateFlow()

    private var timerJob: Job? = null
    private var activeCallbacks: TimerCallbacks = TimerCallbacks()
    private var resolveExpirationProvider: () -> TimerExpirationAction = { TimerExpirationAction.MarkTimedOutSkipped }

    fun start(
        durationSeconds: Int,
        callbacks: TimerCallbacks,
        expirationActionProvider: () -> TimerExpirationAction
    ) {
        stop()
        val safeDuration = durationSeconds.coerceAtLeast(1)
        activeCallbacks = callbacks
        resolveExpirationProvider = expirationActionProvider
        _state.value = TimerSnapshot(
            totalSeconds = safeDuration,
            remainingSeconds = safeDuration,
            isRunning = true,
            isPaused = false,
            isExpired = false
        )
        launchTicker()
    }

    fun resume(
        callbacks: TimerCallbacks = activeCallbacks,
        expirationActionProvider: () -> TimerExpirationAction = resolveExpirationProvider
    ) {
        val current = _state.value
        if (current.isExpired || current.remainingSeconds <= 0) return
        activeCallbacks = callbacks
        resolveExpirationProvider = expirationActionProvider
        _state.update { it.copy(isRunning = true, isPaused = false) }
        launchTicker()
    }

    fun pause() {
        timerJob?.cancel()
        timerJob = null
        _state.update { it.copy(isRunning = false, isPaused = true) }
    }

    fun stop() {
        timerJob?.cancel()
        timerJob = null
        _state.update { it.copy(isRunning = false) }
    }

    fun reset(durationSeconds: Int) {
        stop()
        val safeDuration = durationSeconds.coerceAtLeast(1)
        _state.value = TimerSnapshot(
            totalSeconds = safeDuration,
            remainingSeconds = safeDuration,
            isRunning = false,
            isPaused = false,
            isExpired = false
        )
    }

    /**
     * Adds extra seconds (e.g., +30s from Extra Time lifeline) to both remaining and total bounds.
     */
    fun addBonusSeconds(extraSeconds: Int) {
        if (extraSeconds <= 0) return
        _state.update { cur ->
            val newRemaining = cur.remainingSeconds + extraSeconds
            cur.copy(
                remainingSeconds = newRemaining,
                totalSeconds = maxOf(cur.totalSeconds, newRemaining),
                isExpired = false
            )
        }
    }

    private fun launchTicker() {
        timerJob?.cancel()
        timerJob = scope.launch {
            while (isActive) {
                delay(tickIntervalMs)
                val current = _state.value
                if (!current.isRunning || current.isPaused || current.isExpired) break

                val nextSec = (current.remainingSeconds - 1).coerceAtLeast(0)
                val isUrgent = nextSec in 1..5
                val isWarning = nextSec in 6..10
                val expired = nextSec == 0

                _state.update {
                    it.copy(
                        remainingSeconds = nextSec,
                        isRunning = !expired,
                        isExpired = expired
                    )
                }

                if (expired) {
                    val action = resolveExpirationProvider()
                    activeCallbacks.onExpire(action)
                    break
                } else {
                    activeCallbacks.onTick(nextSec, isWarning, isUrgent)
                }
            }
        }
    }
}
