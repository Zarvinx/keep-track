package com.zarvinx.keep_track.ui.theme

import com.zarvinx.keep_track.settings.AccentPreset
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.lerp
import com.zarvinx.keep_track.settings.readInitialAccentColorsMode
import com.zarvinx.keep_track.settings.readInitialBackgroundGradient
import com.zarvinx.keep_track.settings.readInitialCustomBackgroundStartHex
import com.zarvinx.keep_track.settings.readInitialCustomBackgroundEndHex
import com.zarvinx.keep_track.settings.parseColorHexOrDefault
import android.content.SharedPreferences
import android.graphics.Color as AndroidColor
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.preference.PreferenceManager
import com.zarvinx.keep_track.Preferences

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF90CAF9),
    secondary = Color(0xFF81C784),
    tertiary = Color(0xFFFFB74D)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1976D2),
    secondary = Color(0xFF388E3C),
    tertiary = Color(0xFFF57C00)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeepTrackTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    var appearance by remember(prefs) { mutableStateOf(readAppearance(prefs)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { source, _ ->
            appearance = readAppearance(source)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val colors = appearanceColors(appearance)
    MaterialTheme(colorScheme = colors) {
        CompositionLocalProvider(
            LocalAppearance provides appearance,
            LocalRippleConfiguration provides RippleConfiguration(color = colors.primary),
            content = content
        )
    }
}

internal data class Appearance(
    val theme: String,
    val background: BackgroundGradientOption,
    val accent: String,
    val adjustCustomAccent: Boolean
)

internal val LocalAppearance = staticCompositionLocalOf<Appearance> { error("Missing KeepTrackTheme") }

internal fun readAppearance(prefs: SharedPreferences): Appearance {
    val start = parseColorHexOrDefault(readInitialCustomBackgroundStartHex(prefs), defaultCustomBackgroundStart())
    val end = parseColorHexOrDefault(readInitialCustomBackgroundEndHex(prefs), defaultCustomBackgroundEnd())
    return Appearance(
        prefs.getString(Preferences.KEY_PREF_THEME_MODE, null) ?: Preferences.THEME_MODE_SYSTEM,
        findBackgroundGradientOption(readInitialBackgroundGradient(prefs), start, end),
        readInitialAccentColorsMode(prefs, Build.VERSION.SDK_INT >= Build.VERSION_CODES.S),
        prefs.getBoolean(Preferences.KEY_ADJUST_CUSTOM_ACCENT, true)
    )
}

@Composable
internal fun Appearance.isDark(): Boolean = when (theme) {
    Preferences.THEME_MODE_LIGHT -> false
    Preferences.THEME_MODE_DARK -> true
    else -> isSystemInDarkTheme()
}

@Composable
internal fun appearanceColors(appearance: Appearance): ColorScheme {
    val context = LocalContext.current
    val dark = appearance.isDark()
    if (appearance.accent == Preferences.ACCENT_COLORS_DYNAMIC && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        return if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }
    val base = if (dark) DarkColorScheme else LightColorScheme
    val preset = AccentPreset.entries.find { it.id == appearance.accent }
    val accent = when {
        preset != null -> preset.shade(dark)
        appearance.accent == Preferences.ACCENT_COLORS_MATCH ->
            readableAccent(complementaryAccent(appearance.background, dark), base.surfaceContainerHigh)
        else -> {
            val custom = parseCustomAccentColor(appearance.accent) ?: return base
            if (appearance.adjustCustomAccent) readableAccent(custom, base.surfaceContainerHigh) else custom
        }
    }
    return base.copy(
        primary = accent,
        onPrimary = contrastingInk(accent),
        primaryContainer = lerp(base.surface, accent, 0.18f),
        onPrimaryContainer = base.onSurface
    )
}

internal fun contrastingInk(color: Color) = if (color.luminance() > 0.179f) Color.Black else Color.White

// Keep the chosen hue intact when possible, moving toward the light or dark
// endpoint only as far as the text contrast on settings surfaces requires.
internal fun readableAccent(color: Color, surface: Color): Color {
    val background = surface.luminance()
    fun readable(candidate: Color): Boolean {
        val value = candidate.luminance()
        return (maxOf(value, background) + 0.05f) / (minOf(value, background) + 0.05f) >= 4.5f
    }
    if (readable(color)) return color
    val target = contrastingInk(surface)
    var low = 0f
    var high = 1f
    repeat(10) {
        val mid = (low + high) / 2
        if (readable(lerp(color, target, mid))) high = mid else low = mid
    }
    return lerp(color, target, high)
}

internal fun complementaryAccent(background: BackgroundGradientOption, dark: Boolean): Color {
    // Pair pine with warm amber instead of the opposite hue on the HSV wheel.
    if (background.id == Preferences.BACKGROUND_GRADIENT_PINE_SHADOW) {
        return if (dark) Color(0xFFE9BA72) else Color(0xFF81520E)
    }

    // Use the more colorful end so a near-white or near-black stop can't dominate.
    val hsv = listOf(background.startColor, background.endColor).map { color ->
        FloatArray(3).also {
            AndroidColor.RGBToHSV((color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt(), it)
        }
    }.maxBy { it[1] * it[2] }
    return Color.hsv((hsv[0] + 180f) % 360f, hsv[1].coerceIn(0.45f, 0.85f), 0.92f)
}

private fun parseCustomAccentColor(accentMode: String): Color? {
    if (!accentMode.startsWith(Preferences.ACCENT_COLORS_CUSTOM_PREFIX)) return null
    val colorHex = accentMode.removePrefix(Preferences.ACCENT_COLORS_CUSTOM_PREFIX)
    return try {
        Color(AndroidColor.parseColor(colorHex))
    } catch (_: IllegalArgumentException) {
        null
    }
}
