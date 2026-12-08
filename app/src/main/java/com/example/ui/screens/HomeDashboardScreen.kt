package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.LibraryBooks
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.DownloadedPackEntity
import com.example.data.local.SavedSessionEntity
import com.example.data.model.LocalizedUiCopy
import com.example.data.model.QuizMode
import com.example.data.model.TopicCatalog
import com.example.data.model.TopicItem
import com.example.data.model.UserProfileDoc
import com.example.ui.theme.ArenaCyanAccent
import com.example.ui.theme.ArenaEmeraldCorrect
import com.example.ui.theme.ArenaGoldBright
import com.example.ui.theme.ArenaGoldDark
import com.example.ui.theme.ArenaGoldPrimary
import com.example.ui.theme.ArenaNavyCard
import com.example.ui.theme.ArenaNavyDeep
import com.example.ui.theme.ArenaNavyElevated
import com.example.ui.theme.ArenaNavySurface
import com.example.ui.theme.ArenaPurpleGlow
import com.example.ui.theme.ArenaPurpleRoyal
import com.example.ui.theme.GyanSearchBorder
import com.example.ui.theme.GyanSearchSurface
import com.example.viewmodel.AppScreen
import java.text.NumberFormat
import java.util.Locale

private enum class GyanCategoryEmblem {
    INDIA_MAP,
    HISTORY_FLAG,
    TEMPLE_DOME,
    SCIENCE_SATURN,
    TECH_CHIP,
    DEFENCE_TANK,
    AUTOMOBILE_CAR,
    RIVERS_WAVE
}

private data class HeroCategoryTile(
    val title: String,
    val emblem: GyanCategoryEmblem,
    val defaultTopic: TopicItem,
    val testTag: String
)

@Composable
fun HomeDashboardScreen(
    uiCopy: LocalizedUiCopy,
    displayName: String,
    profile: UserProfileDoc?,
    localQuestionCount: Int,
    roomTopicCount: Int,
    downloadedPacks: List<DownloadedPackEntity>,
    savedSession: SavedSessionEntity?,
    onNavigate: (AppScreen) -> Unit,
    onQuickMode: (QuizMode) -> Unit,
    onResumeQuiz: () -> Unit,
    onDiscardSaved: () -> Unit,
    onSelectTopic: (TopicItem) -> Unit,
    onSelectCustomTopic: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val searchResults = remember(searchQuery) {
        if (searchQuery.isBlank()) emptyList() else TopicCatalog.search(searchQuery).take(8)
    }

    val heroCategories = remember {
        fun findTopic(name: String, fallbackCat: String): TopicItem =
            TopicCatalog.allTopics.firstOrNull { it.nameEn.equals(name, ignoreCase = true) }
                ?: TopicItem(
                    id = name.lowercase().replace(" ", "_"),
                    nameEn = name,
                    nameBn = name,
                    categoryId = fallbackCat,
                    categoryNameEn = fallbackCat
                )

        listOf(
            HeroCategoryTile(
                title = "Indian States &\nGeography",
                emblem = GyanCategoryEmblem.INDIA_MAP,
                defaultTopic = findTopic("All Indian States", "India, Geography & States"),
                testTag = "cat_card_india_geo"
            ),
            HeroCategoryTile(
                title = "History &\nIndependence",
                emblem = GyanCategoryEmblem.HISTORY_FLAG,
                defaultTopic = findTopic("Indian Independence", "History & Indian Independence"),
                testTag = "cat_card_history"
            ),
            HeroCategoryTile(
                title = "Temples &\nCulture",
                emblem = GyanCategoryEmblem.TEMPLE_DOME,
                defaultTopic = findTopic("Temple", "Art, Culture, Temples & Literature"),
                testTag = "cat_card_temples"
            ),
            HeroCategoryTile(
                title = "Science &\nSpace",
                emblem = GyanCategoryEmblem.SCIENCE_SATURN,
                defaultTopic = findTopic("Space and Astronomy", "Science, Space & Environment"),
                testTag = "cat_card_science"
            ),
            HeroCategoryTile(
                title = "Technology & AI",
                emblem = GyanCategoryEmblem.TECH_CHIP,
                defaultTopic = findTopic("Artificial Intelligence", "Technology, Computer & Mobile"),
                testTag = "cat_card_tech_ai"
            ),
            HeroCategoryTile(
                title = "Defence & BRO",
                emblem = GyanCategoryEmblem.DEFENCE_TANK,
                defaultTopic = findTopic("Defence and Armed Forces", "Defence, Polity & Govt. Bodies"),
                testTag = "cat_card_defence"
            ),
            HeroCategoryTile(
                title = "Automobiles",
                emblem = GyanCategoryEmblem.AUTOMOBILE_CAR,
                defaultTopic = findTopic("Automobile", "Engineering & Automobile"),
                testTag = "cat_card_automobiles"
            ),
            HeroCategoryTile(
                title = "Rivers & Seas",
                emblem = GyanCategoryEmblem.RIVERS_WAVE,
                defaultTopic = findTopic("River", "India, Geography & States"),
                testTag = "cat_card_rivers"
            )
        )
    }

    val remainingCategories = remember {
        TopicCatalog.categories.filter {
            it.id in setOf("gk_ca", "math_logic", "mythology", "business_lifestyle", "sports_hobbies")
        }
    }

    val livePoints = profile?.totalPoints ?: 0L
    val formattedPoints = remember(livePoints) {
        NumberFormat.getNumberInstance(Locale.US).format(livePoints)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_dashboard_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. GyanKosh Top Brand Header (Matches supplied UI layout)
        item {
            GyanKoshTopHeader(
                appTitle = uiCopy.appTitle,
                pointsLabel = formattedPoints,
                onAvatarClick = { onNavigate(AppScreen.PROFILE) },
                onHelpClick = { onNavigate(AppScreen.HOW_TO_USE) }
            )
        }

        // 2. Pill Search Bar ("Search 100+ Quiz Topics...")
        item {
            GyanKoshSearchBar(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                onOpenFullSearch = { onNavigate(AppScreen.TOPIC_SEARCH) }
            )
        }

        // Inline instant search suggestions when user types
        if (searchQuery.isNotBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ArenaNavySurface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, ArenaGoldPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Matching Topics (${searchResults.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = ArenaGoldBright
                            )
                            TextButton(onClick = { onSelectCustomTopic(searchQuery) }) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = ArenaGoldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Generate \"$searchQuery\"", color = ArenaGoldPrimary, maxLines = 1)
                            }
                        }
                        if (searchResults.isEmpty()) {
                            Text(
                                text = "No built-in topic matched. Tap Generate above to create 60+ verified MCQs on \"$searchQuery\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            searchResults.forEach { topic ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ArenaNavyCard,
                                    border = BorderStroke(1.dp, ArenaPurpleGlow.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectTopic(topic) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = topic.nameEn,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = Color.White,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = "${topic.nameBn} • ${topic.categoryNameEn}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = "Start topic",
                                            tint = ArenaGoldPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Auto-Saved / Interrupted Quiz Resume Banner
        if (savedSession != null) {
            item {
                ResumeQuizCard(
                    session = savedSession,
                    label = uiCopy.resumeQuiz,
                    onResume = onResumeQuiz,
                    onDiscard = onDiscardSaved
                )
            }
        }

        // 4. Categories Header + 2-Column Golden-Bordered Hero Grid (Matching supplied photo!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = uiCopy.categories,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                TextButton(
                    onClick = { onNavigate(AppScreen.CATEGORIES) },
                    modifier = Modifier.testTag("home_all_categories_button")
                ) {
                    Text(
                        text = "All 13 (${roomTopicCount.coerceAtLeast(TopicCatalog.allTopics.size)}+)",
                        style = MaterialTheme.typography.labelLarge,
                        color = ArenaGoldPrimary
                    )
                }
            }
        }

        items(heroCategories.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                pair.forEach { tile ->
                    GyanKoshCategoryCard(
                        tile = tile,
                        modifier = Modifier
                            .weight(1f)
                            .testTag(tile.testTag),
                        onClick = { onSelectTopic(tile.defaultTopic) }
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        // 5. More Knowledge Domains (Remaining 5 of 13 Categories)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "More Knowledge Domains",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(remainingCategories) { cat ->
                        val firstTopic = cat.topics.first()
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ArenaNavyCard,
                            border = BorderStroke(1.dp, ArenaGoldPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .clickable { onSelectTopic(firstTopic) }
                                .testTag("more_cat_${cat.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Text(
                                    text = cat.titleEn,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${cat.topics.size} topics • ${cat.titleBn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ArenaGoldBright.copy(alpha = 0.85f),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // 6. Competition & Arena Modes Strip (Dark Navy, Purple & Gold)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Competition Modes",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "$localQuestionCount Offline MCQs",
                        style = MaterialTheme.typography.labelMedium,
                        color = ArenaGoldPrimary
                    )
                }

                val modes = listOf(
                    Triple(QuizMode.KBC_CHALLENGE, Icons.Default.EmojiEvents, ArenaGoldPrimary),
                    Triple(QuizMode.RAPID_FIRE, Icons.Default.Bolt, Color(0xFFF97316)),
                    Triple(QuizMode.COMPETITION, Icons.Default.School, ArenaCyanAccent),
                    Triple(QuizMode.TEAM_COMPETITION, Icons.Default.Groups, ArenaEmeraldCorrect),
                    Triple(QuizMode.HOST_MODE, Icons.Default.Mic, ArenaPurpleGlow),
                    Triple(QuizMode.PRACTICE, Icons.Default.PlayArrow, Color(0xFF38BDF8)),
                    Triple(QuizMode.MULTIPLAYER, Icons.Default.Groups, Color(0xFFEC4899)),
                    Triple(QuizMode.CUSTOM_QUIZ, Icons.Default.Tune, ArenaGoldBright)
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(modes) { (mode, icon, accent) ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = ArenaNavyCard,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .width(156.dp)
                                .clickable { onQuickMode(mode) }
                                .testTag("quick_mode_${mode.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                ArenaPurpleRoyal.copy(alpha = 0.35f),
                                                ArenaNavyCard
                                            )
                                        )
                                    )
                                    .padding(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(accent.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = mode.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.72f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7. Quizmaster & Question Bank Quick Studio
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Organizer & Study Studio",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StudioQuickTile(
                        title = "Quizmaster",
                        subtitle = "Host & Rounds",
                        icon = Icons.Default.Mic,
                        accent = ArenaGoldPrimary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_quizmaster"),
                        onClick = { onNavigate(AppScreen.QUIZMASTER) }
                    )
                    StudioQuickTile(
                        title = "Question Bank",
                        subtitle = "CSV / Excel / JSON",
                        icon = Icons.AutoMirrored.Filled.LibraryBooks,
                        accent = ArenaEmeraldCorrect,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_question_bank"),
                        onClick = { onNavigate(AppScreen.QUESTION_BANK) }
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StudioQuickTile(
                        title = "Live Scoreboard",
                        subtitle = "Teams & Tie-Breaker",
                        icon = Icons.Default.Scoreboard,
                        accent = ArenaCyanAccent,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_scoreboard"),
                        onClick = { onNavigate(AppScreen.LIVE_SCOREBOARD) }
                    )
                    StudioQuickTile(
                        title = "History",
                        subtitle = "${downloadedPacks.size} Offline Packs",
                        icon = Icons.Default.History,
                        accent = ArenaPurpleGlow,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hub_history"),
                        onClick = { onNavigate(AppScreen.HISTORY) }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun GyanKoshTopHeader(
    appTitle: String,
    pointsLabel: String,
    onAvatarClick: () -> Unit,
    onHelpClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Glossy GyanKosh App Emblem (Matches supplied screenshot)
        Surface(
            shape = RoundedCornerShape(13.dp),
            border = BorderStroke(1.2.dp, ArenaGoldPrimary.copy(alpha = 0.7f)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .size(48.dp)
                .testTag("gyankosh_header_icon")
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_gyankosh_icon),
                contentDescription = "GyanKosh icon",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Center: Metallic Gold Serif "GyanKosh" Title
        Text(
            text = appTitle,
            style = MaterialTheme.typography.headlineLarge.merge(
                TextStyle(
                    fontWeight = FontWeight.Bold,
                    brush = Brush.verticalGradient(
                        listOf(ArenaGoldBright, ArenaGoldPrimary, ArenaGoldDark)
                    )
                )
            ),
            maxLines = 1,
            modifier = Modifier.testTag("gyankosh_header_title")
        )

        // Right: Profile Avatar + Gold Coin Pill + Quick Help "?"
        Box(
            contentAlignment = Alignment.TopEnd,
            modifier = Modifier
                .clickable(onClick = onAvatarClick)
                .testTag("home_profile_badge")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ArenaNavyElevated)
                        .padding(2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = "Open Profile",
                        tint = ArenaGoldBright.copy(alpha = 0.9f),
                        modifier = Modifier.size(26.dp)
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF172747),
                    border = BorderStroke(1.dp, ArenaGoldPrimary.copy(alpha = 0.75f)),
                    modifier = Modifier.offset(y = (-6).dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(ArenaGoldPrimary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "₹",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ArenaNavyDeep
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = pointsLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ArenaGoldBright,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            // Small golden '?' pill on upper-right edge matching the supplied mockup
            Surface(
                shape = CircleShape,
                color = ArenaGoldPrimary,
                modifier = Modifier
                    .size(18.dp)
                    .offset(x = 4.dp, y = 24.dp)
                    .clickable(onClick = onHelpClick)
                    .testTag("home_help_quick_dot")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "?",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = ArenaNavyDeep
                    )
                }
            }
        }
    }
}

@Composable
private fun GyanKoshSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onOpenFullSearch: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = GyanSearchSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.2.dp, GyanSearchBorder),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("home_search_bar")
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 20.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        text = "Search 100+ Quiz Topics...",
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFF94A8CE)
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = Color.White),
                    cursorBrush = SolidColor(ArenaGoldPrimary),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear search",
                        tint = ArenaGoldPrimary
                    )
                }
            } else {
                IconButton(
                    onClick = onOpenFullSearch,
                    modifier = Modifier.testTag("home_open_full_search")
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Open full topic search",
                        tint = Color(0xFFB4C5E4),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GyanKoshCategoryCard(
    tile: HeroCategoryTile,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val goldBorderBrush = Brush.linearGradient(
        colors = listOf(
            ArenaGoldBright,
            ArenaGoldPrimary,
            ArenaGoldDark,
            ArenaGoldPrimary,
            ArenaGoldBright
        )
    )
    val cardFillBrush = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF0E2147),
            Color(0xFF141B44),
            Color(0xFF0A1736)
        )
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.6.dp, goldBorderBrush),
        modifier = modifier
            .height(144.dp)
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(20.dp),
                ambientColor = ArenaGoldPrimary.copy(alpha = 0.35f),
                spotColor = ArenaPurpleGlow.copy(alpha = 0.45f)
            )
            .clip(RoundedCornerShape(20.dp))
            .background(cardFillBrush)
            .clickable(onClick = onClick)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle purple-gold inner ambient glow at top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                ArenaPurpleGlow.copy(alpha = 0.24f),
                                Color.Transparent
                            ),
                            radius = 220f
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                GyanCategoryGoldenEmblem(
                    emblem = tile.emblem,
                    modifier = Modifier.size(54.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = tile.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Custom golden metallic Canvas emblems matching the 8 signature category illustrations
 * in the supplied GyanKosh UI design.
 */
@Composable
private fun GyanCategoryGoldenEmblem(
    emblem: GyanCategoryEmblem,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val goldFill = Brush.linearGradient(
            colors = listOf(ArenaGoldBright, ArenaGoldPrimary, ArenaGoldDark),
            start = Offset(0f, 0f),
            end = Offset(w, h)
        )
        val strokeThin = Stroke(width = w * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round)

        when (emblem) {
            GyanCategoryEmblem.INDIA_MAP -> {
                val p = Path().apply {
                    moveTo(w * 0.44f, h * 0.08f)
                    lineTo(w * 0.56f, h * 0.14f)
                    lineTo(w * 0.54f, h * 0.26f)
                    lineTo(w * 0.68f, h * 0.34f)
                    lineTo(w * 0.84f, h * 0.30f)
                    lineTo(w * 0.90f, h * 0.40f)
                    lineTo(w * 0.74f, h * 0.48f)
                    lineTo(w * 0.64f, h * 0.54f)
                    lineTo(w * 0.58f, h * 0.70f)
                    lineTo(w * 0.46f, h * 0.92f)
                    lineTo(w * 0.38f, h * 0.74f)
                    lineTo(w * 0.30f, h * 0.56f)
                    lineTo(w * 0.16f, h * 0.50f)
                    lineTo(w * 0.20f, h * 0.38f)
                    lineTo(w * 0.34f, h * 0.32f)
                    lineTo(w * 0.36f, h * 0.18f)
                    close()
                }
                drawPath(p, brush = goldFill)
                drawPath(p, color = ArenaGoldBright.copy(alpha = 0.8f), style = Stroke(width = w * 0.025f))
            }

            GyanCategoryEmblem.HISTORY_FLAG -> {
                // Flagpole
                drawLine(
                    brush = goldFill,
                    start = Offset(w * 0.28f, h * 0.14f),
                    end = Offset(w * 0.38f, h * 0.90f),
                    strokeWidth = w * 0.075f,
                    cap = StrokeCap.Round
                )
                drawCircle(brush = goldFill, radius = w * 0.06f, center = Offset(w * 0.27f, h * 0.13f))
                // Waving banner
                val flag = Path().apply {
                    moveTo(w * 0.31f, h * 0.20f)
                    cubicTo(w * 0.50f, h * 0.12f, w * 0.64f, h * 0.28f, w * 0.84f, h * 0.18f)
                    lineTo(w * 0.88f, h * 0.54f)
                    cubicTo(w * 0.68f, h * 0.64f, w * 0.54f, h * 0.48f, w * 0.36f, h * 0.56f)
                    close()
                }
                drawPath(flag, brush = goldFill)
            }

            GyanCategoryEmblem.TEMPLE_DOME -> {
                // Finial & Dome
                drawCircle(brush = goldFill, radius = w * 0.055f, center = Offset(w * 0.50f, h * 0.13f))
                val dome = Path().apply {
                    moveTo(w * 0.24f, h * 0.44f)
                    cubicTo(w * 0.24f, h * 0.20f, w * 0.76f, h * 0.20f, w * 0.76f, h * 0.44f)
                    close()
                }
                drawPath(dome, brush = goldFill)
                // Roof beam
                drawRoundRect(
                    brush = goldFill,
                    topLeft = Offset(w * 0.18f, h * 0.44f),
                    size = Size(w * 0.64f, h * 0.09f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                // 3 Pillars
                val pillarXs = listOf(0.25f, 0.46f, 0.67f)
                pillarXs.forEach { px ->
                    drawRoundRect(
                        brush = goldFill,
                        topLeft = Offset(w * px, h * 0.55f),
                        size = Size(w * 0.09f, h * 0.25f),
                        cornerRadius = CornerRadius(3f, 3f)
                    )
                }
                // Stepped Plinth
                drawRoundRect(
                    brush = goldFill,
                    topLeft = Offset(w * 0.14f, h * 0.80f),
                    size = Size(w * 0.72f, h * 0.10f),
                    cornerRadius = CornerRadius(5f, 5f)
                )
            }

            GyanCategoryEmblem.SCIENCE_SATURN -> {
                // Planet sphere
                drawCircle(
                    brush = goldFill,
                    radius = w * 0.27f,
                    center = Offset(w * 0.50f, h * 0.50f)
                )
                // Tilted Saturn Ring
                rotate(degrees = -26f, pivot = Offset(w * 0.50f, h * 0.50f)) {
                    drawOval(
                        brush = goldFill,
                        topLeft = Offset(w * 0.06f, h * 0.36f),
                        size = Size(w * 0.88f, h * 0.28f),
                        style = Stroke(width = w * 0.07f)
                    )
                }
            }

            GyanCategoryEmblem.TECH_CHIP -> {
                // Outer pins (top, bottom, left, right)
                val pinOffsets = listOf(0.32f, 0.44f, 0.56f, 0.68f)
                pinOffsets.forEach { pos ->
                    drawLine(goldFill, Offset(w * pos, h * 0.10f), Offset(w * pos, h * 0.24f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                    drawLine(goldFill, Offset(w * pos, h * 0.76f), Offset(w * pos, h * 0.90f), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                    drawLine(goldFill, Offset(w * 0.10f, h * pos), Offset(w * 0.24f, h * pos), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                    drawLine(goldFill, Offset(w * 0.76f, h * pos), Offset(w * 0.90f, h * pos), strokeWidth = w * 0.055f, cap = StrokeCap.Round)
                }
                // Chip frame
                drawRoundRect(
                    brush = goldFill,
                    topLeft = Offset(w * 0.24f, h * 0.24f),
                    size = Size(w * 0.52f, h * 0.52f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = Stroke(width = w * 0.065f)
                )
                // Inner silicon die
                drawRoundRect(
                    brush = goldFill,
                    topLeft = Offset(w * 0.37f, h * 0.37f),
                    size = Size(w * 0.26f, h * 0.26f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
            }

            GyanCategoryEmblem.DEFENCE_TANK -> {
                // Cannon barrel
                drawLine(
                    brush = goldFill,
                    start = Offset(w * 0.54f, h * 0.36f),
                    end = Offset(w * 0.88f, h * 0.31f),
                    strokeWidth = w * 0.075f,
                    cap = StrokeCap.Round
                )
                // Turret dome
                drawRoundRect(
                    brush = goldFill,
                    topLeft = Offset(w * 0.30f, h * 0.26f),
                    size = Size(w * 0.32f, h * 0.20f),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
                )
                // Tank hull
                drawRoundRect(
                    brush = goldFill,
                    topLeft = Offset(w * 0.16f, h * 0.45f),
                    size = Size(w * 0.64f, h * 0.17f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )
                // Armored track & road wheels
                drawRoundRect(
                    brush = goldFill,
                    topLeft = Offset(w * 0.12f, h * 0.62f),
                    size = Size(w * 0.72f, h * 0.20f),
                    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
                    style = Stroke(width = w * 0.06f)
                )
                listOf(0.24f, 0.39f, 0.54f, 0.69f).forEach { wx ->
                    drawCircle(brush = goldFill, radius = w * 0.055f, center = Offset(w * wx, h * 0.72f))
                }
            }

            GyanCategoryEmblem.AUTOMOBILE_CAR -> {
                val body = Path().apply {
                    moveTo(w * 0.10f, h * 0.64f)
                    lineTo(w * 0.14f, h * 0.46f)
                    lineTo(w * 0.28f, h * 0.32f)
                    lineTo(w * 0.66f, h * 0.32f)
                    lineTo(w * 0.82f, h * 0.48f)
                    lineTo(w * 0.90f, h * 0.56f)
                    lineTo(w * 0.90f, h * 0.68f)
                    lineTo(w * 0.10f, h * 0.68f)
                    close()
                }
                drawPath(body, brush = goldFill)
                // Windshield cutout
                val window = Path().apply {
                    moveTo(w * 0.32f, h * 0.37f)
                    lineTo(w * 0.62f, h * 0.37f)
                    lineTo(w * 0.72f, h * 0.48f)
                    lineTo(w * 0.24f, h * 0.48f)
                    close()
                }
                drawPath(window, color = ArenaNavyCard)
                // Wheels
                drawCircle(color = ArenaNavyCard, radius = w * 0.11f, center = Offset(w * 0.27f, h * 0.68f))
                drawCircle(brush = goldFill, radius = w * 0.095f, center = Offset(w * 0.27f, h * 0.68f), style = Stroke(width = w * 0.045f))
                drawCircle(color = ArenaNavyCard, radius = w * 0.11f, center = Offset(w * 0.73f, h * 0.68f))
                drawCircle(brush = goldFill, radius = w * 0.095f, center = Offset(w * 0.73f, h * 0.68f), style = Stroke(width = w * 0.045f))
            }

            GyanCategoryEmblem.RIVERS_WAVE -> {
                val wave = Path().apply {
                    moveTo(w * 0.10f, h * 0.74f)
                    cubicTo(w * 0.26f, h * 0.40f, w * 0.56f, h * 0.14f, w * 0.74f, h * 0.28f)
                    cubicTo(w * 0.84f, h * 0.36f, w * 0.72f, h * 0.50f, w * 0.62f, h * 0.42f)
                    cubicTo(w * 0.66f, h * 0.56f, w * 0.86f, h * 0.62f, w * 0.90f, h * 0.74f)
                    cubicTo(w * 0.62f, h * 0.84f, w * 0.34f, h * 0.82f, w * 0.10f, h * 0.74f)
                    close()
                }
                drawPath(wave, brush = goldFill)
                // Flowing crest line
                val crest = Path().apply {
                    moveTo(w * 0.16f, h * 0.82f)
                    cubicTo(w * 0.38f, h * 0.90f, w * 0.66f, h * 0.88f, w * 0.86f, h * 0.80f)
                }
                drawPath(crest, brush = goldFill, style = strokeThin)
            }
        }
    }
}

@Composable
private fun ResumeQuizCard(
    session: SavedSessionEntity,
    label: String,
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArenaPurpleRoyal.copy(alpha = 0.72f),
        border = BorderStroke(1.2.dp, ArenaGoldPrimary),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("resume_quiz_card")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = ArenaGoldBright,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${session.topic} • Q${session.currentIndex + 1}/${session.totalQuestions} • Score ${session.score}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onDiscard) {
                Icon(
                    Icons.Default.DeleteOutline,
                    contentDescription = "Discard saved quiz",
                    tint = Color.White.copy(alpha = 0.75f)
                )
            }
            Button(
                onClick = onResume,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArenaGoldPrimary,
                    contentColor = ArenaNavyDeep
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.testTag("resume_quiz_button")
            ) {
                Text("Resume", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StudioQuickTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ArenaNavyCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
