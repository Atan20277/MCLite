package com.atan.mclite.core.settings

import android.content.Context

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): LauncherSettings {
        val size = prefs.getInt(KEY_FONT_SIZE, LauncherSettings.DEFAULT_FONT_SP)
            .coerceIn(LauncherSettings.MIN_FONT_SP, LauncherSettings.MAX_FONT_SP)
        val accent = AccentColor.fromKey(prefs.getString(KEY_ACCENT, AccentColor.GREEN.key))
        val haptics = prefs.getBoolean(KEY_HAPTICS, false)
        val animations = prefs.getBoolean(KEY_ANIMATIONS, false)
        return LauncherSettings(
            terminalFontSizeSp = size,
            accentColor = accent,
            hapticFeedback = haptics,
            uiAnimationsEnabled = animations
        )
    }

    fun save(settings: LauncherSettings) {
        prefs.edit()
            .putInt(KEY_FONT_SIZE, settings.terminalFontSizeSp.coerceIn(LauncherSettings.MIN_FONT_SP, LauncherSettings.MAX_FONT_SP))
            .putString(KEY_ACCENT, settings.accentColor.key)
            .putBoolean(KEY_HAPTICS, settings.hapticFeedback)
            .putBoolean(KEY_ANIMATIONS, settings.uiAnimationsEnabled)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "mclite_settings"
        private const val KEY_FONT_SIZE = "terminal_font_size_sp"
        private const val KEY_ACCENT = "accent_color"
        private const val KEY_HAPTICS = "haptic_feedback"
        private const val KEY_ANIMATIONS = "ui_animations"
    }
}
