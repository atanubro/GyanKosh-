package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ManagedCompetitionDoc
import com.example.ui.components.ArenaTopBar
import com.example.ui.components.GoldAccentCard
import com.example.ui.theme.ArenaCyanAccent
import com.example.ui.theme.ArenaEmeraldCorrect
import com.example.ui.theme.ArenaGoldBright
import com.example.ui.theme.ArenaGoldPrimary
import com.example.ui.theme.ArenaNavyDeep
import com.example.viewmodel.CloudUiState
import com.example.viewmodel.LiveQuizState

@Composable
fun QuizmasterDashboardScreen(
    competitionsState: CloudUiState<List<ManagedCompetitionDoc>>,
    defaultLanguage: String,
    onBack: () -> Unit,
    onCreateOrUpdate: (ManagedCompetitionDoc) -> Unit,
    onDelete: (String) -> Unit,
    onLaunch: (ManagedCompetitionDoc) -> Unit,
    onOpenScoreboard: () -> Unit
) {
    BackHandler { onBack() }

    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = ArenaGoldPrimary,
                contentColor = ArenaNavyDeep,
                modifier = Modifier.testTag("create_competition_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Create Competition")
            }
        }
    ) { pad ->
        Column(modifier = Modifier.fillMaxSize().padding(pad)) {
            ArenaTopBar(
                title = "Quizmaster Dashboard",
                subtitle = "Create Competitions, Teams, Rounds & Host Controls",
                onBack = onBack,
                actions = {
                    IconButton(onClick = onOpenScoreboard, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Default.Scoreboard, contentDescription = "Live Scoreboard", tint = ArenaGoldPrimary)
                    }
                }
            )

            when (competitionsState) {
                CloudUiState.Loading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ArenaGoldPrimary)
                    }
                }
                is CloudUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.padding(16.dp).fillMaxWidth()
                    ) {
                        Text(
                            competitionsState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                is CloudUiState.Success -> {
                    val list = competitionsState.data
                    if (list.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = ArenaGoldPrimary, modifier = Modifier.size(56.dp))
                                Spacer(Modifier.height(12.dp))
                                Text("No Managed Competitions Yet", style = MaterialTheme.typography.titleLarge)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Tap + to register teams, set negative marking, configure 60+ MCQ rounds, and host live competitions.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(list, key = { it.id }) { comp ->
                                GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(comp.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                                Text(
                                                    "${comp.topic} • ${comp.questionCount} Qs • ${comp.timePerQuestionSec}s/Q",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = ArenaGoldPrimary.copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    comp.status,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ArenaGoldPrimary,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Teams (${comp.participantNames.size}): ${comp.participantNames.joinToString(", ")}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = ArenaCyanAccent
                                        )
                                        Text(
                                            text = "Scoring: +${comp.marksCorrect} / ${if (comp.negativeMarkingEnabled) "-${comp.marksIncorrect}" else "No Negative"} • Lifelines: ${if (comp.lifelinesEnabled) "ON" else "OFF"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onLaunch(comp) },
                                                colors = ButtonDefaults.buttonColors(containerColor = ArenaGoldPrimary, contentColor = ArenaNavyDeep),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Host Live", fontWeight = FontWeight.Bold)
                                            }
                                            OutlinedButton(onClick = { onDelete(comp.id) }) {
                                                Icon(Icons.Default.Delete, contentDescription = "Delete competition")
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
    }

    if (showCreateDialog) {
        CreateCompetitionDialog(
            defaultLanguage = defaultLanguage,
            onDismiss = { showCreateDialog = false },
            onSave = { doc ->
                onCreateOrUpdate(doc)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateCompetitionDialog(
    defaultLanguage: String,
    onDismiss: () -> Unit,
    onSave: (ManagedCompetitionDoc) -> Unit
) {
    var name by remember { mutableStateOf("Annual Inter-College Quiz") }
    var topic by remember { mutableStateOf("General Knowledge") }
    var countStr by remember { mutableStateOf("60") }
    var timeStr by remember { mutableStateOf("30") }
    var marksStr by remember { mutableStateOf("10") }
    var negStr by remember { mutableStateOf("2") }
    var negEnabled by remember { mutableStateOf(true) }
    var lifelinesEnabled by remember { mutableStateOf(true) }
    var teamsCsv by remember { mutableStateOf("Team Alpha, Team Beta, Team Gamma, Team Delta") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Managed Competition") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Competition Name") }, singleLine = true)
                OutlinedTextField(value = topic, onValueChange = { topic = it }, label = { Text("Topic") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = countStr, onValueChange = { countStr = it.filter(Char::isDigit) }, label = { Text("Questions") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = timeStr, onValueChange = { timeStr = it.filter(Char::isDigit) }, label = { Text("Sec / Q") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = marksStr, onValueChange = { marksStr = it.filter(Char::isDigit) }, label = { Text("+Marks") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = negStr, onValueChange = { negStr = it.filter(Char::isDigit) }, label = { Text("-Marks") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = teamsCsv, onValueChange = { teamsCsv = it }, label = { Text("Teams / Participants (comma separated)") })
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Negative Marking", modifier = Modifier.weight(1f))
                    Switch(checked = negEnabled, onCheckedChange = { negEnabled = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Enable Lifelines", modifier = Modifier.weight(1f))
                    Switch(checked = lifelinesEnabled, onCheckedChange = { lifelinesEnabled = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val teams = teamsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Team Alpha", "Team Beta") }
                onSave(
                    ManagedCompetitionDoc(
                        name = name.trim().ifBlank { "Quiz Competition" },
                        topic = topic.trim().ifBlank { "General Knowledge" },
                        mode = "HOST_MODE",
                        difficulty = "PROGRESSIVE",
                        language = defaultLanguage,
                        questionCount = (countStr.toLongOrNull() ?: 60L).coerceIn(10L, 200L),
                        timePerQuestionSec = (timeStr.toLongOrNull() ?: 30L).coerceIn(5L, 300L),
                        marksCorrect = (marksStr.toLongOrNull() ?: 10L).coerceIn(1L, 1000L),
                        marksIncorrect = (negStr.toLongOrNull() ?: 2L).coerceIn(0L, 1000L),
                        negativeMarkingEnabled = negEnabled,
                        lifelinesEnabled = lifelinesEnabled,
                        status = "LIVE",
                        participantNames = teams,
                        participantScores = List(teams.size) { 0L }
                    )
                )
            }) {
                Text("Save Competition")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun LiveScoreboardScreen(
    liveState: LiveQuizState,
    onBack: () -> Unit,
    onAdjustScore: (String, Int) -> Unit,
    onToggleTieBreaker: () -> Unit
) {
    BackHandler { onBack() }

    val ranked = remember(liveState.participantScores) {
        liveState.participantScores.entries
            .sortedByDescending { it.value }
            .ifEmpty { listOf("Team Alpha" to 0, "Team Beta" to 0).map { java.util.AbstractMap.SimpleEntry(it.first, it.second) } }
    }
    val hasTieAtTop = ranked.size >= 2 && ranked[0].value == ranked[1].value && ranked[0].value > 0

    Column(modifier = Modifier.fillMaxSize()) {
        ArenaTopBar(
            title = "Live Scoreboard",
            subtitle = "${liveState.config.competitionName} • Projector Ready",
            onBack = onBack
        )

        if (hasTieAtTop || liveState.tieBreakerActive) {
            Surface(
                color = ArenaGoldPrimary.copy(alpha = 0.2f),
                border = BorderStroke(1.5.dp, ArenaGoldPrimary),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = ArenaGoldBright)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (liveState.tieBreakerActive) "TIE-BREAKER ROUND ACTIVE" else "TOP SCORE TIED! Trigger Sudden-Death Tie-Breaker",
                        style = MaterialTheme.typography.titleSmall,
                        color = ArenaGoldBright,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onToggleTieBreaker,
                        colors = ButtonDefaults.buttonColors(containerColor = ArenaGoldPrimary, contentColor = ArenaNavyDeep)
                    ) {
                        Text(if (liveState.tieBreakerActive) "End" else "Tie-Breaker")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            itemsIndexed(ranked) { idx, entry ->
                val medalColor = when (idx) {
                    0 -> ArenaGoldPrimary
                    1 -> Color(0xFFC0C0C0)
                    2 -> Color(0xFFCD7F32)
                    else -> ArenaCyanAccent
                }
                GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(medalColor.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "#${idx + 1}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = medalColor
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.key, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                            Text("${entry.value} points", style = MaterialTheme.typography.titleMedium, color = ArenaEmeraldCorrect, fontWeight = FontWeight.Bold)
                        }
                        IconButton(onClick = { onAdjustScore(entry.key, -5) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Default.Remove, contentDescription = "Deduct 5 points from ${entry.key}")
                        }
                        IconButton(onClick = { onAdjustScore(entry.key, 10) }, modifier = Modifier.size(44.dp)) {
                            Icon(Icons.Default.Add, contentDescription = "Add 10 points to ${entry.key}", tint = ArenaGoldPrimary)
                        }
                    }
                }
            }
        }
    }
}
