package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MusicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.KbcRewardLadder
import com.example.data.model.LifelineType
import com.example.data.model.LocalizedUiCopy
import com.example.data.model.QuizMode
import com.example.ui.components.AnswerVisualState
import com.example.ui.components.CountdownRing
import com.example.ui.components.KbcOptionPlate
import com.example.ui.theme.ArenaCrimsonContainer
import com.example.ui.theme.ArenaCrimsonWrong
import com.example.ui.theme.ArenaCyanAccent
import com.example.ui.theme.ArenaEmeraldContainer
import com.example.ui.theme.ArenaEmeraldCorrect
import com.example.ui.theme.ArenaGoldBright
import com.example.ui.theme.ArenaGoldPrimary
import com.example.ui.theme.ArenaNavyCard
import com.example.ui.theme.ArenaNavyDeep
import com.example.ui.theme.ArenaPurpleRoyal
import com.example.viewmodel.AskExpertSession
import com.example.viewmodel.AudiencePollSession
import com.example.viewmodel.LiveQuizState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizCompetitionScreen(
    uiCopy: LocalizedUiCopy,
    state: LiveQuizState,
    sfxEnabled: Boolean,
    bgMusicEnabled: Boolean,
    onExit: () -> Unit,
    onSelectOption: (Int) -> Unit,
    onLockAnswer: () -> Unit,
    onHostReveal: () -> Unit,
    onNextQuestion: () -> Unit,
    onUseLifeline: (LifelineType) -> Unit,
    onRecordAudienceVote: (Int) -> Unit,
    onCloseAudiencePoll: () -> Unit,
    onSubmitExpert: (String, Int?, String) -> Unit,
    onTogglePause: () -> Unit,
    onToggleFullScreen: () -> Unit,
    onToggleSfx: () -> Unit,
    onToggleMusic: () -> Unit,
    onTriggerBuzzer: (String) -> Unit,
    onOpenScoreboard: () -> Unit,
    onFinishEarly: () -> Unit
) {
    var showExitConfirm by remember { mutableStateOf(false) }
    var showLadderDialog by remember { mutableStateOf(false) }

    BackHandler { showExitConfirm = true }

    val question = state.currentQuestion
    val total = state.questions.size.coerceAtLeast(1)
    val qNumberStr = "Question ${(state.currentIndex + 1).toString().padStart(2, '0')} of ${total.toString().padStart(2, '0')}"
    val kbcTier = KbcRewardLadder.rewardForCorrectCount(state.correctCount, total)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(ArenaPurpleRoyal.copy(alpha = 0.72f), ArenaNavyCard, ArenaNavyDeep),
                    radius = 1400f
                )
            )
    ) {
        if (question == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Preparing questions...", color = Color.White)
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Broadcast HUD Bar (collapsible in full-screen/projector mode)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!state.fullScreenMode) {
                        IconButton(
                            onClick = { showExitConfirm = true },
                            modifier = Modifier.size(44.dp).testTag("quiz_exit_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Exit quiz", tint = Color.White)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = qNumberStr,
                            style = MaterialTheme.typography.titleMedium,
                            color = ArenaGoldBright,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.config.topic} • ${state.config.mode.title}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                            maxLines = 1
                        )
                    }

                    // Audio & Fullscreen controls
                    IconButton(onClick = onToggleSfx, modifier = Modifier.size(44.dp)) {
                        Icon(
                            if (sfxEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Toggle sound effects",
                            tint = ArenaGoldPrimary
                        )
                    }
                    IconButton(onClick = onToggleMusic, modifier = Modifier.size(44.dp)) {
                        Icon(
                            if (bgMusicEnabled) Icons.Default.MusicNote else Icons.Default.MusicOff,
                            contentDescription = "Toggle background music",
                            tint = if (bgMusicEnabled) ArenaCyanAccent else Color.White.copy(alpha = 0.55f)
                        )
                    }
                    IconButton(onClick = onToggleFullScreen, modifier = Modifier.size(44.dp)) {
                        Icon(
                            if (state.fullScreenMode) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                            contentDescription = "Toggle full-screen competition mode",
                            tint = Color.White
                        )
                    }
                }
            }

            // Progress Bar + Score + Reward Ladder + Timer Row
            item {
                LinearProgressIndicator(
                    progress = { (state.currentIndex + 1).toFloat() / total.toFloat() },
                    color = ArenaGoldPrimary,
                    trackColor = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ArenaNavyCard.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, ArenaGoldPrimary.copy(alpha = 0.55f))
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
                            Text(uiCopy.scoreLabel.uppercase(), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                            Text("${state.score} pts", style = MaterialTheme.typography.titleMedium, color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (state.config.mode != QuizMode.PRACTICE) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CountdownRing(
                                timeRemaining = state.timeRemainingSec,
                                totalTime = state.config.timePerQuestionSec
                            )
                            if (state.config.mode == QuizMode.HOST_MODE) {
                                IconButton(onClick = onTogglePause, modifier = Modifier.size(44.dp)) {
                                    Icon(
                                        if (state.timerPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                        contentDescription = "Pause or resume timer",
                                        tint = ArenaGoldBright
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        onClick = { showLadderDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        color = ArenaPurpleRoyal.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, ArenaGoldPrimary.copy(alpha = 0.7f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = "Reward Ladder", tint = ArenaGoldBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(kbcTier, style = MaterialTheme.typography.labelLarge, color = ArenaGoldBright, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Active Participant / Team Turn + Buzzer Bar (Team / Multiplayer / Host)
            if (state.config.participants.size > 1 || state.config.buzzerEnabled) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ArenaNavyCard.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, ArenaCyanAccent.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Gavel, contentDescription = null, tint = ArenaCyanAccent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (state.buzzerWinner != null) "Buzzer Winner: ${state.buzzerWinner}"
                                    else "Active Turn: ${state.activeParticipantName}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ArenaCyanAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = onOpenScoreboard) {
                                    Icon(Icons.Default.Scoreboard, contentDescription = null, tint = ArenaGoldPrimary, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Scoreboard", color = ArenaGoldPrimary)
                                }
                            }
                            if (state.config.buzzerEnabled && !state.answerRevealed) {
                                Spacer(Modifier.height(6.dp))
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(state.config.participants) { team ->
                                        val isWinner = state.buzzerWinner == team
                                        FilterChip(
                                            selected = isWinner,
                                            onClick = { onTriggerBuzzer(team) },
                                            label = { Text("BUZZ: $team (${state.participantScores[team] ?: 0})") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Lifelines Bar
            if (state.config.lifelinesEnabled && !state.fullScreenMode) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(LifelineType.entries) { life ->
                            val left = state.remainingLifelines[life] ?: 0
                            Surface(
                                onClick = { if (left > 0) onUseLifeline(life) },
                                enabled = left > 0 && !state.answerRevealed && state.lockedOption == null && !state.replacingQuestion,
                                shape = RoundedCornerShape(50),
                                color = if (left > 0) ArenaPurpleRoyal.copy(alpha = 0.85f) else ArenaNavyCard.copy(alpha = 0.4f),
                                border = BorderStroke(
                                    1.dp,
                                    if (left > 0) ArenaGoldPrimary else Color.White.copy(alpha = 0.16f)
                                ),
                                modifier = Modifier.testTag("lifeline_${life.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${life.shortLabel} ($left)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (left > 0) ArenaGoldBright else Color.White.copy(alpha = 0.4f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Illuminated Question Panel
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ArenaNavyCard.copy(alpha = 0.95f),
                    border = BorderStroke(
                        2.dp,
                        Brush.horizontalGradient(listOf(ArenaGoldPrimary, ArenaGoldBright, ArenaGoldPrimary))
                    ),
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = question.subtopic.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaCyanAccent
                            )
                            Text(
                                text = question.difficulty.label.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaGoldPrimary
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        if (state.replacingQuestion) {
                            CircularProgressIndicator(color = ArenaGoldPrimary, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Fetching fresh verified replacement question...", color = Color.White)
                        } else {
                            Text(
                                text = question.questionText,
                                style = if (state.config.projectorMode || state.fullScreenMode) {
                                    MaterialTheme.typography.headlineMedium
                                } else {
                                    MaterialTheme.typography.headlineSmall
                                },
                                color = Color.White,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().testTag("quiz_question_text")
                            )
                        }
                    }
                }
            }

            // Expert or Audience Poll Finalized Summary Banner (if used on this question)
            if (state.audiencePoll.finalized && state.audiencePoll.totalVotes > 0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ArenaNavyCard,
                        border = BorderStroke(1.dp, ArenaCyanAccent),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            listOf("A", "B", "C", "D").forEachIndexed { idx, letter ->
                                Text(
                                    text = "$letter: ${state.audiencePoll.percent(idx)}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ArenaCyanAccent
                                )
                            }
                        }
                    }
                }
            }
            if (state.askExpert.finalized) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = ArenaNavyCard,
                        border = BorderStroke(1.dp, ArenaGoldPrimary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            val opt = state.askExpert.suggestedOption?.let { "Option ${'A' + it}" } ?: "No option chosen"
                            Text(
                                text = "Expert (${state.askExpert.expertName}): $opt",
                                style = MaterialTheme.typography.titleSmall,
                                color = ArenaGoldBright
                            )
                            if (state.askExpert.expertNote.isNotBlank()) {
                                Text(state.askExpert.expertNote, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                            }
                        }
                    }
                }
            }

            // Four Professionally Designed Answer Plates (2x2 on tablet/landscape, stacked on phones)
            item {
                val letters = listOf("A", "B", "C", "D")
                val options = question.options

                fun stateForOption(idx: Int): AnswerVisualState = when {
                    idx in state.eliminatedOptions -> AnswerVisualState.ELIMINATED
                    state.answerRevealed -> when {
                        idx == question.correctIndex -> AnswerVisualState.CORRECT
                        idx == state.lockedOption || idx == state.wrongFirstAttemptOption -> AnswerVisualState.WRONG
                        else -> AnswerVisualState.NORMAL
                    }
                    idx == state.wrongFirstAttemptOption -> AnswerVisualState.WRONG
                    idx == state.lockedOption || idx == state.selectedOption -> AnswerVisualState.SELECTED
                    else -> AnswerVisualState.NORMAL
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 560.dp
                    if (isWide) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.weight(1f)) {
                                    KbcOptionPlate(letters[0], options[0], stateForOption(0), !state.answerRevealed && state.lockedOption == null, "option_a") { onSelectOption(0) }
                                }
                                Box(Modifier.weight(1f)) {
                                    KbcOptionPlate(letters[1], options[1], stateForOption(1), !state.answerRevealed && state.lockedOption == null, "option_b") { onSelectOption(1) }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(Modifier.weight(1f)) {
                                    KbcOptionPlate(letters[2], options[2], stateForOption(2), !state.answerRevealed && state.lockedOption == null, "option_c") { onSelectOption(2) }
                                }
                                Box(Modifier.weight(1f)) {
                                    KbcOptionPlate(letters[3], options[3], stateForOption(3), !state.answerRevealed && state.lockedOption == null, "option_d") { onSelectOption(3) }
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            options.forEachIndexed { idx, optText ->
                                KbcOptionPlate(
                                    letter = letters[idx],
                                    text = optText,
                                    visualState = stateForOption(idx),
                                    enabled = !state.answerRevealed && state.lockedOption == null,
                                    testTag = "option_${letters[idx].lowercase()}",
                                    onClick = { onSelectOption(idx) }
                                )
                            }
                        }
                    }
                }
            }

            // Lock Answer / Host Reveal / Next Question Action Controls
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    if (!state.answerRevealed && state.lockedOption == null && state.selectedOption != null) {
                        Button(
                            onClick = onLockAnswer,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArenaGoldPrimary,
                                contentColor = ArenaNavyDeep
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("lock_answer_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${uiCopy.lockAnswer} (${'A' + state.selectedOption})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Host Mode manual answer reveal (keeps answer hidden from participants until Quizmaster reveals)
                    if (state.config.mode == QuizMode.HOST_MODE && !state.answerRevealed && (state.lockedOption != null || state.hostAnswerHidden)) {
                        Button(
                            onClick = onHostReveal,
                            colors = ButtonDefaults.buttonColors(containerColor = ArenaCyanAccent, contentColor = ArenaNavyDeep),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("host_reveal_button")
                        ) {
                            Icon(Icons.Default.Visibility, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (state.lockedOption != null) "Quizmaster: Reveal Locked Answer" else "Quizmaster: Reveal Correct Answer",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Verification Banner + Explanation + Source Reference
                    AnimatedVisibility(
                        visible = state.answerRevealed,
                        enter = fadeIn() + slideInVertically { it / 3 }
                    ) {
                        val wasCorrect = state.lockedOption == question.correctIndex
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (wasCorrect) ArenaEmeraldContainer else ArenaCrimsonContainer,
                            border = BorderStroke(
                                1.5.dp,
                                if (wasCorrect) ArenaEmeraldCorrect else ArenaCrimsonWrong
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (wasCorrect) Icons.Default.CheckCircle else Icons.Default.Close,
                                        contentDescription = null,
                                        tint = Color.White
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (wasCorrect) uiCopy.correctBanner else "${uiCopy.incorrectBanner} — Correct: ${'A' + question.correctIndex}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "${uiCopy.explanationLabel}: ${question.explanation}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.94f)
                                )
                                Text(
                                    text = "${uiCopy.sourceLabel}: ${question.sourceReference}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ArenaGoldBright
                                )
                            }
                        }
                    }

                    if (state.answerRevealed) {
                        Button(
                            onClick = onNextQuestion,
                            colors = ButtonDefaults.buttonColors(containerColor = ArenaGoldPrimary, contentColor = ArenaNavyDeep),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .testTag("next_question_button")
                        ) {
                            Text(
                                text = if (state.currentIndex + 1 >= total) "View Final Results & Certificate" else uiCopy.nextQuestion,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }
        }
    }

    // Authentic Audience Poll Live Tally Dialog (Zero Fabricated Percentages!)
    if (state.audiencePoll.active) {
        AudiencePollDialog(
            poll = state.audiencePoll,
            onVote = onRecordAudienceVote,
            onDone = onCloseAudiencePoll
        )
    }

    // Authentic Ask an Expert Input Dialog (Zero Fabricated Responses!)
    if (state.askExpert.active) {
        AskExpertDialog(
            onSubmit = onSubmitExpert
        )
    }

    // KBC Reward Ladder Modal
    if (showLadderDialog) {
        AlertDialog(
            onDismissRequest = { showLadderDialog = false },
            title = { Text("KBC-Style Reward Ladder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    KbcRewardLadder.milestones.reversed().forEach { (step, reward) ->
                        val reached = state.correctCount >= step
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (reached) ArenaGoldPrimary.copy(alpha = 0.22f) else Color.Transparent)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Milestone $step", style = MaterialTheme.typography.labelMedium)
                            Text(
                                reward,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (reached) ArenaGoldPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLadderDialog = false }) { Text("Close") }
            }
        )
    }

    // Exit Confirmation (auto-saved!)
    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text("Leave Active Competition?") },
            text = { Text("Your progress is auto-saved locally so you can resume anytime, or finish now to view your results.") },
            confirmButton = {
                Button(onClick = { showExitConfirm = false; onFinishEarly() }) {
                    Text("Finish & Score")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { showExitConfirm = false; onExit() }) { Text("Save & Exit") }
                    TextButton(onClick = { showExitConfirm = false }) { Text("Continue") }
                }
            }
        )
    }
}

@Composable
private fun AudiencePollDialog(
    poll: AudiencePollSession,
    onVote: (Int) -> Unit,
    onDone: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text("Live Audience Poll Tally") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Collect real votes from audience members or participants by tapping their chosen option below. Total votes: ${poll.totalVotes}",
                    style = MaterialTheme.typography.bodySmall
                )
                listOf("A" to poll.votesA, "B" to poll.votesB, "C" to poll.votesC, "D" to poll.votesD).forEachIndexed { idx, (letter, count) ->
                    val pct = poll.percent(idx)
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Option $letter — $count votes ($pct%)", style = MaterialTheme.typography.labelLarge)
                            OutlinedButton(onClick = { onVote(idx) }, modifier = Modifier.height(36.dp)) {
                                Text("+1 Vote $letter")
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { pct / 100f },
                            color = ArenaGoldPrimary,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDone) { Text("Apply Live Poll") }
        }
    )
}

@Composable
private fun AskExpertDialog(
    onSubmit: (String, Int?, String) -> Unit
) {
    var expertName by remember { mutableStateOf("") }
    var chosenOpt by remember { mutableStateOf<Int?>(null) }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { onSubmit(expertName, chosenOpt, note) },
        title = { Text("Ask an Expert — Live Input") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Consult your live subject expert (in person or on call) and log their recommendation below.",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = expertName,
                    onValueChange = { expertName = it },
                    label = { Text("Expert Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("A", "B", "C", "D").forEachIndexed { idx, letter ->
                        FilterChip(
                            selected = chosenOpt == idx,
                            onClick = { chosenOpt = idx },
                            label = { Text(letter) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Expert's Reasoning / Tip") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSubmit(expertName, chosenOpt, note) }) {
                Text("Record Expert Advice")
            }
        }
    )
}
