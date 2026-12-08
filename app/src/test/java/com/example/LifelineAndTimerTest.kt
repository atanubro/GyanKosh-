package com.example

import com.example.data.model.DifficultyLevel
import com.example.data.model.LifelineType
import com.example.data.model.QuestionItem
import com.example.domain.quiz.CompetitionCountdownTimer
import com.example.domain.quiz.LifelineActivationResult
import com.example.domain.quiz.LifelineEffect
import com.example.domain.quiz.LifelineEngine
import com.example.domain.quiz.LifelineRejectionReason
import com.example.domain.quiz.TimerCallbacks
import com.example.domain.quiz.TimerExpirationAction
import com.example.domain.quiz.TimeoutPolicy
import com.example.viewmodel.LifelineTimerViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LifelineAndTimerTest {

    private val sampleQuestion = QuestionItem(
        id = "q_sample",
        topic = "Indian Constitution",
        subtopic = "Articles",
        category = "Defence, Polity & Govt. Bodies",
        language = "en",
        difficulty = DifficultyLevel.MEDIUM,
        questionText = "Which article of the Indian Constitution abolishes untouchability?",
        optionA = "Article 14",
        optionB = "Article 17",
        optionC = "Article 21",
        optionD = "Article 32",
        correctIndex = 1,
        explanation = "Article 17 abolishes untouchability and forbids its practice in any form.",
        sourceReference = "Constitution of India"
    )

    @Test
    fun lifelineEngine_fiftyFiftyEliminatesTwoWrongOptionsAndTracksUsageLimit() {
        val engine = LifelineEngine()
        val initial = engine.createInitialState(
            enabled = true,
            configuredLimits = mapOf(LifelineType.FIFTY_FIFTY to 1)
        )

        val first = engine.activate(
            state = initial,
            type = LifelineType.FIFTY_FIFTY,
            currentQuestion = sampleQuestion,
            isLockedOrRevealed = false,
            rng = Random(42)
        )
        assertTrue(first is LifelineActivationResult.Activated)
        val activated = first as LifelineActivationResult.Activated
        val effect = activated.effect as LifelineEffect.EliminateOptions
        assertEquals(2, effect.removedOptionIndices.size)
        assertFalse(sampleQuestion.correctIndex in effect.removedOptionIndices)
        assertEquals(0, activated.updatedState.remaining(LifelineType.FIFTY_FIFTY))
        assertEquals(1, activated.updatedState.used(LifelineType.FIFTY_FIFTY))

        // Second use on next question must be rejected as limit is exhausted
        val nextQState = activated.updatedState.resetForNextQuestion()
        val second = engine.activate(
            state = nextQState,
            type = LifelineType.FIFTY_FIFTY,
            currentQuestion = sampleQuestion,
            isLockedOrRevealed = false
        )
        assertTrue(second is LifelineActivationResult.Rejected)
        assertEquals(
            LifelineRejectionReason.USAGE_LIMIT_EXHAUSTED,
            (second as LifelineActivationResult.Rejected).reason
        )
    }

    @Test
    fun lifelineEngine_preventsDuplicateSameQuestionActivationAndSupportsRefund() {
        val engine = LifelineEngine()
        val initial = engine.createInitialState(
            enabled = true,
            configuredLimits = mapOf(LifelineType.FIFTY_FIFTY to 2, LifelineType.REPLACE_QUESTION to 1)
        )

        val first = engine.activate(initial, LifelineType.FIFTY_FIFTY, sampleQuestion, false) as LifelineActivationResult.Activated
        // Attempting 50:50 again on the same question should be rejected even with 1 remaining
        val duplicateSameQ = engine.activate(first.updatedState, LifelineType.FIFTY_FIFTY, sampleQuestion, false)
        assertEquals(
            LifelineRejectionReason.ALREADY_USED_ON_QUESTION,
            (duplicateSameQ as LifelineActivationResult.Rejected).reason
        )

        // Replace Question refund restores count when offline replacement is unavailable
        val replaceAct = engine.activate(first.updatedState, LifelineType.REPLACE_QUESTION, sampleQuestion, false) as LifelineActivationResult.Activated
        assertEquals(0, replaceAct.updatedState.remaining(LifelineType.REPLACE_QUESTION))
        val refunded = engine.refundUsage(replaceAct.updatedState, LifelineType.REPLACE_QUESTION)
        assertEquals(1, refunded.remaining(LifelineType.REPLACE_QUESTION))
        assertEquals(0, refunded.used(LifelineType.REPLACE_QUESTION))
    }

    @Test
    fun lifelineEngine_audiencePollExpertAndDoubleChanceFlow() {
        val engine = LifelineEngine()
        val initial = engine.createInitialState(
            enabled = true,
            configuredLimits = mapOf(
                LifelineType.AUDIENCE_POLL to 1,
                LifelineType.ASK_EXPERT to 1,
                LifelineType.DOUBLE_CHANCE to 1
            )
        )

        // Audience Poll tallies votes accurately
        val pollAct = engine.activate(initial, LifelineType.AUDIENCE_POLL, sampleQuestion, false) as LifelineActivationResult.Activated
        var s = engine.recordAudienceVote(pollAct.updatedState, 1)
        s = engine.recordAudienceVote(s, 1)
        s = engine.recordAudienceVote(s, 0)
        s = engine.finalizeAudiencePoll(s)
        assertEquals(3, s.audiencePoll.totalVotes)
        assertEquals(66, s.audiencePoll.percent(1))
        assertTrue(s.audiencePoll.finalized)

        // Ask an Expert records live advice
        val expAct = engine.activate(s, LifelineType.ASK_EXPERT, sampleQuestion, false) as LifelineActivationResult.Activated
        s = engine.submitExpertAdvice(expAct.updatedState, "Prof. Rao", 1, "Article 17 covers untouchability.")
        assertEquals("Prof. Rao", s.askExpert.expertName)
        assertEquals(1, s.askExpert.suggestedOption)

        // Double Chance recovers on first wrong lock, then disarms for second lock
        val dcAct = engine.activate(s, LifelineType.DOUBLE_CHANCE, sampleQuestion, false) as LifelineActivationResult.Activated
        val firstTry = engine.evaluateDoubleChanceOnLock(dcAct.updatedState, chosenOption = 0, correctIndex = 1)
        assertTrue(firstTry.recoveredSecondAttempt)
        assertEquals(0, firstTry.updatedState.wrongFirstAttemptOption)
        assertFalse(firstTry.updatedState.doubleChanceArmed)

        val secondTry = engine.evaluateDoubleChanceOnLock(firstTry.updatedState, chosenOption = 2, correctIndex = 1)
        assertFalse(secondTry.recoveredSecondAttempt)
    }

    @Test
    fun timeoutPolicy_resolvesAutoSubmitPenaltyAndSkippedCorrectly() {
        assertEquals(
            TimerExpirationAction.AutoSubmitSelected(2),
            TimeoutPolicy.resolveExpirationAction(selectedOption = 2, negativeMarkingEnabled = true, penaltyMarks = 5)
        )
        assertEquals(
            TimerExpirationAction.ApplyTimeoutPenalty(5),
            TimeoutPolicy.resolveExpirationAction(selectedOption = null, negativeMarkingEnabled = true, penaltyMarks = 5)
        )
        assertEquals(
            TimerExpirationAction.MarkTimedOutSkipped,
            TimeoutPolicy.resolveExpirationAction(selectedOption = null, negativeMarkingEnabled = false, penaltyMarks = 5)
        )
    }

    @Test
    fun countdownTimer_triggersTickAndAutoSubmitOrPenaltyCallbacks() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val timer = CompetitionCountdownTimer(scope = scope, tickIntervalMs = 20L)
            val ticked = mutableListOf<Int>()
            var expiredAction: TimerExpirationAction? = null

            timer.start(
                durationSeconds = 3,
                callbacks = TimerCallbacks(
                    onTick = { rem, _, _ -> ticked.add(rem) },
                    onExpire = { action -> expiredAction = action }
                ),
                expirationActionProvider = {
                    TimeoutPolicy.resolveExpirationAction(
                        selectedOption = null,
                        negativeMarkingEnabled = true,
                        penaltyMarks = 4
                    )
                }
            )

            delay(140L)
            assertEquals(listOf(2, 1), ticked)
            assertEquals(TimerExpirationAction.ApplyTimeoutPenalty(4), expiredAction)
            assertTrue(timer.state.value.isExpired)
            assertEquals(0, timer.state.value.remainingSeconds)

            // Test bonus time addition (+30s lifeline)
            timer.reset(10)
            timer.addBonusSeconds(30)
            assertEquals(40, timer.state.value.remainingSeconds)
            assertEquals(40, timer.state.value.totalSeconds)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun lifelineTimerViewModel_coordinatesLifelineLimitsAndTimerBonus() {
        val vm = LifelineTimerViewModel(tickIntervalMs = 50L)
        vm.configureSession(
            lifelinesEnabled = true,
            lifelineLimits = mapOf(
                LifelineType.EXTRA_TIME to 2,
                LifelineType.SKIP_QUESTION to 1
            ),
            timePerQuestionSeconds = 20
        )

        assertEquals(20, vm.timerState.value.remainingSeconds)
        val extraRes = vm.activateLifeline(
            type = LifelineType.EXTRA_TIME,
            currentQuestion = sampleQuestion,
            isLockedOrRevealed = false,
            extraTimeBonusSec = 30
        )
        assertTrue(extraRes is LifelineActivationResult.Activated)
        assertEquals(50, vm.timerState.value.remainingSeconds)
        assertEquals(1, vm.lifelineState.value.remaining(LifelineType.EXTRA_TIME))

        val skipRes = vm.activateLifeline(
            type = LifelineType.SKIP_QUESTION,
            currentQuestion = sampleQuestion,
            isLockedOrRevealed = false
        )
        assertTrue(skipRes is LifelineActivationResult.Activated)
        assertEquals(0, vm.lifelineState.value.remaining(LifelineType.SKIP_QUESTION))
        assertFalse(vm.lifelineState.value.canUse(LifelineType.SKIP_QUESTION))
    }
}
