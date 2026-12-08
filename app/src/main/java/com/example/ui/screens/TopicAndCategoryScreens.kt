package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.LocalizedUiCopy
import com.example.data.model.QuestionItem
import com.example.data.model.TopicCatalog
import com.example.data.model.TopicItem
import com.example.ui.components.ArenaTopBar
import com.example.ui.components.GoldAccentCard
import com.example.ui.theme.ArenaEmeraldCorrect
import com.example.ui.theme.ArenaGoldPrimary
import com.example.ui.theme.ArenaNavyDeep
import com.example.viewmodel.GenerationState

@Composable
fun TopicSearchScreen(
    uiCopy: LocalizedUiCopy,
    localQuestions: List<QuestionItem>,
    generationState: GenerationState,
    onBack: () -> Unit,
    onSelectTopic: (TopicItem) -> Unit,
    onSelectCustomTopic: (String) -> Unit,
    onDownloadPack: (topic: String, category: String) -> Unit,
    onDismissGeneration: () -> Unit
) {
    BackHandler { onBack() }

    var query by remember { mutableStateOf("") }
    val filteredTopics = remember(query) { TopicCatalog.search(query) }
    val countsByTopic = remember(localQuestions) {
        localQuestions.groupingBy { it.topic.lowercase() }.eachCount()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ArenaTopBar(
            title = "Intelligent Topic Search",
            subtitle = "120+ Bilingual Topics • Custom AI 60+ MCQ Engine",
            onBack = onBack
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(uiCopy.searchTopicsHint) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search")
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("topic_search_input")
        )

        if (generationState is GenerationState.Generating) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, ArenaGoldPrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = ArenaGoldPrimary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Downloading 60+ Pack: ${generationState.topic}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "${generationState.generatedSoFar}/${generationState.targetCount}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ArenaGoldPrimary
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (generationState.generatedSoFar.toFloat() / generationState.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f) },
                        color = ArenaGoldPrimary,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = generationState.statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        } else if (generationState is GenerationState.Error) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = generationState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismissGeneration) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss error")
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Custom Topic Action whenever user types any text
            if (query.trim().length >= 2) {
                item {
                    GoldAccentCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSelectCustomTopic(query.trim()) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AddCircle, contentDescription = null, tint = ArenaGoldPrimary, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Custom Topic: \"${query.trim()}\"",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Auto-generate 60+ verified unique MCQs via QuizArena AI Engine",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = { onSelectCustomTopic(query.trim()) },
                                colors = ButtonDefaults.buttonColors(containerColor = ArenaGoldPrimary, contentColor = ArenaNavyDeep),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("launch_custom_topic_button")
                            ) {
                                Text("Configure", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            items(filteredTopics, key = { it.id }) { topic ->
                val localCount = countsByTopic[topic.nameEn.lowercase()] ?: 0
                TopicRowCard(
                    topic = topic,
                    localCount = localCount,
                    onConfigure = {
                        if (topic.nameEn == "Custom Topics") {
                            onSelectCustomTopic(query.trim().ifBlank { "World Wonders & Discoveries" })
                        } else {
                            onSelectTopic(topic)
                        }
                    },
                    onDownloadPack = { onDownloadPack(topic.nameEn, topic.categoryNameEn) }
                )
            }
        }
    }
}

@Composable
fun CategorySelectionScreen(
    localQuestions: List<QuestionItem>,
    onBack: () -> Unit,
    onSelectTopic: (TopicItem) -> Unit,
    onDownloadPack: (topic: String, category: String) -> Unit
) {
    BackHandler { onBack() }

    var expandedCategoryId by remember { mutableStateOf<String?>(TopicCatalog.categories.first().id) }
    val countsByTopic = remember(localQuestions) {
        localQuestions.groupingBy { it.topic.lowercase() }.eachCount()
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ArenaTopBar(
            title = "13 Competition Categories",
            subtitle = "English & Bengali Curriculum • Tap any category to explore",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(TopicCatalog.categories, key = { it.id }) { cat ->
                val isExpanded = expandedCategoryId == cat.id
                val accent = Color(cat.accentHex)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.2.dp, accent.copy(alpha = if (isExpanded) 0.85f else 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { expandedCategoryId = if (isExpanded) null else cat.id }
                                .padding(16.dp)
                                .testTag("category_card_${cat.id}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(accent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = cat.numberLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cat.titleEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = cat.titleBn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${cat.topics.size} subtopics",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                            Icon(
                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (isExpanded) "Collapse" else "Expand",
                                tint = accent
                            )
                        }

                        if (isExpanded) {
                            Column(
                                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                cat.topics.forEach { topic ->
                                    val localCount = countsByTopic[topic.nameEn.lowercase()] ?: 0
                                    TopicRowCard(
                                        topic = topic,
                                        localCount = localCount,
                                        onConfigure = { onSelectTopic(topic) },
                                        onDownloadPack = { onDownloadPack(topic.nameEn, topic.categoryNameEn) }
                                    )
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
private fun TopicRowCard(
    topic: TopicItem,
    localCount: Int,
    onConfigure: () -> Unit,
    onDownloadPack: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onConfigure)
            .testTag("topic_item_${topic.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = topic.nameEn,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = topic.nameBn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (localCount > 0) "$localCount offline verified • AI 60+ ready" else "AI 60+ MCQ Pack available",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (localCount >= 60) ArenaEmeraldCorrect else MaterialTheme.colorScheme.primary
                )
            }
            IconButton(
                onClick = onDownloadPack,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = "Download 60-question offline pack for ${topic.nameEn}",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
            IconButton(
                onClick = onConfigure,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Configure quiz on ${topic.nameEn}",
                    tint = ArenaGoldPrimary
                )
            }
        }
    }
}
