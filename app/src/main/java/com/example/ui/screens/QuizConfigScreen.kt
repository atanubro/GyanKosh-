package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DifficultyLevel
import com.example.data.model.LanguageCatalog
import com.example.data.model.LifelineType
import com.example.data.model.QuizConfig
import com.example.data.model.QuizMode
import com.example.ui.components.ArenaTopBar
import com.example.ui.components.GoldAccentCard
import com.example.ui.theme.ArenaEmeraldCorrect
import com.example.ui.theme.ArenaGoldPrimary
import com.example.ui.theme.ArenaNavyDeep
import com.example.viewmodel.GenerationState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizConfigScreen(
    config: QuizConfig,
    generationState: GenerationState,
    onBack: () -> Unit,
    onUpdateConfig: ((QuizConfig) -> QuizConfig) -> Unit,
    onLaunch: (allowPartialOffline: Boolean) -> Unit,
    onCancelGeneration: () -> Unit
) {
    BackHandler { onBack() }

    var customCountText by remember(config.questionCount) { mutableStateOf(config.questionCount.toString()) }
    var newParticipantText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        ArenaTopBar(
            title = "Quiz Configuration",
            subtitle = "Topic: ${config.topic}",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Competition Title & Topic
            item {
                GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = config.competitionName,
                            onValueChange = { v -> onUpdateConfig { it.copy(competitionName = v) } },
                            label = { Text("Competition Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("config_competition_name")
                        )
                        OutlinedTextField(
                            value = config.topic,
                            onValueChange = { v -> onUpdateConfig { it.copy(topic = v) } },
                            label = { Text("Topic / Subject (or Custom Topic)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("config_topic_input")
                        )
                    }
                }
            }

            // Quiz Mode Selector (All 8 Modes)
            item {
                SectionCard("Quiz Mode") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuizMode.entries.forEach { mode ->
                            FilterChip(
                                selected = config.mode == mode,
                                onClick = {
                                    onUpdateConfig {
                                        it.copy(
                                            mode = mode,
                                            timePerQuestionSec = if (mode == QuizMode.RAPID_FIRE) 12 else it.timePerQuestionSec,
                                            lifelinesEnabled = if (mode == QuizMode.RAPID_FIRE) false else it.lifelinesEnabled,
                                            buzzerEnabled = mode in listOf(QuizMode.HOST_MODE, QuizMode.TEAM_COMPETITION, QuizMode.MULTIPLAYER)
                                        )
                                    }
                                },
                                label = { Text(mode.title) },
                                modifier = Modifier.testTag("config_mode_${mode.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Difficulty Levels (All 6)
            item {
                SectionCard("Difficulty Level") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DifficultyLevel.entries.forEach { diff ->
                            FilterChip(
                                selected = config.difficulty == diff,
                                onClick = { onUpdateConfig { it.copy(difficulty = diff) } },
                                label = { Text(diff.label) },
                                modifier = Modifier.testTag("config_diff_${diff.code.lowercase()}")
                            )
                        }
                    }
                }
            }

            // Question Count (60, 75, 100, 150, 200, or custom)
            item {
                SectionCard("Number of Questions (Min 60 for Full Competition)") {
                    val presets = listOf(60, 75, 100, 150, 200)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { count ->
                            FilterChip(
                                selected = config.questionCount == count,
                                onClick = {
                                    customCountText = count.toString()
                                    onUpdateConfig { it.copy(questionCount = count) }
                                },
                                label = { Text("$count Qs") },
                                modifier = Modifier.testTag("config_count_$count")
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = customCountText,
                            onValueChange = { txt ->
                                customCountText = txt.filter { it.isDigit() }.take(3)
                                val parsed = customCountText.toIntOrNull()
                                if (parsed != null && parsed in 10..200) {
                                    onUpdateConfig { it.copy(questionCount = parsed) }
                                }
                            },
                            label = { Text("Custom Count (60–200)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = config.timePerQuestionSec.toString(),
                            onValueChange = { txt ->
                                val parsed = txt.filter { it.isDigit() }.toIntOrNull()
                                if (parsed != null && parsed in 5..300) {
                                    onUpdateConfig { it.copy(timePerQuestionSec = parsed) }
                                }
                            },
                            label = { Text("Timer (sec)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Question Language (Independent across all 14 languages)
            item {
                SectionCard("Question Language (Independent of UI Language)") {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LanguageCatalog.allLanguages.forEach { lang ->
                            FilterChip(
                                selected = config.questionLanguage.equals(lang.code, ignoreCase = true),
                                onClick = { onUpdateConfig { it.copy(questionLanguage = lang.code) } },
                                label = { Text("${lang.englishName} (${lang.nativeName})") }
                            )
                        }
                    }
                }
            }

            // Scoring & Negative Marking
            item {
                SectionCard("Scoring & Competition Rules") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = config.marksCorrect.toString(),
                            onValueChange = { txt ->
                                txt.filter { it.isDigit() }.toIntOrNull()?.let { v ->
                                    onUpdateConfig { it.copy(marksCorrect = v.coerceIn(1, 1000)) }
                                }
                            },
                            label = { Text("Correct (+Marks)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = config.marksIncorrect.toString(),
                            onValueChange = { txt ->
                                txt.filter { it.isDigit() }.toIntOrNull()?.let { v ->
                                    onUpdateConfig { it.copy(marksIncorrect = v.coerceIn(0, 1000)) }
                                }
                            },
                            label = { Text("Wrong (-Marks)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            enabled = config.negativeMarkingEnabled,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    ToggleRow(
                        title = "Enable Negative Marking",
                        checked = config.negativeMarkingEnabled,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(negativeMarkingEnabled = c) } }
                    )
                    ToggleRow(
                        title = "Projector / External Display Presentation Mode",
                        checked = config.projectorMode,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(projectorMode = c) } }
                    )
                    ToggleRow(
                        title = "Enable Buzzer & Tie-Breaker Round",
                        checked = config.buzzerEnabled,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(buzzerEnabled = c) } }
                    )
                }
            }

            // Lifelines Config (All 7 Lifelines with Configurable Limits)
            item {
                SectionCard("KBC-Inspired Lifelines") {
                    ToggleRow(
                        title = "Enable Lifelines",
                        checked = config.lifelinesEnabled,
                        onCheckedChange = { c -> onUpdateConfig { it.copy(lifelinesEnabled = c) } }
                    )
                    if (config.lifelinesEnabled) {
                        Spacer(Modifier.height(6.dp))
                        LifelineType.entries.forEach { life ->
                            val current = config.lifelineLimits[life] ?: 1
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(life.title, style = MaterialTheme.typography.titleSmall)
                                    Text(life.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(
                                    onClick = {
                                        val updated = config.lifelineLimits.toMutableMap()
                                        updated[life] = (current - 1).coerceAtLeast(0)
                                        onUpdateConfig { it.copy(lifelineLimits = updated) }
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = "Decrease ${life.title} limit")
                                }
                                Text("$current", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                IconButton(
                                    onClick = {
                                        val updated = config.lifelineLimits.toMutableMap()
                                        updated[life] = (current + 1).coerceAtMost(5)
                                        onUpdateConfig { it.copy(lifelineLimits = updated) }
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Increase ${life.title} limit")
                                }
                            }
                        }
                    }
                }
            }

            // Participants / Teams Roster (for Team, Multiplayer, Host modes)
            if (config.mode in listOf(QuizMode.TEAM_COMPETITION, QuizMode.MULTIPLAYER, QuizMode.HOST_MODE)) {
                item {
                    SectionCard("Registered Participants / Teams") {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = newParticipantText,
                                onValueChange = { newParticipantText = it },
                                label = { Text("Add Team / Competitor") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    val clean = newParticipantText.trim()
                                    if (clean.isNotEmpty() && config.participants.size < 20) {
                                        onUpdateConfig { it.copy(participants = it.participants + clean) }
                                        newParticipantText = ""
                                    }
                                },
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text("Add")
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            config.participants.forEachIndexed { idx, name ->
                                FilterChip(
                                    selected = true,
                                    onClick = {
                                        if (config.participants.size > 1) {
                                            onUpdateConfig {
                                                it.copy(participants = it.participants.filterIndexed { i, _ -> i != idx })
                                            }
                                        }
                                    },
                                    label = { Text(name) },
                                    trailingIcon = {
                                        if (config.participants.size > 1) {
                                            Icon(Icons.Default.Close, contentDescription = "Remove $name", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // AI Generation / Insufficient Offline Status Banner
            item {
                when (generationState) {
                    is GenerationState.Generating -> {
                        GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ArenaGoldPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "AI Engine Building Verified Set (${generationState.generatedSoFar}/${generationState.targetCount})",
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                LinearProgressIndicator(
                                    progress = { (generationState.generatedSoFar.toFloat() / generationState.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f) },
                                    color = ArenaGoldPrimary,
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(6.dp))
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(generationState.statusText, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = onCancelGeneration) { Text("Cancel") }
                            }
                        }
                    }
                    is GenerationState.InsufficientOffline -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            border = BorderStroke(1.dp, ArenaGoldPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = ArenaGoldPrimary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Insufficient Verified Questions", style = MaterialTheme.typography.titleSmall)
                                }
                                Text(generationState.reason, style = MaterialTheme.typography.bodySmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (generationState.availableCount > 0) {
                                        Button(
                                            onClick = { onLaunch(true) },
                                            colors = ButtonDefaults.buttonColors(containerColor = ArenaEmeraldCorrect, contentColor = ArenaNavyDeep)
                                        ) {
                                            Text("Play ${generationState.availableCount} Verified Qs")
                                        }
                                    }
                                    OutlinedButton(onClick = { onLaunch(false) }) {
                                        Text("Retry Online AI")
                                    }
                                }
                            }
                        }
                    }
                    is GenerationState.Error -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(generationState.message, color = MaterialTheme.colorScheme.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(onClick = { onLaunch(false) }) { Text("Retry") }
                            }
                        }
                    }
                    GenerationState.Idle -> Unit
                }
            }

            // Primary Launch CTA
            item {
                Button(
                    onClick = { onLaunch(false) },
                    enabled = generationState !is GenerationState.Generating && config.topic.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArenaGoldPrimary,
                        contentColor = ArenaNavyDeep
                    ),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("start_competition_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Validate & Launch ${config.questionCount}-Question Arena",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
