package com.zarvinx.keep_track.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch

// Only direct taps should pulse, never a library refresh or a recycled grid item.
class ActionFeedback(private val onTap: () -> Unit, val iconModifier: Modifier) {
    fun perform(action: () -> Unit) {
        onTap()
        action()
    }
}

@Composable
fun rememberActionFeedback(): ActionFeedback {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    return remember(haptics, scope) {
        val scale = Animatable(1f)
        ActionFeedback(
            onTap = {
                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                scope.launch {
                    scale.snapTo(0.82f)
                    scale.animateTo(1.12f, tween(105))
                    scale.animateTo(1f, tween(135))
                }
            },
            iconModifier = Modifier.graphicsLayer {
                scaleX = scale.value
                scaleY = scale.value
            }
        )
    }
}
