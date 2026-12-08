package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ArenaDarkColorScheme = darkColorScheme(
    primary = ArenaGoldPrimary,
    onPrimary = ArenaNavyDeep,
    primaryContainer = ArenaPurpleRoyal,
    onPrimaryContainer = ArenaGoldBright,
    secondary = ArenaCyanAccent,
    onSecondary = ArenaNavyDeep,
    secondaryContainer = ArenaNavyElevated,
    onSecondaryContainer = ArenaTextPrimaryDark,
    tertiary = ArenaPurpleGlow,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFF2B1459),
    onTertiaryContainer = Color(0xFFE9D5FF),
    background = ArenaNavyDeep,
    onBackground = ArenaTextPrimaryDark,
    surface = ArenaNavySurface,
    onSurface = ArenaTextPrimaryDark,
    surfaceVariant = ArenaNavyCard,
    onSurfaceVariant = ArenaTextSecondaryDark,
    outline = ArenaOutlineDark,
    outlineVariant = Color(0xFF233066),
    error = ArenaCrimsonWrong,
    onError = Color.White,
    errorContainer = ArenaCrimsonContainer,
    onErrorContainer = Color(0xFFFEE2E2)
)

private val ArenaLightColorScheme = lightColorScheme(
    primary = ArenaLightPrimary,
    onPrimary = Color.White,
    primaryContainer = ArenaLightCard,
    onPrimaryContainer = ArenaLightPrimary,
    secondary = ArenaLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = ArenaLightSecondary,
    tertiary = ArenaLightGold,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF78350F),
    background = ArenaLightBackground,
    onBackground = ArenaLightTextPrimary,
    surface = ArenaLightSurface,
    onSurface = ArenaLightTextPrimary,
    surfaceVariant = ArenaLightCard,
    onSurfaceVariant = ArenaLightTextSecondary,
    outline = ArenaLightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF991B1B)
)

val QuizArenaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun QuizArenaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ArenaDarkColorScheme else ArenaLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = QuizArenaTypography,
        shapes = QuizArenaShapes,
        content = content
    )
}
