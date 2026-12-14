package com.atan.mclite.core.settings

enum class AccentColor(val key: String, val label: String, val argb: Long) {
    GREEN("green", "Green", 0xFF7CFC8AFF),
    AMBER("amber", "Amber", 0xFFFFC86BFF),
    CYAN("cyan", "Cyan", 0xFF66E6FFFF),
    MONOCHROME("monochrome", "Monochrome", 0xFFE6E6E6FF);

    companion object {
        fun fromKey(value: String?): AccentColor =
            entries.firstOrNull { it.key == value?.lowercase() } ?: GREEN
    }
}

data class LauncherSettings(
    val terminalFontSizeSp: Int = DEFAULT_FONT_SP,
    val accentColor: AccentColor = AccentColor.GREEN,
    val hapticFeedback: Boolean = false,
    val uiAnimationsEnabled: Boolean = false
) {
    companion object {
        const val MIN_FONT_SP = 10
        const val MAX_FONT_SP = 22
        const val DEFAULT_FONT_SP = 13
    }
}
