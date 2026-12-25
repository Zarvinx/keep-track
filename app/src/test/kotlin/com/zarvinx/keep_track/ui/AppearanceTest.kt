package com.zarvinx.keep_track.ui

import com.zarvinx.keep_track.ui.theme.statusBarTint
import com.zarvinx.keep_track.ui.theme.statusBarProtection
import com.zarvinx.keep_track.ui.theme.backgroundGradientOptions
import com.zarvinx.keep_track.ui.theme.bottomBarColor
import androidx.compose.ui.graphics.compositeOver
import com.zarvinx.keep_track.MessageColors
import com.zarvinx.keep_track.Preferences
import com.zarvinx.keep_track.ui.theme.complementaryAccent
import com.zarvinx.keep_track.ui.theme.findBackgroundGradientOption
import com.zarvinx.keep_track.settings.AccentPreset
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.zarvinx.keep_track.ui.theme.contrastingInk
import com.zarvinx.keep_track.ui.theme.readableAccent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppearanceTest {
    @Test
    fun nightMintUsesWhiteIconsAndAllGradientsProtectTheClock() {
        val mint = findBackgroundGradientOption(Preferences.BACKGROUND_GRADIENT_NIGHT_MINT)
        assertEquals(Color.White, contrastingInk(mint.statusBarTint))
        for (gradient in backgroundGradientOptions() + mint.copy(startColor = Color.White, endColor = Color.Black)) {
            val ink = contrastingInk(gradient.statusBarTint).luminance()
            val top = gradient.statusBarProtection().compositeOver(gradient.startColor).luminance()
            assertTrue(gradient.label, (maxOf(ink, top) + 0.05f) / (minOf(ink, top) + 0.05f) >= 4.5f)
        }
    }

    @Test
    fun navigationTintKeepsIconsReadableAcrossPresets() {
        for (background in backgroundGradientOptions()) {
            for (dark in listOf(false, true)) {
                val scheme = if (dark) darkColorScheme() else lightColorScheme()
                val bar = background.bottomBarColor(scheme.surface, dark)
                assertEquals(if (dark) Color.White else Color.Black, contrastingInk(bar))
                val icon = scheme.onSurfaceVariant.luminance()
                val surface = bar.luminance()
                assertTrue((maxOf(icon, surface) + 0.05f) / (minOf(icon, surface) + 0.05f) >= 4.5f)
            }
        }
    }

    @Test
    fun snackbarsStayReadableOverLightAndDarkArtwork() {
        for (dark in listOf(false, true)) {
            val normal = MessageColors(dark, error = false)
            val error = MessageColors(dark, error = true)
            assertTrue(error.tint.red - error.tint.green > 0.1f)
            for (colors in listOf(normal, error)) {
                assertEquals(dark, colors.content.luminance() > 0.5f)
                for (artwork in listOf(Color.Black, Color.White)) {
                    val background = colors.glass.compositeOver(artwork).luminance()
                    val text = colors.content.luminance()
                    assertTrue((maxOf(text, background) + 0.05f) / (minOf(text, background) + 0.05f) >= 4.5f)
                }
            }
        }
    }

    @Test
    fun pineShadowUsesReadableAmberInBothThemes() {
        val pine = findBackgroundGradientOption(Preferences.BACKGROUND_GRADIENT_PINE_SHADOW)
        for (dark in listOf(false, true)) {
            val accent = complementaryAccent(pine, dark)
            val scheme = if (dark) darkColorScheme() else lightColorScheme()
            assertTrue(accent.red > accent.green && accent.green > accent.blue)
            assertEquals(accent, readableAccent(accent, scheme.surfaceContainerHigh))
        }
    }

    @Test
    fun presetShadesNeedNoContrastAdjustment() {
        for (preset in AccentPreset.entries) {
            assertEquals(preset.light, readableAccent(preset.shade(false), lightColorScheme().surfaceContainerHigh))
            assertEquals(preset.dark, readableAccent(preset.shade(true), darkColorScheme().surfaceContainerHigh))
        }
    }

    @Test
    fun accentsAndButtonLabelsStayReadableInBothThemes() {
        fun contrast(a: Color, b: Color): Float {
            val x = a.luminance()
            val y = b.luminance()
            return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
        }
        for (scheme in listOf(lightColorScheme(), darkColorScheme())) {
            val surface = scheme.surfaceContainerHigh
            for (color in listOf(Color.Black, Color.White, Color(0xFF2B1AAD), Color(0xFFDEC314), Color(0xFFAD1A1A))) {
                val result = readableAccent(color, surface)
                assertTrue(contrast(result, surface) >= 4.5f)
                assertTrue(contrast(result, contrastingInk(result)) >= 4.5f)
                if (contrast(color, surface) >= 4.5f) assertEquals(color, result)
            }
        }
    }
}
