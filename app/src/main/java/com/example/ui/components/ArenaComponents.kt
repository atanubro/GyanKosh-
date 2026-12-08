package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArenaAmberSelected
import com.example.ui.theme.ArenaCrimsonContainer
import com.example.ui.theme.ArenaCrimsonWrong
import com.example.ui.theme.ArenaEmeraldContainer
import com.example.ui.theme.ArenaEmeraldCorrect
import com.example.ui.theme.ArenaGoldBright
import com.example.ui.theme.ArenaGoldDark
import com.example.ui.theme.ArenaGoldPrimary
import com.example.ui.theme.ArenaNavyCard
import com.example.ui.theme.ArenaNavyDeep
import com.example.ui.theme.ArenaPurpleRoyal

/**
 * Signature KBC-inspired hexagonal beveled plate shape for questions and answer options.
 */
val HexPlateShape = GenericShape { size, _ ->
    val cut = (size.height * 0.28f).coerceAtMost(24f)
    moveTo(cut, 0f)
    lineTo(size.width - cut, 0f)
    lineTo(size.width, size.height / 2f)
    lineTo(size.width - cut, size.height)
    lineTo(cut, size.height)
    lineTo(0f, size.height / 2f)
    close()
}

@Composable
fun ArenaStageBackground(
    darkTheme: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val brush = if (darkTheme) {
        Brush.radialGradient(
            colors = listOf(
                ArenaPurpleRoyal.copy(alpha = 0.55f),
                ArenaNavyCard.copy(alpha = 0.9f),
                ArenaNavyDeep
            ),
            radius = 1200f
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.background,
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                MaterialTheme.colorScheme.background
            )
        )
    }
    Box(
        modifier = modifier.background(brush)
    ) {
        content()
    }
}

@Composable
fun ArenaTopBar(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("top_bar_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Navigate back",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.width(4.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        actions()
    }
}

enum class AnswerVisualState {
    NORMAL,
    SELECTED,
    CORRECT,
    WRONG,
    ELIMINATED
}

@Composable
fun KbcOptionPlate(
    letter: String,
    text: String,
    visualState: AnswerVisualState,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (visualState == AnswerVisualState.SELECTED) 1.015f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 400f),
        label = "optionScale"
    )
    val bgColor by animateColorAsState(
        targetValue = when (visualState) {
            AnswerVisualState.SELECTED -> ArenaAmberSelected.copy(alpha = 0.25f)
            AnswerVisualState.CORRECT -> ArenaEmeraldContainer
            AnswerVisualState.WRONG -> ArenaCrimsonContainer
            AnswerVisualState.ELIMINATED -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f)
            AnswerVisualState.NORMAL -> MaterialTheme.colorScheme.surfaceVariant
        },
        label = "optionBg"
    )
    val borderColor by animateColorAsState(
        targetValue = when (visualState) {
            AnswerVisualState.SELECTED -> ArenaGoldBright
            AnswerVisualState.CORRECT -> ArenaEmeraldCorrect
            AnswerVisualState.WRONG -> ArenaCrimsonWrong
            AnswerVisualState.ELIMINATED -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            AnswerVisualState.NORMAL -> MaterialTheme.colorScheme.outline
        },
        label = "optionBorder"
    )
    val badgeBg = when (visualState) {
        AnswerVisualState.SELECTED -> ArenaGoldPrimary
        AnswerVisualState.CORRECT -> ArenaEmeraldCorrect
        AnswerVisualState.WRONG -> ArenaCrimsonWrong
        AnswerVisualState.ELIMINATED -> MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        AnswerVisualState.NORMAL -> ArenaPurpleRoyal
    }
    val textColor = when (visualState) {
        AnswerVisualState.ELIMINATED -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f)
        AnswerVisualState.CORRECT, AnswerVisualState.WRONG -> Color.White
        else -> MaterialTheme.colorScheme.onSurface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .scale(scale)
            .clip(HexPlateShape)
            .background(bgColor)
            .border(
                width = if (visualState == AnswerVisualState.NORMAL) 1.4.dp else 2.2.dp,
                color = borderColor,
                shape = HexPlateShape
            )
            .clickable(enabled = enabled && visualState != AnswerVisualState.ELIMINATED, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(badgeBg),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = letter,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (visualState == AnswerVisualState.SELECTED) ArenaNavyDeep else Color.White
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = if (visualState == AnswerVisualState.ELIMINATED) "— — —" else text,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (visualState == AnswerVisualState.NORMAL) FontWeight.Medium else FontWeight.Bold,
            color = textColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun CountdownRing(
    timeRemaining: Int,
    totalTime: Int,
    modifier: Modifier = Modifier
) {
    val progress = (timeRemaining.toFloat() / totalTime.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "timerArc")
    val ringColor = when {
        timeRemaining <= 5 -> ArenaCrimsonWrong
        timeRemaining <= 10 -> ArenaAmberSelected
        else -> ArenaGoldPrimary
    }
    Box(
        modifier = modifier.size(64.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(64.dp)) {
            val stroke = 6.dp.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "${timeRemaining}s",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = ringColor
        )
    }
}

@Composable
fun GoldAccentCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else modifier
    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(
            1.dp,
            Brush.horizontalGradient(listOf(ArenaGoldDark.copy(alpha = 0.5f), ArenaGoldPrimary.copy(alpha = 0.7f), ArenaGoldDark.copy(alpha = 0.5f)))
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        content()
    }
}

@Composable
fun MetricPill(label: String, value: String, accent: Color = ArenaGoldPrimary, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
