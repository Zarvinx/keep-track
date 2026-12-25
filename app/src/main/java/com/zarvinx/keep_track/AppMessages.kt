package com.zarvinx.keep_track

import androidx.annotation.StringRes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.zarvinx.keep_track.ui.theme.LocalAppearance
import com.zarvinx.keep_track.ui.theme.isDark
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest

internal class MessageColors(dark: Boolean, error: Boolean) {
    val tint = when {
        dark && error -> Color(0xFF481E23)
        dark -> Color(0xFF121416)
        error -> Color(0xFFFFDFE2)
        else -> Color(0xFFFAFAF8)
    }
    val glass = tint.copy(alpha = 0.74f)
    val content = if (dark) Color.White else Color(0xFF161719)
    val border = content.copy(alpha = 0.12f)
}

// Keep the latest result across navigation and activity recreation. A completion
// replaces its progress message immediately, even when the app was backgrounded.
object AppMessages {
    private class Message(
        override val message: String,
        val error: Boolean
    ) : SnackbarVisuals {
        override val actionLabel: String? = null
        override val withDismissAction = error
        override val duration = if (error) SnackbarDuration.Long else SnackbarDuration.Short
    }

    private val current = MutableStateFlow<Message?>(null)

    fun show(@StringRes id: Int, vararg args: Any, error: Boolean = false) {
        current.value = Message(KeepTrackApplication.instance.getString(id, *args), error)
    }

    @Composable
    fun Host(backdrop: HazeState, modifier: Modifier = Modifier) {
        val state = remember { SnackbarHostState() }
        val owner = LocalLifecycleOwner.current
        LaunchedEffect(owner, state) {
            owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                current.collectLatest { message ->
                    if (message != null) {
                        state.showSnackbar(message)
                        current.compareAndSet(message, null)
                    }
                }
            }
        }
        SnackbarHost(state, modifier.safeDrawingPadding().imePadding()) { data ->
            val error = (data.visuals as Message).error
            val shape = RoundedCornerShape(18.dp)
            val dark = LocalAppearance.current.isDark()
            val colors = remember(dark, error) { MessageColors(dark, error) }
            val style = remember(colors) {
                HazeBlurStyle {
                    backgroundColor(colors.tint)
                    blurRadius(24.dp)
                    colorEffects(listOf(HazeColorEffect.tint(colors.glass)))
                }
            }
            // Draw the glass once, without an elevated surface casting a shadow through it.
            Row(
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .widthIn(max = 600.dp)
                    .heightIn(min = 48.dp)
                    .clip(shape)
                    .border(1.dp, colors.border, shape)
                    .hazeBlur(input = HazeInput.Sources(backdrop), style = style),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = data.visuals.message,
                    modifier = Modifier.weight(1f).padding(horizontal = 16.dp, vertical = 14.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.content
                )
                if (data.visuals.withDismissAction) {
                    TextButton(
                        onClick = data::dismiss,
                        colors = ButtonDefaults.textButtonColors(contentColor = colors.content)
                    ) {
                        Text(stringResource(android.R.string.ok))
                    }
                }
            }
        }
    }
}
