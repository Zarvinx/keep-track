package com.zarvinx.keep_track.settings

import androidx.compose.ui.draw.rotate
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import coil3.compose.AsyncImage
import com.zarvinx.keep_track.AppMessages
import com.zarvinx.keep_track.Preferences as Pref
import com.zarvinx.keep_track.R
import com.zarvinx.keep_track.db.room.AppDatabase
import com.zarvinx.keep_track.db.room.ShowListRow
import com.zarvinx.keep_track.ui.theme.*
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceScreen(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { PreferenceManager.getDefaultSharedPreferences(context) }
    val current = LocalAppearance.current
    val backgrounds = remember(current.background) {
        buildBackgroundGradientOptions(readInitialCustomBackgroundStartHex(prefs), readInitialCustomBackgroundEndHex(prefs))
    }
    val accents = buildAccentColorOptions(Build.VERSION.SDK_INT >= Build.VERSION_CODES.S, current.isDark(), context::getString)
    val customAccent = current.accent.startsWith(Pref.ACCENT_COLORS_CUSTOM_PREFIX)
    val accentHex = if (customAccent) current.accent.removePrefix(Pref.ACCENT_COLORS_CUSTOM_PREFIX)
        else prefs.getString(Pref.KEY_CUSTOM_ACCENT, null)
    val customBackground = backgrounds.last { it.id == Pref.BACKGROUND_GRADIENT_CUSTOM }
    var editor by rememberSaveable { mutableStateOf<ColorEditor?>(null) }

    fun selectAccent(mode: String) {
        prefs.edit().putString(Pref.KEY_PREF_ACCENT_COLORS_MODE, mode).apply()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.appearance)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.content_desc_back))
                    }
                }
            )
        }
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding).imePadding().padding(horizontal = 16.dp)) {
            val wide = maxWidth >= 640.dp
            val preview: @Composable () -> Unit = { LibraryPreview(current) }
            val controls: @Composable () -> Unit = {
                Column(Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
                    SectionTitle(stringResource(R.string.pref_theme_title))
                    Segments(
                        listOf(
                            Pref.THEME_MODE_SYSTEM to stringResource(R.string.appearance_system),
                            Pref.THEME_MODE_LIGHT to stringResource(R.string.pref_theme_light),
                            Pref.THEME_MODE_DARK to stringResource(R.string.pref_theme_dark)
                        ), current.theme
                    ) { prefs.edit().putString(Pref.KEY_PREF_THEME_MODE, it).apply() }

                    SectionTitle(stringResource(R.string.appearance_background), current.background.label)
                    Swatches(columns = 5, values = backgrounds) { option ->
                        val custom = option.id == Pref.BACKGROUND_GRADIENT_CUSTOM
                        Swatch(
                            label = option.label,
                            brush = Brush.linearGradient(listOf(option.startColor, option.endColor)),
                            selected = current.background.id == option.id,
                            edit = custom,
                            round = false
                        ) {
                            if (custom) editor = ColorEditor.Background
                            else prefs.edit().putString(Pref.KEY_PREF_BACKGROUND_GRADIENT, option.id).apply()
                        }
                    }

                    val selected = accents.find { it.value == current.accent }
                    SectionTitle(stringResource(R.string.appearance_accent),
                        if (customAccent) stringResource(R.string.appearance_custom) else selected?.takeIf { it.color != null }?.label)
                    accents.filter { it.color == null }.forEach { option ->
                        val color = appearanceColors(current.copy(accent = option.value)).primary
                        val active = option.value == current.accent
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(if (active) color.copy(alpha = 0.13f) else Color.Transparent)
                                .selectable(active, role = Role.RadioButton) { selectAccent(option.value) }
                                .heightIn(min = 48.dp).padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(20.dp).background(color, CircleShape))
                            Text(option.label, Modifier.weight(1f).padding(horizontal = 12.dp),
                                style = MaterialTheme.typography.bodyMedium)
                            if (active) Icon(Icons.Default.Check, null, tint = color)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    val customColor = accentHex?.let { parseColorHexOrDefault(it, MaterialTheme.colorScheme.primary) }
                    val custom = AccentColorOption("", stringResource(R.string.custom_accent))
                    val wheel = remember(customColor) { customAccentBrush(customColor) }
                    Swatches(columns = 5, values = accents.filter { it.color != null } + custom) { option ->
                        Swatch(
                            label = option.label,
                            brush = option.color?.let { SolidColor(it) } ?: wheel,
                            selected = if (option == custom) customAccent else option.value == current.accent,
                            edit = option == custom,
                            round = true,
                            split = option == custom && customColor != null
                        ) {
                            if (option == custom) editor = ColorEditor.Accent else selectAccent(option.value)
                        }
                    }
                    AppIconPicker()
                }
            }
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    Box(Modifier.weight(1f)) { preview() }
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { controls() }
                }
            } else if (maxHeight < 420.dp) {
                Column(Modifier.verticalScroll(rememberScrollState())) { preview(); controls() }
            } else {
                Column {
                    preview()
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { controls() }
                }
            }
        }
    }
    editor?.let { target ->
        val initial = if (prefs.contains(Pref.KEY_PREF_BACKGROUND_GRADIENT_CUSTOM_START)) customBackground
            else current.background
        ColorEditorDialog(
            target, current, initial, accentHex,
            onDismiss = { editor = null },
            onSave = { start, end, adjust ->
                if (target == ColorEditor.Accent) {
                    prefs.edit()
                        .putString(Pref.KEY_CUSTOM_ACCENT, start)
                        .putBoolean(Pref.KEY_ADJUST_CUSTOM_ACCENT, adjust)
                        .putString(Pref.KEY_PREF_ACCENT_COLORS_MODE, Pref.ACCENT_COLORS_CUSTOM_PREFIX + start.lowercase())
                        .apply()
                } else {
                    prefs.edit().putString(Pref.KEY_PREF_BACKGROUND_GRADIENT_CUSTOM_START, start)
                        .putString(Pref.KEY_PREF_BACKGROUND_GRADIENT_CUSTOM_END, end)
                        .putString(Pref.KEY_PREF_BACKGROUND_GRADIENT, Pref.BACKGROUND_GRADIENT_CUSTOM).apply()
                }
                editor = null
            }
        )
    }
}

@Composable
private fun AppIconPicker() {
    val context = LocalContext.current
    var selected by remember(context) { mutableStateOf(LauncherIcon.current(context)) }
    SectionTitle(stringResource(R.string.appearance_icon))
    Swatches(columns = 3, values = LauncherIcon.entries) { icon ->
        val active = icon == selected
        val shape = RoundedCornerShape(24)
        val color = MaterialTheme.colorScheme.primary
        Box(
            Modifier.size(76.dp).clip(shape)
                .then(if (active) Modifier.border(2.dp, color, shape) else Modifier)
                .selectable(active, role = Role.RadioButton) {
                    try {
                        LauncherIcon.select(context, icon)
                        selected = icon
                    } catch (failure: RuntimeException) {
                        AppMessages.show(R.string.appearance_icon_failed, error = true)
                    }
                }.padding(5.dp)
        ) {
            Image(painterResource(icon.preview), stringResource(icon.label), Modifier.fillMaxSize())
            if (active) {
                Icon(Icons.Default.Check, null,
                    Modifier.align(Alignment.BottomEnd).size(20.dp).background(color, CircleShape).padding(2.dp),
                    tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
    Text(stringResource(R.string.appearance_icon_hint), Modifier.padding(top = 8.dp),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun SectionTitle(title: String, value: String? = null) {
    Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.titleMedium)
        if (value != null) Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
internal fun Segments(items: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().selectableGroup().background(colors.surfaceContainerHigh, RoundedCornerShape(18.dp))
        .padding(4.dp).height(IntrinsicSize.Min)) {
        items.forEach { (id, label) ->
            val active = selected == id
            Box(Modifier.weight(1f).fillMaxHeight().heightIn(min = 44.dp).clip(RoundedCornerShape(14.dp))
                .background(if (active) colors.primary else Color.Transparent)
                .selectable(active, role = Role.RadioButton) { onSelect(id) }.padding(6.dp),
                contentAlignment = Alignment.Center) {
                Text(label, style = MaterialTheme.typography.labelLarge,
                    color = if (active) colors.onPrimary else colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun <T> Swatches(columns: Int, values: List<T>, item: @Composable (T) -> Unit) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        values.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(columns) { index ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        row.getOrNull(index)?.let { item(it) }
                    }
                }
            }
        }
    }
}

private fun customAccentBrush(saved: Color?): Brush {
    val spectrum = (0..6).map { Color.hsv(it * 60f, 0.78f, 1f) }
    if (saved == null) return Brush.sweepGradient(spectrum)

    // One half shows the original hex, independent of theme and contrast adjustments.
    val stops = spectrum.mapIndexed { index, color -> index / 12f to color }
    return Brush.sweepGradient(*stops.toTypedArray(), 0.5f to saved, 1f to saved)
}

@Composable
private fun Swatch(
    label: String,
    brush: Brush,
    selected: Boolean,
    edit: Boolean,
    round: Boolean,
    split: Boolean = false,
    onClick: () -> Unit
) {
    val radius = 14.dp
    val inset = 4.dp
    val outerShape = if (round) CircleShape else RoundedCornerShape(radius)
    val innerShape = if (round) CircleShape else RoundedCornerShape(radius - inset)
    val size = if (round) Modifier.size(48.dp) else Modifier.fillMaxWidth().height(48.dp)
    val outline = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    Box(size.clip(outerShape).semantics { contentDescription = label }
        .selectable(selected, role = Role.RadioButton, onClick = onClick)
        .border(2.dp, outline, outerShape).padding(inset)
        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f), innerShape),
        contentAlignment = Alignment.Center) {
        Box(
            Modifier.matchParentSize().rotate(if (split) -45f else 0f).clip(innerShape).background(brush),
            contentAlignment = Alignment.Center
        ) {
            if (split) {
                HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.surface)
            }
        }
        if (edit || selected) {
            Icon(if (edit) Icons.Default.Edit else Icons.Default.Check, null,
                Modifier.size(23.dp).background(Color.Black.copy(alpha = 0.65f), CircleShape).padding(4.dp),
                tint = Color.White)
        }
    }
}

@Composable
internal fun LibraryPreview(appearance: Appearance) {
    val context = LocalContext.current
    val shows by remember(context) {
        AppDatabase.getInstance(context).appReadDao().observeShowsForList()
            .map { rows -> rows.filter { !it.bannerPath.isNullOrBlank() }.take(2) }
    }.collectAsState(emptyList())
    val bg = appearance.background
    val colors = appearanceColors(appearance)
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).clearAndSetSemantics {}
        .background(Brush.linearGradient(listOf(bg.startColor, bg.endColor)))) {
        Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(if (shows.size < 2) 1 else 2) { index ->
                PreviewCard(shows.getOrNull(index), colors, Modifier.weight(1f))
            }
        }
        Row(Modifier.fillMaxWidth().background(bg.bottomBarColor(colors.surface, appearance.isDark())).padding(vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            listOf(Icons.Default.FilterList, Icons.Default.Refresh, Icons.Default.Search, Icons.Default.Add, Icons.Default.Settings)
                .forEachIndexed { index, icon ->
                    val add = index == 3
                    Icon(icon, null,
                        if (add) Modifier.size(26.dp).background(colors.primary, RoundedCornerShape(8.dp)).padding(4.dp)
                        else Modifier.size(17.dp),
                        tint = when {
                            add -> colors.onPrimary
                            index == 0 -> colors.primary
                            else -> colors.onSurfaceVariant
                        })
                }
        }
    }
}

@Composable
private fun PreviewCard(show: ShowListRow?, colors: ColorScheme, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(13.dp)).background(colors.surface.copy(alpha = 0.82f))) {
        Box(Modifier.fillMaxWidth().height(62.dp)) {
            AsyncImage(
                model = show?.bannerPath?.let { "https://image.tmdb.org/t/p/w500/$it" },
                contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                fallback = painterResource(R.drawable.blank_show_banner),
                error = painterResource(R.drawable.blank_show_banner)
            )
            Text(show?.name ?: stringResource(R.string.app_name),
                Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.8f), Color.Transparent)))
                    .padding(7.dp), color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelMedium)
        }
        Box(Modifier.fillMaxWidth(0.62f).height(2.dp).background(colors.primary))
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("S01E03", style = MaterialTheme.typography.labelSmall, color = colors.onSurface)
            Icon(Icons.Default.CheckCircle, null, Modifier.size(16.dp), tint = colors.primary)
        }
    }
}
