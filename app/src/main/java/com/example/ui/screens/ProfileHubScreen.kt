package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.AppSettings
import com.example.data.model.LanguageCatalog
import com.example.data.model.UserProfileDoc
import com.example.ui.theme.ArenaCyanAccent
import com.example.ui.theme.ArenaEmeraldCorrect
import com.example.ui.theme.ArenaGoldBright
import com.example.ui.theme.ArenaGoldDark
import com.example.ui.theme.ArenaGoldPrimary
import com.example.ui.theme.ArenaNavyCard
import com.example.ui.theme.ArenaNavyElevated
import com.example.ui.theme.ArenaPurpleGlow
import com.example.ui.theme.ArenaPurpleRoyal
import com.example.viewmodel.AppScreen

@Composable
fun ProfileHubScreen(
    displayName: String,
    userEmail: String,
    profile: UserProfileDoc?,
    settings: AppSettings,
    localQuestionCount: Int,
    roomTopicCount: Int,
    downloadedPacksCount: Int,
    onBack: () -> Unit,
    onNavigate: (AppScreen) -> Unit
) {
    BackHandler(onBack = onBack)

    val uiLang = LanguageCatalog.byCode(settings.uiLanguage)
    val qLang = LanguageCatalog.byCode(settings.questionLanguage)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_hub_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = ArenaNavyCard,
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(listOf(ArenaGoldBright, ArenaGoldPrimary, ArenaGoldDark))
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(ArenaPurpleRoyal.copy(alpha = 0.65f), ArenaNavyCard)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(ArenaNavyElevated),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "User avatar",
                                tint = ArenaGoldPrimary,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = displayName.ifBlank { "GyanKosh Competitor" },
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            if (userEmail.isNotBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ArenaGoldPrimary.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, ArenaGoldPrimary.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = settings.role.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ArenaGoldBright,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ArenaPurpleGlow.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = "${uiLang.nativeName} / ${qLang.nativeName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Image(
                            painter = painterResource(id = R.drawable.ic_gyankosh_icon),
                            contentDescription = "GyanKosh badge",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    Spacer(Modifier.height(18.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProfileStatTile("Points", "${profile?.totalPoints ?: 0}", Modifier.weight(1f))
                        ProfileStatTile("Best", "${profile?.bestScore ?: 0}", Modifier.weight(1f))
                        ProfileStatTile("Quizzes", "${profile?.totalQuizzes ?: 0}", Modifier.weight(1f))
                        ProfileStatTile("MCQs", "$localQuestionCount", Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            Text(
                text = "Quiz Arena & Organizer Tools",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ProfileMenuRow(
                    icon = Icons.Default.Mic,
                    accent = ArenaGoldPrimary,
                    title = "Quizmaster Host Dashboard",
                    subtitle = "Create competitions, manage rounds, buzzer & reveal controls",
                    testTag = "profile_menu_quizmaster",
                    onClick = { onNavigate(AppScreen.QUIZMASTER) }
                )
                ProfileMenuRow(
                    icon = Icons.AutoMirrored.Filled.LibraryBooks,
                    accent = ArenaEmeraldCorrect,
                    title = "Question Bank ($localQuestionCount MCQs)",
                    subtitle = "Add, edit, verify, deduplicate, import & export CSV/Excel/JSON",
                    testTag = "profile_menu_bank",
                    onClick = { onNavigate(AppScreen.QUESTION_BANK) }
                )
                ProfileMenuRow(
                    icon = Icons.Default.Category,
                    accent = ArenaCyanAccent,
                    title = "All 13 Categories ($roomTopicCount+ Topics)",
                    subtitle = "Browse bilingual English & Bengali topics + offline packs ($downloadedPacksCount)",
                    testTag = "profile_menu_categories",
                    onClick = { onNavigate(AppScreen.CATEGORIES) }
                )
                ProfileMenuRow(
                    icon = Icons.Default.Scoreboard,
                    accent = ArenaGoldBright,
                    title = "Live Scoreboard",
                    subtitle = "Track multi-team rankings & tie-breaker rounds",
                    testTag = "profile_menu_scoreboard",
                    onClick = { onNavigate(AppScreen.LIVE_SCOREBOARD) }
                )
                ProfileMenuRow(
                    icon = Icons.Default.History,
                    accent = ArenaPurpleGlow,
                    title = "Competition History",
                    subtitle = "Review past attempts, accuracy, and cloud-synced results",
                    testTag = "profile_menu_history",
                    onClick = { onNavigate(AppScreen.HISTORY) }
                )
                ProfileMenuRow(
                    icon = Icons.Default.Settings,
                    accent = ArenaGoldPrimary,
                    title = "Settings & 14 Languages",
                    subtitle = "Dark/Light mode, App & Question languages, Audio & Cloud Backup",
                    testTag = "profile_menu_settings",
                    onClick = { onNavigate(AppScreen.SETTINGS) }
                )
                ProfileMenuRow(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    accent = ArenaCyanAccent,
                    title = "How to Use GyanKosh",
                    subtitle = "Guide for modes, lifelines, Quizmaster host controls & exports",
                    testTag = "profile_menu_help",
                    onClick = { onNavigate(AppScreen.HOW_TO_USE) }
                )
                ProfileMenuRow(
                    icon = Icons.Default.Info,
                    accent = ArenaEmeraldCorrect,
                    title = "About GyanKosh",
                    subtitle = "Ultimate Quiz & Knowledge Hub architecture & verification policy",
                    testTag = "profile_menu_about",
                    onClick = { onNavigate(AppScreen.ABOUT) }
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun ProfileStatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Black.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, ArenaGoldPrimary.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = ArenaGoldBright
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArenaNavyCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = ArenaGoldPrimary
            )
        }
    }
}
