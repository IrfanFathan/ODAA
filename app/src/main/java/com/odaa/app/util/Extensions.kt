package com.odaa.app.util

import androidx.compose.ui.graphics.Color

/**
 * Parse a hex color string to a Compose Color.
 * Supports formats: "#RRGGBB", "#AARRGGBB", "RRGGBB"
 */
fun String.toComposeColor(): Color {
    val hex = this.removePrefix("#")
    return when (hex.length) {
        6 -> Color(android.graphics.Color.parseColor("#FF$hex"))
        8 -> Color(android.graphics.Color.parseColor("#$hex"))
        else -> Color.Gray
    }
}

/**
 * Convert a Compose Color to a hex string "#RRGGBB".
 */
fun Color.toHexString(): String {
    val r = (red * 255).toInt()
    val g = (green * 255).toInt()
    val b = (blue * 255).toInt()
    return String.format("#%02X%02X%02X", r, g, b)
}

/**
 * Format a confidence value as a percentage string.
 */
fun Float.toPercentString(): String {
    return "${(this * 100).toInt()}%"
}
