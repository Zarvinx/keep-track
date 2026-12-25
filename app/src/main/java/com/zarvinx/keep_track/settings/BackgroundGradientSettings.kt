package com.zarvinx.keep_track.settings

import android.content.SharedPreferences
import androidx.compose.ui.graphics.Color
import com.zarvinx.keep_track.Preferences
import com.zarvinx.keep_track.ui.theme.BackgroundGradientOption
import com.zarvinx.keep_track.ui.theme.backgroundGradientOptions
import com.zarvinx.keep_track.ui.theme.defaultCustomBackgroundEnd
import com.zarvinx.keep_track.ui.theme.defaultCustomBackgroundStart

private const val COLOR_MAX = 255f

fun readInitialCustomBackgroundStartHex(prefs: SharedPreferences): String {
    return prefs.getString(
        Preferences.KEY_PREF_BACKGROUND_GRADIENT_CUSTOM_START,
        colorToHex(defaultCustomBackgroundStart())
    ) ?: colorToHex(defaultCustomBackgroundStart())
}

fun readInitialCustomBackgroundEndHex(prefs: SharedPreferences): String {
    return prefs.getString(
        Preferences.KEY_PREF_BACKGROUND_GRADIENT_CUSTOM_END,
        colorToHex(defaultCustomBackgroundEnd())
    ) ?: colorToHex(defaultCustomBackgroundEnd())
}

fun parseColorHexOrDefault(colorHex: String, defaultColor: Color): Color {
    val normalized = colorHex.removePrefix("#")
    if (normalized.length != 6) return defaultColor
    return try {
        val intValue = normalized.toLong(16).toInt()
        Color(
            red = ((intValue shr 16) and 0xFF) / COLOR_MAX,
            green = ((intValue shr 8) and 0xFF) / COLOR_MAX,
            blue = (intValue and 0xFF) / COLOR_MAX
        )
    } catch (_: NumberFormatException) {
        defaultColor
    }
}

fun colorToHex(color: Color): String {
    val red = (color.red * COLOR_MAX).toInt().coerceIn(0, 255)
    val green = (color.green * COLOR_MAX).toInt().coerceIn(0, 255)
    val blue = (color.blue * COLOR_MAX).toInt().coerceIn(0, 255)
    return "#%02X%02X%02X".format(red, green, blue)
}

fun buildBackgroundGradientOptions(
    customStartHex: String,
    customEndHex: String
): List<BackgroundGradientOption> {
    val start = parseColorHexOrDefault(customStartHex, defaultCustomBackgroundStart())
    val end = parseColorHexOrDefault(customEndHex, defaultCustomBackgroundEnd())
    return backgroundGradientOptions(start, end)
}

fun readInitialBackgroundGradient(
    prefs: SharedPreferences
): String {
    val saved = prefs.getString(
        Preferences.KEY_PREF_BACKGROUND_GRADIENT,
        Preferences.BACKGROUND_GRADIENT_MIST_BLUE
    ) ?: Preferences.BACKGROUND_GRADIENT_MIST_BLUE

    val validIds = backgroundGradientOptions(
        defaultCustomBackgroundStart(),
        defaultCustomBackgroundEnd()
    ).map { it.id }.toSet()
    return if (saved in validIds) saved else Preferences.BACKGROUND_GRADIENT_MIST_BLUE
}
