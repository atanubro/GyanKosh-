package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LocalHistoryEntity
import com.example.data.model.CompetitionHistoryDoc
import com.example.data.model.KbcRewardLadder
import com.example.data.model.LeaderboardEntryDoc
import com.example.data.model.QuizMode
import com.example.data.model.QuizResultSummary
import com.example.ui.components.ArenaTopBar
import com.example.ui.components.GoldAccentCard
import com.example.ui.components.MetricPill
import com.example.ui.theme.ArenaCrimsonWrong
import com.example.ui.theme.ArenaCyanAccent
import com.example.ui.theme.ArenaEmeraldCorrect
import com.example.ui.theme.ArenaGoldBright
import com.example.ui.theme.ArenaGoldDark
import com.example.ui.theme.ArenaGoldPrimary
import com.example.ui.theme.ArenaNavyCard
import com.example.ui.theme.ArenaNavyDeep
import com.example.ui.theme.ArenaPurpleGlow
import com.example.ui.theme.ArenaPurpleRoyal
import com.example.viewmodel.CloudUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class AttemptFilter(val label: String) {
    ALL("All"),
    CORRECT("Correct"),
    INCORRECT("Incorrect"),
    SKIPPED("Skipped")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ResultsScreen(
    summary: QuizResultSummary?,
    onBackHome: () -> Unit,
    onExportPdf: () -> Unit,
    onExportCertificate: () -> Unit,
    onExportExcel: () -> Unit,
    onExportCsv: () -> Unit
) {
    BackHandler { onBackHome() }

    var selectedFilter by remember { mutableStateOf(AttemptFilter.ALL) }

    Column(modifier = Modifier.fillMaxSize()) {
        ArenaTopBar(
            title = "Results & Analytics",
            subtitle = summary?.competitionName ?: "Competition Summary",
            onBack = onBackHome
        )

        if (summary == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Complete a quiz to view detailed scores, accuracy statistics, and answer review.")
            }
            return
        }

        val animatedAccuracy by animateFloatAsState(
            targetValue = (summary.accuracyPercent / 100.0).toFloat().coerceIn(0f, 1f),
            animationSpec = tween(durationMillis = 850),
            label = "accuracySweep"
        )
        val avgTimePerQ = if (summary.totalQuestions > 0) summary.timeTakenSeconds / summary.totalQuestions else 0
        val kbcMilestone = remember(summary) {
            if (summary.mode == QuizMode.KBC_CHALLENGE) {
                KbcRewardLadder.rewardForCorrectCount(summary.correctCount, summary.totalQuestions)
            } else null
        }

        val filteredRecords = remember(summary.records, selectedFilter) {
            when (selectedFilter) {
                AttemptFilter.ALL -> summary.records
                AttemptFilter.CORRECT -> summary.records.filter { it.isCorrect }
                AttemptFilter.INCORRECT -> summary.records.filter { !it.isCorrect && !it.isSkipped }
                AttemptFilter.SKIPPED -> summary.records.filter { it.isSkipped }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .testTag("results_lazy_column"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. GyanKosh Victory Hero & Animated Accuracy Ring Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(
                        1.6.dp,
                        Brush.linearGradient(listOf(ArenaGoldBright, ArenaGoldPrimary, ArenaGoldDark))
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Image(
                            painter = painterResource(id = R.drawable.img_victory_trophy_1796722785658),
                            contentDescription = "Championship victory trophy",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            ArenaNavyDeep.copy(alpha = 0.92f),
                                            ArenaPurpleRoyal.copy(alpha = 0.80f),
                                            ArenaNavyDeep.copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ArenaGoldPrimary.copy(alpha = 0.2f),
                                    border = BorderStroke(1.dp, ArenaGoldPrimary.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = summary.rankLabel.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ArenaGoldBright,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = "${summary.score} Points",
                                    style = MaterialTheme.typography.displayMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.testTag("results_final_score")
                                )
                                if (kbcMilestone != null) {
                                    Text(
                                        text = "KBC Milestone: $kbcMilestone",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ArenaGoldPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${summary.topic} • ${summary.mode.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = "Duration: ${summary.timeTakenSeconds / 60}m ${summary.timeTakenSeconds % 60}s  •  Avg ${avgTimePerQ}s/Q",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            // Circular Accuracy Gauge
                            Box(
                                modifier = Modifier
                                    .size(94.dp)
                                    .testTag("results_accuracy_gauge"),
                                contentAlignment = Alignment.Center
                            ) {
                                val gaugeColor = when {
                                    summary.accuracyPercent >= 75.0 -> ArenaEmeraldCorrect
                                    summary.accuracyPercent >= 45.0 -> ArenaGoldPrimary
                                    else -> ArenaCrimsonWrong
                                }
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = Stroke(width = 9.dp.toPx(), cap = StrokeCap.Round)
                                    drawArc(
                                        color = Color.White.copy(alpha = 0.14f),
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                    drawArc(
                                        color = gaugeColor,
                                        startAngle = -90f,
                                        sweepAngle = animatedAccuracy * 360f,
                                        useCenter = false,
                                        style = stroke
                                    )
                                }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = String.format(Locale.US, "%.0f%%", summary.accuracyPercent),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "Accuracy",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ArenaGoldBright
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Attempt Statistics Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricPill("Total Qs", "${summary.totalQuestions}", ArenaGoldPrimary, Modifier.weight(1f))
                        MetricPill("Attempted", "${summary.attemptedCount}", ArenaCyanAccent, Modifier.weight(1f))
                        MetricPill("Skipped", "${summary.skippedCount}", Color(0xFFF59E0B), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        MetricPill("Correct", "${summary.correctCount}", ArenaEmeraldCorrect, Modifier.weight(1f))
                        MetricPill("Incorrect", "${summary.incorrectCount}", ArenaCrimsonWrong, Modifier.weight(1f))
                        MetricPill("Avg/Q", "${avgTimePerQ}s", ArenaPurpleGlow, Modifier.weight(1f))
                    }
                }
            }

            // 3. Multi-Participant / Team Standings (when >1 player or team participated)
            if (summary.participantScores.size > 1) {
                item {
                    GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Final Team / Participant Standings",
                                style = MaterialTheme.typography.titleMedium,
                                color = ArenaGoldBright,
                                fontWeight = FontWeight.Bold
                            )
                            summary.participantScores.entries
                                .sortedByDescending { it.value }
                                .forEachIndexed { rank, (name, pts) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#${rank + 1}  $name",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (rank == 0) FontWeight.Bold else FontWeight.Normal
                                        )
                                        Text(
                                            text = "$pts pts",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (rank == 0) ArenaGoldPrimary else ArenaCyanAccent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                        }
                    }
                }
            }

            // 4. Official Downloads & Exports (Saved to Downloads/GyanKosh + Share Sheet)
            item {
                GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Download,
                                contentDescription = null,
                                tint = ArenaGoldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Download Reports & Certificate",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Saves directly to Downloads/GyanKosh and opens share/print options.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onExportCertificate,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ArenaGoldPrimary,
                                contentColor = ArenaNavyDeep
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("export_certificate_button")
                        ) {
                            Icon(Icons.Default.CardMembership, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Download Printable Certificate (PDF)", fontWeight = FontWeight.Bold)
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExportPdf,
                                border = BorderStroke(1.dp, ArenaGoldPrimary.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("export_pdf_button")
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Result PDF")
                            }
                            OutlinedButton(
                                onClick = onExportCsv,
                                border = BorderStroke(1.dp, ArenaCyanAccent.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("export_csv_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Result CSV")
                            }
                            OutlinedButton(
                                onClick = onExportExcel,
                                border = BorderStroke(1.dp, ArenaEmeraldCorrect.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("export_excel_button")
                            ) {
                                Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Excel (.xls)")
                            }
                        }
                    }
                }
            }

            // 5. Topic & Difficulty Performance Breakdown
            val bySubtopic = summary.records.groupBy { it.question.subtopic.ifBlank { it.question.topic } }
            val byDifficulty = summary.records.groupBy { it.question.difficulty.label }
            if (bySubtopic.isNotEmpty() || byDifficulty.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, ArenaPurpleGlow.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Accuracy Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            byDifficulty.forEach { (diffLabel, recs) ->
                                val ok = recs.count { it.isCorrect }
                                val pct = if (recs.isEmpty()) 0f else ok.toFloat() / recs.size.toFloat()
                                AccuracyProgressRow(label = "Difficulty: $diffLabel", correct = ok, total = recs.size, fraction = pct)
                            }
                            bySubtopic.forEach { (sub, recs) ->
                                val ok = recs.count { it.isCorrect }
                                val pct = if (recs.isEmpty()) 0f else ok.toFloat() / recs.size.toFloat()
                                AccuracyProgressRow(label = sub, correct = ok, total = recs.size, fraction = pct)
                            }
                        }
                    }
                }
            }

            // 6. Filterable Attempt Summary & Answer Review
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Summary of Attempts (${filteredRecords.size}/${summary.records.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AttemptFilter.entries) { filter ->
                            val count = when (filter) {
                                AttemptFilter.ALL -> summary.records.size
                                AttemptFilter.CORRECT -> summary.correctCount
                                AttemptFilter.INCORRECT -> summary.incorrectCount
                                AttemptFilter.SKIPPED -> summary.skippedCount
                            }
                            FilterChip(
                                selected = selectedFilter == filter,
                                onClick = { selectedFilter = filter },
                                label = { Text("${filter.label} ($count)") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ArenaGoldPrimary,
                                    selectedLabelColor = ArenaNavyDeep
                                ),
                                modifier = Modifier.testTag("results_filter_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            itemsIndexed(filteredRecords) { _, rec ->
                val accent = when {
                    rec.isCorrect -> ArenaEmeraldCorrect
                    rec.isSkipped -> Color(0xFFF59E0B)
                    else -> ArenaCrimsonWrong
                }
                val statusIcon = when {
                    rec.isCorrect -> Icons.Default.CheckCircle
                    rec.isSkipped -> Icons.Default.RemoveCircleOutline
                    else -> Icons.Default.Close
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = statusIcon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Q${rec.questionIndex + 1}: ${rec.question.questionText}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            val deltaStr = if (rec.pointsDelta > 0) "+${rec.pointsDelta}" else "${rec.pointsDelta}"
                            Text(
                                text = "$deltaStr pts",
                                style = MaterialTheme.typography.labelMedium,
                                color = accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val chosenStr = rec.selectedOption?.let { "${'A' + it}: ${rec.question.options[it]}" }
                            ?: "Skipped / Timed Out"
                        val correctStr = "${'A' + rec.question.correctIndex}: ${rec.question.options[rec.question.correctIndex]}"
                        Text(
                            text = "Your Answer: $chosenStr  •  ${rec.timeSpentSec}s",
                            style = MaterialTheme.typography.bodySmall,
                            color = accent
                        )
                        Text(
                            text = "Correct Answer: $correctStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = ArenaEmeraldCorrect,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (rec.question.explanation.isNotBlank()) {
                            Text(
                                text = rec.question.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (rec.question.sourceReference.isNotBlank()) {
                            Text(
                                text = "Source: ${rec.question.sourceReference}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ArenaGoldPrimary.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            item {
                Button(
                    onClick = onBackHome,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArenaNavyCard,
                        contentColor = ArenaGoldBright
                    ),
                    border = BorderStroke(1.dp, ArenaGoldPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("results_back_home_button")
                ) {
                    Icon(Icons.Default.Home, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Return to GyanKosh Dashboard", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AccuracyProgressRow(
    label: String,
    correct: Int,
    total: Int,
    fraction: Float
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text(
                text = "$correct / $total (${(fraction * 100).toInt()}%)",
                style = MaterialTheme.typography.labelMedium,
                color = ArenaGoldPrimary
            )
        }
        Spacer(Modifier.height(4.dp))
        LinearProgressIndicator(
            progress = { fraction },
            color = if (fraction >= 0.6f) ArenaEmeraldCorrect else ArenaGoldPrimary,
            trackColor = Color.White.copy(alpha = 0.12f),
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
        )
    }
}

@Composable
fun LeaderboardScreen(
    leaderboardState: CloudUiState<List<LeaderboardEntryDoc>>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Column(modifier = Modifier.fillMaxSize()) {
        ArenaTopBar(
            title = "Global Leaderboard",
            subtitle = "Verified Championship Rankings",
            onBack = onBack
        )

        when (leaderboardState) {
            CloudUiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ArenaGoldPrimary)
            }
            is CloudUiState.Error -> Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.padding(16.dp).fillMaxWidth()
            ) {
                Text(leaderboardState.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(14.dp))
            }
            is CloudUiState.Success -> {
                val entries = leaderboardState.data
                if (entries.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ArenaGoldPrimary, modifier = Modifier.size(56.dp))
                            Spacer(Modifier.height(10.dp))
                            Text("Be the First on the Leaderboard!", style = MaterialTheme.typography.titleLarge)
                            Text("Complete any competition to post your verified score.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(entries, key = { _, e -> e.id }) { idx, entry ->
                            val badgeColor = when (idx) {
                                0 -> ArenaGoldPrimary
                                1 -> Color(0xFFC0C0C0)
                                2 -> Color(0xFFCD7F32)
                                else -> ArenaCyanAccent
                            }
                            GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier.size(40.dp).clip(CircleShape).background(badgeColor.copy(alpha = 0.22f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("#${idx + 1}", style = MaterialTheme.typography.titleSmall, color = badgeColor, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.displayName, style = MaterialTheme.typography.titleMedium)
                                        Text("${entry.topic} • ${entry.totalQuestions} Qs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${entry.score} pts", style = MaterialTheme.typography.titleMedium, color = ArenaGoldPrimary, fontWeight = FontWeight.Bold)
                                        Text(String.format(Locale.US, "%.1f%%", entry.accuracyPercent), style = MaterialTheme.typography.labelSmall, color = ArenaEmeraldCorrect)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompetitionHistoryScreen(
    localHistory: List<LocalHistoryEntity>,
    cloudHistoryState: CloudUiState<List<CompetitionHistoryDoc>>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val cloudList = (cloudHistoryState as? CloudUiState.Success)?.data.orEmpty()
    val dateFmt = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())

    Column(modifier = Modifier.fillMaxSize()) {
        ArenaTopBar(
            title = "Competition History",
            subtitle = "Local Offline & Cloud Synced Records",
            onBack = onBack
        )

        if (localHistory.isEmpty() && cloudList.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("No completed competitions yet. Launch a quiz to track your progress!", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(localHistory, key = { it.attemptId }) { item ->
                    GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item.competitionName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                                Text("${item.score} pts", style = MaterialTheme.typography.titleMedium, color = ArenaGoldPrimary, fontWeight = FontWeight.Bold)
                            }
                            Text("${item.topic} • ${item.mode} • ${item.language.uppercase()}", style = MaterialTheme.typography.bodySmall, color = ArenaCyanAccent)
                            Text(
                                "Correct: ${item.correctCount}/${item.totalQuestions} (${String.format(Locale.US, "%.1f%%", item.accuracyPercent)}) • ${item.rankLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = ArenaEmeraldCorrect
                            )
                            Text(
                                "${dateFmt.format(Date(item.createdAtMillis))} • ${if (item.syncedToCloud) "Synced" else "Saved Offline"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
