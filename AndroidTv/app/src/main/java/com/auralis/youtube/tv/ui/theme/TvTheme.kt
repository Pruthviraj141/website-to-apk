package com.auralis.youtube.tv.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.darkColorScheme

object TvColors {
    val Background = Color(0xFF0B0F14)
    val Surface = Color(0xFF151C24)
    val SurfaceElevated = Color(0xFF1E2834)
    val PrimaryRed = Color(0xFFFF2D20)
    val AccentAmber = Color(0xFFF8BC82)
    val AccentGreen = Color(0xFF4ADE80)
    val TextPrimary = Color(0xFFF4F6F8)
    val TextSecondary = Color(0xFF9BA8B8)
    val Border = Color(0xFF2D3948)
    val FocusBorder = Color(0xFFF4F6F8)
}

private val TvDarkColorScheme = darkColorScheme(
    primary = TvColors.PrimaryRed,
    onPrimary = Color.White,
    secondary = TvColors.AccentAmber,
    onSecondary = Color(0xFF17130F),
    background = TvColors.Background,
    onBackground = TvColors.TextPrimary,
    surface = TvColors.Surface,
    onSurface = TvColors.TextPrimary,
    surfaceVariant = TvColors.SurfaceElevated,
    onSurfaceVariant = TvColors.TextSecondary,
    border = TvColors.Border
)

@Composable
fun AuralisTvTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TvDarkColorScheme,
        content = content
    )
}

fun formatDuration(seconds: Long): String {
    if (seconds <= 0L) return ""
    val hrs = seconds / 3600
    val mins = (seconds % 3600) / 60
    val secs = seconds % 60
    return if (hrs > 0) {
        "%d:%02d:%02d".format(hrs, mins, secs)
    } else {
        "%d:%02d".format(mins, secs)
    }
}

fun formatTimeMs(ms: Long): String {
    if (ms <= 0L) return "0:00"
    return formatDuration(ms / 1000L)
}

fun formatCount(count: Long, suffix: String = ""): String {
    if (count < 0L) return ""
    val formatted = when {
        count >= 1_000_000_000L -> "%.1fB".format(count / 1_000_000_000.0)
        count >= 1_000_000L -> "%.1fM".format(count / 1_000_000.0)
        count >= 1_000L -> "%.1fK".format(count / 1_000.0)
        else -> count.toString()
    }.replace(".0", "")
    return if (suffix.isNotEmpty()) "$formatted $suffix" else formatted
}

