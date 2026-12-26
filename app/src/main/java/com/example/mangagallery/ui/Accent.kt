package com.example.mangagallery.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** Saved by position, so add new colors at the end. null = follow the system (wallpaper) colors. */
enum class Accent(val label: String, val light: Color?, val dark: Color?) {
    System("System", null, null),
    Red("Red", Color(0xFFB3261E), Color(0xFFFFB4AB)),
    Orange("Orange", Color(0xFF9A4600), Color(0xFFFFB68A)),
    Green("Green", Color(0xFF2E6B30), Color(0xFF95D78F)),
    Teal("Teal", Color(0xFF006A6A), Color(0xFF6FD7D6)),
    Purple("Purple", Color(0xFF6F43C0), Color(0xFFD3BBFF)),
    Pink("Pink", Color(0xFFA8326A), Color(0xFFFFB0CC)),
}

/** Plain white, dark gray or (oled, with darkTheme) pure black backgrounds, the same for every accent. */
fun ColorScheme.withNeutralBackground(darkTheme: Boolean, oled: Boolean): ColorScheme {
    val base = if (darkTheme) Color(0xFF121212) else Color.White
    val ink = if (darkTheme) Color.White else Color.Black
    fun tone(amount: Float) = lerp(base, ink, amount)
    val neutral = copy(
        surfaceTint = base,
        background = tone(0f), surface = tone(0f),
        surfaceVariant = tone(0.1f),
        surfaceContainerLowest = tone(0f), surfaceContainerLow = tone(0.03f),
        surfaceContainer = tone(0.05f), surfaceContainerHigh = tone(0.07f),
        surfaceContainerHighest = tone(0.1f),
    )
    if (!oled) return neutral
    // Dialogs and controls keep their dark gray so they stand out from the black.
    return neutral.copy(
        surfaceTint = Color.Black, background = Color.Black, surface = Color.Black,
        surfaceContainerLowest = Color.Black, surfaceContainer = Color.Black,
    )
}

/** Replaces the accent colors only. */
fun ColorScheme.withAccent(accent: Accent, darkTheme: Boolean): ColorScheme {
    val color = (if (darkTheme) accent.dark else accent.light) ?: return this
    val base = if (darkTheme) Color(0xFF121212) else Color.White
    val ink = if (darkTheme) Color.White else Color.Black
    val onAccent = if (darkTheme) Color.Black else Color.White
    val container = lerp(base, color, 0.3f)
    val onContainer = lerp(color, ink, 0.6f)
    return copy(
        primary = color, onPrimary = onAccent,
        primaryContainer = container, onPrimaryContainer = onContainer,
        secondary = color, onSecondary = onAccent,
        secondaryContainer = container, onSecondaryContainer = onContainer,
    )
}
