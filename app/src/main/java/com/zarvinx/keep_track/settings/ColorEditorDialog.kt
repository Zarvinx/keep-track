package com.zarvinx.keep_track.settings

import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.github.skydoves.colorpicker.compose.BrightnessSlider
import com.github.skydoves.colorpicker.compose.HsvColorPicker
import com.github.skydoves.colorpicker.compose.rememberColorPickerController
import com.zarvinx.keep_track.Preferences
import com.zarvinx.keep_track.R
import com.zarvinx.keep_track.ui.theme.*

internal enum class ColorEditor { Background, Accent }

@Composable
internal fun ColorEditorDialog(
    target: ColorEditor,
    current: Appearance,
    initial: BackgroundGradientOption,
    accentHex: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean) -> Unit
) {
    val accent = target == ColorEditor.Accent
    var adjust by rememberSaveable { mutableStateOf(current.adjustCustomAccent) }
    val initialAccent = accentHex ?: colorToHex(MaterialTheme.colorScheme.primary)
    var start by rememberSaveable { mutableStateOf(if (accent) initialAccent else colorToHex(initial.startColor)) }
    var end by rememberSaveable { mutableStateOf(colorToHex(initial.endColor)) }
    var solid by rememberSaveable { mutableStateOf(initial.startColor == initial.endColor) }
    var editingEnd by rememberSaveable { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    val hex = if (editingEnd) end else start
    fun update(value: String) {
        if (editingEnd) end = value else start = value
    }
    val valid = start.length == 7 && (accent || solid || end.length == 7)
    val first = parseColorHexOrDefault(start, initial.startColor)
    val last = if (solid) first else parseColorHexOrDefault(end, initial.endColor)

    // Keep the editor usable even when the saved accent matches the dialog surface.
    val controls = appearanceColors(current.copy(adjustCustomAccent = true))
    MaterialTheme(colorScheme = controls) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text(stringResource(if (accent) R.string.custom_accent else R.string.custom_background)) },
            text = {
                Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (!accent) {
                        Segments(listOf("gradient" to stringResource(R.string.appearance_gradient),
                            "solid" to stringResource(R.string.appearance_solid)),
                            if (solid) "solid" else "gradient") {
                            solid = it == "solid"
                            editingEnd = false
                        }
                        Box(Modifier.fillMaxWidth().height(38.dp).background(
                            Brush.linearGradient(listOf(first, last)), CircleShape))
                        if (!solid) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) {
                                    Segments(listOf("start" to stringResource(R.string.appearance_start),
                                        "end" to stringResource(R.string.appearance_end)),
                                        if (editingEnd) "end" else "start") { editingEnd = it == "end" }
                                }
                                IconButton(onClick = {
                                    val oldStart = start
                                    start = end
                                    end = oldStart
                                    editingEnd = !editingEnd
                                }) {
                                    Icon(Icons.Default.SwapHoriz, stringResource(R.string.appearance_swap))
                                }
                            }
                        }
                    } else {
                        val colors = appearanceColors(current.copy(
                            accent = Preferences.ACCENT_COLORS_CUSTOM_PREFIX + start,
                            adjustCustomAccent = adjust
                        ))
                        Surface(shape = CircleShape, color = colors.primary, contentColor = colors.onPrimary) {
                            val applied = if (valid) colorToHex(colors.primary) else "…"
                            Text(stringResource(R.string.applied_accent, applied),
                                Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.labelLarge)
                        }
                        Row(
                            Modifier.fillMaxWidth().toggleable(adjust, role = Role.Switch) { adjust = it },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(stringResource(R.string.adjust_accent), style = MaterialTheme.typography.titleSmall)
                                Text(
                                    stringResource(if (adjust) R.string.accent_auto_hint else R.string.accent_exact_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(checked = adjust, onCheckedChange = null)
                        }
                    }
                    key(editingEnd, revision) {
                        val controller = rememberColorPickerController()
                        val seed = remember { if (editingEnd) last else first }
                        HsvColorPicker(
                            modifier = Modifier.fillMaxWidth().height(156.dp),
                            controller = controller,
                            initialColor = seed,
                            onColorChanged = { if (it.fromUser) update(colorToHex(it.color)) }
                        )
                        BrightnessSlider(modifier = Modifier.fillMaxWidth().height(32.dp), controller = controller)
                    }
                    OutlinedTextField(
                        value = hex.removePrefix("#"),
                        onValueChange = { input ->
                            val digits = input.removePrefix("#")
                            if (digits.length <= 6 && digits.all { it in "0123456789abcdefABCDEF" }) {
                                update("#" + digits.uppercase())
                                if (digits.length == 6) revision++
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.appearance_hex)) },
                        prefix = { Text("#") },
                        singleLine = true,
                        isError = hex.length != 7,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, autoCorrectEnabled = false)
                    )
                }
            },
            confirmButton = {
                TextButton(enabled = valid, onClick = { onSave(start, if (solid) start else end, adjust) }) {
                    Text(stringResource(R.string.appearance_save))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
            }
        )
    }
}
