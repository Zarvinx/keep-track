package com.zarvinx.keep_track.settings

import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import com.zarvinx.keep_track.Preferences
import com.zarvinx.keep_track.R

// The original picker stored preset choices as custom hex values.
internal enum class AccentPreset(
    val label: String,
    val legacyHex: String,
    val light: Color,
    val dark: Color
) {
    Ember("Ember", "#de6f14", Color(0xFFA63F00), Color(0xFFFF9955)),
    Gold("Gold", "#dec314", Color(0xFF795D00), Color(0xFFDEC314)),
    Lime("Lime", "#97de14", Color(0xFF496900), Color(0xFFA2DD46)),
    Forest("Forest", "#0e8216", Color(0xFF126832), Color(0xFF60CF85)),
    Aqua("Aqua", "#14dea1", Color(0xFF006B5A), Color(0xFF40DBC2)),
    Azure("Azure", "#1486de", Color(0xFF0061A6), Color(0xFF62B6FF)),
    Indigo("Indigo", "#2b1aad", Color(0xFF4131A8), Color(0xFFA49AFF)),
    Violet("Violet", "#861aad", Color(0xFF7B239B), Color(0xFFDA93FF)),
    Crimson("Crimson", "#ad1a1a", Color(0xFFAE1F38), Color(0xFFFF8090));

    val id = "preset:" + label.lowercase()
    fun shade(isDark: Boolean) = if (isDark) dark else light
}


data class AccentColorOption(
    val value: String,
    val label: String,
    val color: Color? = null
)

fun buildAccentColorOptions(
    dynamicColorsSupported: Boolean,
    isDark: Boolean,
    stringResolver: (Int) -> String
): List<AccentColorOption> {
    return buildList {
        if (dynamicColorsSupported) {
            add(
                AccentColorOption(
                    value = Preferences.ACCENT_COLORS_DYNAMIC,
                    label = stringResolver(R.string.pref_accent_colors_dynamic)
                )
            )
        }
        add(
            AccentColorOption(
                value = Preferences.ACCENT_COLORS_APP,
                label = stringResolver(R.string.pref_accent_colors_app)
            )
        )
        add(AccentColorOption(Preferences.ACCENT_COLORS_MATCH, stringResolver(R.string.complement_background)))
        AccentPreset.entries.forEach { preset ->
            add(AccentColorOption(preset.id, preset.label, preset.shade(isDark)))
        }
    }
}

fun readInitialAccentColorsMode(
    prefs: SharedPreferences,
    dynamicColorsSupported: Boolean
): String {
    val mode = if (prefs.contains(Preferences.KEY_PREF_ACCENT_COLORS_MODE)) {
        prefs.getString(
            Preferences.KEY_PREF_ACCENT_COLORS_MODE,
            Preferences.ACCENT_COLORS_DYNAMIC
        ) ?: Preferences.ACCENT_COLORS_DYNAMIC
    } else {
        val legacyDynamicEnabled = prefs.getBoolean(Preferences.KEY_PREF_DYNAMIC_COLORS, true)
        if (legacyDynamicEnabled) Preferences.ACCENT_COLORS_DYNAMIC else Preferences.ACCENT_COLORS_APP
    }

    if (mode.startsWith(Preferences.ACCENT_COLORS_CUSTOM_PREFIX)) {
        val hex = mode.removePrefix(Preferences.ACCENT_COLORS_CUSTOM_PREFIX)
        if (hex.equals(prefs.getString(Preferences.KEY_CUSTOM_ACCENT, null), ignoreCase = true)) return mode
        return AccentPreset.entries.find { it.legacyHex.equals(hex, ignoreCase = true) }?.id ?: mode
    }
    return if (!dynamicColorsSupported && mode == Preferences.ACCENT_COLORS_DYNAMIC) {
        Preferences.ACCENT_COLORS_APP
    } else if (mode == Preferences.ACCENT_COLORS_APP ||
        mode == Preferences.ACCENT_COLORS_DYNAMIC ||
        mode == Preferences.ACCENT_COLORS_MATCH ||
        AccentPreset.entries.any { it.id == mode }
    ) {
        mode
    } else {
        Preferences.ACCENT_COLORS_APP
    }
}
