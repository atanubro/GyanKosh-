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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppSettings
import com.example.data.local.DownloadedPackEntity
import com.example.data.model.LanguageCatalog
import com.example.data.model.UserRole
import com.example.ui.components.ArenaTopBar
import com.example.ui.components.GoldAccentCard
import com.example.ui.theme.ArenaCrimsonWrong
import com.example.ui.theme.ArenaCyanAccent
import com.example.ui.theme.ArenaEmeraldCorrect
import com.example.ui.theme.ArenaGoldPrimary
import com.example.ui.theme.ArenaNavyDeep

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    userEmail: String?,
    displayName: String,
    downloadedPacks: List<DownloadedPackEntity>,
    onBack: () -> Unit,
    onSetDarkTheme: (Boolean) -> Unit,
    onSetUiLanguage: (String) -> Unit,
    onSetQuestionLanguage: (String) -> Unit,
    onSetSfx: (Boolean) -> Unit,
    onSetMusic: (Boolean) -> Unit,
    onSetRole: (UserRole) -> Unit,
    onSetAutoSync: (Boolean) -> Unit,
    onBackupCloud: () -> Unit,
    onRestoreCloud: () -> Unit,
    onOpenHowToUse: () -> Unit,
    onOpenAbout: () -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler { onBack() }

    Column(modifier = Modifier.fillMaxSize()) {
        ArenaTopBar(
            title = "Settings",
            subtitle = "Languages, Audio, Role, Backup & Account",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Account & Role
            item {
                GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Account & Active Role", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text(displayName, style = MaterialTheme.typography.titleSmall)
                        if (!userEmail.isNullOrBlank()) {
                            Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            UserRole.entries.forEach { role ->
                                FilterChip(
                                    selected = settings.role == role,
                                    onClick = { onSetRole(role) },
                                    label = { Text(role.label) }
                                )
                            }
                        }
                    }
                }
            }

            // Independent App UI Language
            item {
                SettingsGroupCard("Application Interface Language (Independent)") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LanguageCatalog.allLanguages.forEach { lang ->
                            FilterChip(
                                selected = settings.uiLanguage.equals(lang.code, ignoreCase = true),
                                onClick = { onSetUiLanguage(lang.code) },
                                label = { Text("${lang.englishName} (${lang.nativeName})") },
                                modifier = Modifier.testTag("ui_lang_${lang.code}")
                            )
                        }
                    }
                }
            }

            // Independent Question Language
            item {
                SettingsGroupCard("Quiz Question Language (13 Indian Languages + English)") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        LanguageCatalog.allLanguages.forEach { lang ->
                            FilterChip(
                                selected = settings.questionLanguage.equals(lang.code, ignoreCase = true),
                                onClick = { onSetQuestionLanguage(lang.code) },
                                label = { Text("${lang.englishName} (${lang.nativeName})") },
                                modifier = Modifier.testTag("q_lang_${lang.code}")
                            )
                        }
                    }
                }
            }

            // Appearance & Broadcast Audio
            item {
                SettingsGroupCard("Theme & Broadcast Audio") {
                    SettingSwitchRow("Luxury Dark Arena Theme", settings.darkTheme, onSetDarkTheme)
                    SettingSwitchRow("Suspense & Verification Sound Effects", settings.sfxEnabled, onSetSfx)
                    SettingSwitchRow("Ambient Studio Background Music", settings.bgMusicEnabled, onSetMusic)
                    SettingSwitchRow("Automatic Cloud Synchronization", settings.autoCloudSync, onSetAutoSync)
                }
            }

            // Cloud Backup & Restore + Offline Packs
            item {
                SettingsGroupCard("Backup, Restore & Offline Packs (${downloadedPacks.size})") {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = onBackupCloud,
                            colors = ButtonDefaults.buttonColors(containerColor = ArenaGoldPrimary, contentColor = ArenaNavyDeep),
                            modifier = Modifier.weight(1f).testTag("backup_cloud_button")
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Backup", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = onRestoreCloud,
                            modifier = Modifier.weight(1f).testTag("restore_cloud_button")
                        ) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Restore")
                        }
                    }
                    if (downloadedPacks.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        downloadedPacks.forEach { pack ->
                            Text(
                                "• ${pack.topic} (${pack.language.uppercase()}) — ${pack.questionCount} verified offline Qs",
                                style = MaterialTheme.typography.bodySmall,
                                color = ArenaEmeraldCorrect
                            )
                        }
                    }
                }
            }

            // Guide, About & Sign Out
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onOpenHowToUse, modifier = Modifier.weight(1f)) {
                        Text("How to Use")
                    }
                    OutlinedButton(onClick = onOpenAbout, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Info, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("About App")
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onSignOut,
                    border = BorderStroke(1.dp, ArenaCrimsonWrong),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaCrimsonWrong),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun HowToUseScreen(onBack: () -> Unit) {
    BackHandler { onBack() }

    val steps = listOf(
        "1. Search or Enter Any Topic" to "Browse all 13 bilingual categories (120+ topics) or type any custom subject. QuizArena Pro retrieves verified offline questions or generates 60–200 unique MCQs automatically via Firebase AI Logic.",
        "2. Configure Rules & Lifelines" to "Choose from 8 modes (Practice, Competition, KBC Challenge, Rapid Fire, Team, Multiplayer, Host Mode, Custom Quiz), 6 difficulty levels, positive/negative marking, timer, and individual usage limits for all 7 lifelines.",
        "3. KBC-Style Answer Locking" to "Select an option to highlight it in gold, then tap Lock Answer. Once locked, answers cannot be changed. Correct choices light up green with explanations and authoritative references.",
        "4. Authentic Lifelines" to "Use 50:50, Skip, Replace Question, Extra Time (+30s), and Double Chance directly. Audience Poll and Ask an Expert open live tally/input sheets for genuine participant or expert input.",
        "5. Quizmaster & Live Scoreboard" to "Switch to Host Mode to control timers, trigger Buzzer & Tie-Breaker rounds, keep correct answers hidden until manual reveal, and project the Live Scoreboard.",
        "6. Offline Bank, Exports & Certificates" to "Download 60+ topic packs for offline play, import/export CSV, Excel & JSON question banks, and share PDF Result Reports and printable Achievement Certificates."
    )

    Column(modifier = Modifier.fillMaxSize()) {
        ArenaTopBar(title = "How to Use QuizArena Pro", subtitle = "Complete Competition Guide", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(steps.size) { i ->
                val (head, body) = steps[i]
                GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(head, style = MaterialTheme.typography.titleMedium, color = ArenaGoldPrimary)
                        Text(body, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun AboutAppScreen(onBack: () -> Unit) {
    BackHandler { onBack() }

    Column(modifier = Modifier.fillMaxSize()) {
        ArenaTopBar(title = "About QuizArena Pro", subtitle = "Version 1.0 • Native Android Edition", onBack = onBack)
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                GoldAccentCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("QUIZARENA PRO", style = MaterialTheme.typography.headlineMedium, color = ArenaGoldPrimary)
                        Text(
                            "A professional quiz competition suite built for educational institutions, competitive exam preparation, stage quizzes, and general knowledge arenas.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Key Capabilities", style = MaterialTheme.typography.titleSmall, color = ArenaCyanAccent)
                        Text("• 13 Categories & 120+ Bilingual English/Bengali Topics + Unlimited Custom Topics", style = MaterialTheme.typography.bodySmall)
                        Text("• AI-Powered 60–200 Unique MCQ Engine with Semantic Deduplication & Option Randomization", style = MaterialTheme.typography.bodySmall)
                        Text("• 13 Major Indian Languages + English (Independent UI & Question Languages)", style = MaterialTheme.typography.bodySmall)
                        Text("• Local Room SQLite Offline Bank + Auto-Save Resume + Cloud Firestore Synchronization", style = MaterialTheme.typography.bodySmall)
                        Text("• Official PDF Result Reports, Printable Certificates, Excel (.xls), CSV & JSON Support", style = MaterialTheme.typography.bodySmall)
                        Text("• Zero Advertisements During Active Competitions • Original Broadcast Graphics & Audio", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroupCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
