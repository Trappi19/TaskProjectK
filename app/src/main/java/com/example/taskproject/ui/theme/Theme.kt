package com.example.taskproject.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// ── Palette (dark + gold, identique au web) ────────────────────────────────────

val Gold = Color(0xFFC9A84C)
val GoldLight = Color(0xFFE8C96A)
val GoldDark = Color(0xFFA8893A)
val GoldMuted = Color(0x33C9A84C)

val BgBase = Color(0xFF0F0F0F)
val BgSurface = Color(0xFF1A1A1A)
val BgCard = Color(0xFF1E1E1E)
val BgElevated = Color(0xFF252525)

val TextPrimary = Color(0xFFF5F5F5)
val TextSecondary = Color(0xFFA0A0A0)
val TextMuted = Color(0xFF666666)

val BorderDefault = Color(0xFF2A2A2A)
val BorderGold = Color(0x40C9A84C)

val PriorityLow = Color(0xFF22C55E)
val PriorityMedium = Color(0xFFF59E0B)
val PriorityHigh = Color(0xFFF97316)
val PriorityCritical = Color(0xFFEF4444)

val StatusBacklog = Color(0xFF64748B)
val StatusInProgress = Color(0xFF3B82F6)
val StatusReview = Color(0xFFA855F7)
val StatusDone = Color(0xFF22C55E)

private val AppColorScheme = darkColorScheme(
    primary = Gold,
    onPrimary = BgBase,
    primaryContainer = GoldMuted,
    onPrimaryContainer = GoldLight,
    secondary = TextSecondary,
    onSecondary = BgBase,
    background = BgBase,
    onBackground = TextPrimary,
    surface = BgSurface,
    onSurface = TextPrimary,
    surfaceVariant = BgCard,
    onSurfaceVariant = TextSecondary,
    outline = BorderDefault,
    outlineVariant = BorderGold,
    error = PriorityCritical,
    onError = Color.White,
    tertiary = StatusInProgress,
    onTertiary = Color.White
)

@Composable
fun TaskProjectTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColorScheme,
        typography = Typography,
        content = content
    )
}
