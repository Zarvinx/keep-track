/*
 * Copyright (C) 2012-2014 Jamie Nicol <jamie@thenicols.net>
 * Copyright (C) 2026 Zarvinx (Kotlin/Compose conversion)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.zarvinx.keep_track

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import com.zarvinx.keep_track.ui.theme.statusBarTint
import com.zarvinx.keep_track.ui.theme.statusBarProtection
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.zarvinx.keep_track.ui.theme.bottomBarColor
import com.zarvinx.keep_track.ui.theme.isDark
import com.zarvinx.keep_track.ui.theme.LocalAppearance
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import kotlinx.coroutines.launch
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.preference.PreferenceManager
import com.zarvinx.keep_track.navigation.AppNavGraph
import com.zarvinx.keep_track.services.AsyncTask
import com.zarvinx.keep_track.services.RefreshAllShowsTask
import com.zarvinx.keep_track.ui.ShowsListScreen
import com.zarvinx.keep_track.ui.ShowsViewModel
import com.zarvinx.keep_track.ui.theme.KeepTrackTheme
import dagger.hilt.android.AndroidEntryPoint
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Hide the default action bar to prevent double title bars
        supportActionBar?.hide()

        setContent {
            KeepTrackTheme {
                AppNavGraph()
            }
        }
    }
}

fun refreshAllShows() {
    AppMessages.show(R.string.refreshing_all_shows_background)
    AsyncTask().executeAsync(
        RefreshAllShowsTask(),
        onError = {
            AppMessages.show(R.string.refresh_all_error_message, error = true)
        }
    )
}

@OptIn(ExperimentalComposeUiApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: ShowsViewModel,
    onSearchChanged: (Boolean) -> Unit,
    onShowSelected: (Int) -> Unit,
    onSettings: () -> Unit,
    onRefreshAll: () -> Unit,
    onAddShow: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val state = rememberMainScreenState(viewModel)
    val currentFilter by viewModel.currentFilter.collectAsState()
    val selectedGradient = LocalAppearance.current.background
    val protection = remember(selectedGradient) { selectedGradient.statusBarProtection() }
    val emptyStateTextColor = if (
        lerp(selectedGradient.startColor, selectedGradient.endColor, 0.5f).luminance() > 0.45f
    ) Color(0xFF202124) else Color.White
    var showFilters by remember { mutableStateOf(false) }

    val filterMenuItems = remember {
        listOf(
            FilterMenuItem(R.string.menu_filter_uncompleted, ShowsViewModel.SHOWS_FILTER_WATCHING),
            FilterMenuItem(R.string.menu_filter_starred, ShowsViewModel.SHOWS_FILTER_STARRED),
            FilterMenuItem(R.string.menu_filter_archived, ShowsViewModel.SHOWS_FILTER_ARCHIVED),
            FilterMenuItem(R.string.menu_filter_upcoming, ShowsViewModel.SHOWS_FILTER_UPCOMING),
            FilterMenuItem(R.string.menu_filter_all, ShowsViewModel.SHOWS_FILTER_ALL)
        )
    }
    val currentFilterLabel = stringResource(
        filterMenuItems.firstOrNull { it.filterValue == currentFilter }?.labelResId
            ?: R.string.menu_filter_uncompleted
    )

    DisposableEffect(state.isSearching) {
        onSearchChanged(state.isSearching)
        onDispose { onSearchChanged(false) }
    }

    LaunchedEffect(state.isSearching) {
        if (state.isSearching) {
            focusRequester.requestFocus()
            keyboardController?.show()
        }
    }

    BackHandler(enabled = state.isSearching) {
        state.closeSearch(keyboardController)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state.closeSearch(keyboardController)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hazeState = rememberHazeState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(
                selectedGradient.startColor,
                selectedGradient.endColor
            )))
    ) {
        val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        if (!state.isSearching && protection.alpha > 0f && inset > 0.dp) {
            Spacer(
                Modifier.fillMaxWidth().height(inset + 32.dp)
                    .background(Brush.verticalGradient(
                        0f to protection,
                        (inset / (inset + 32.dp)) to protection,
                        1f to protection.copy(alpha = 0f)
                    ))
            )
        }
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                if (state.isSearching) {
                    MainTopBar(
                        state = state,
                        focusRequester = focusRequester,
                        keyboardController = keyboardController
                    )
                }
            },
            bottomBar = {
                MainBottomBar(
                    currentFilterLabel = currentFilterLabel,
                    isSearching = state.isSearching,
                    onFilters = { showFilters = true },
                    onRefresh = onRefreshAll,
                    onSearch = {
                        if (state.isSearching) state.closeSearch(keyboardController)
                        else state.startSearch()
                    },
                    onAdd = onAddShow,
                    onSettings = onSettings
                )
            }
        ) { paddingValues ->
            Box(modifier = Modifier.fillMaxSize().hazeSource(state = hazeState)) {
                ShowsListScreen(
                    viewModel = viewModel,
                    hazeState = hazeState,
                    contentPadding = paddingValues,
                    emptyStateTextColor = emptyStateTextColor,
                    statusBarTint = if (state.isSearching) null else selectedGradient.statusBarTint,
                    onShowClick = onShowSelected
                )
            }
        }
    }

    if (showFilters) {
        val sheet = rememberBottomSheetState(SheetValue.Hidden, setOf(SheetValue.Hidden, SheetValue.Expanded))
        val scope = rememberCoroutineScope()
        val haptics = LocalHapticFeedback.current
        ModalBottomSheet(sheetState = sheet, onDismissRequest = { showFilters = false }) {
            Text(
                text = stringResource(R.string.menu_filter_shows_list),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 12.dp)
            )
            Column(Modifier.selectableGroup().padding(horizontal = 12.dp)) {
                filterMenuItems.forEach { item ->
                    val selected = currentFilter == item.filterValue
                    val tint by animateColorAsState(
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
                        tween(150), label = "Filter selection"
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(tint)
                            .selectable(selected, role = Role.RadioButton) {
                                if (!selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                    PreferenceManager.getDefaultSharedPreferences(context)
                                        .edit()
                                        .putInt(ShowsViewModel.KEY_PREF_SHOWS_FILTER, item.filterValue)
                                        .apply()
                                }
                                scope.launch {
                                    sheet.hide()
                                    if (!sheet.isVisible) showFilters = false
                                }
                            }
                            .height(56.dp)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val icon = when (item.filterValue) {
                            ShowsViewModel.SHOWS_FILTER_WATCHING -> Icons.Default.PlayArrow
                            ShowsViewModel.SHOWS_FILTER_STARRED -> Icons.Default.Star
                            ShowsViewModel.SHOWS_FILTER_ARCHIVED -> Icons.Default.Archive
                            ShowsViewModel.SHOWS_FILTER_UPCOMING -> Icons.Default.DateRange
                            else -> Icons.AutoMirrored.Filled.List
                        }
                        Icon(icon, contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = stringResource(item.labelResId),
                            modifier = Modifier.weight(1f).padding(start = 20.dp),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
        }
    }
}

internal val MainBottomBarHeight = 64.dp

@Composable
private fun MainBottomBar(
    currentFilterLabel: String,
    isSearching: Boolean,
    onFilters: () -> Unit,
    onRefresh: () -> Unit,
    onSearch: () -> Unit,
    onAdd: () -> Unit,
    onSettings: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val appearance = LocalAppearance.current
    val dark = appearance.isDark()
    val barColor = appearance.background.bottomBarColor(colorScheme.surface, dark)
    val window = LocalActivity.current?.window
    val view = LocalView.current
    // The surface already draws behind the navigation buttons on edge-to-edge
    // Android. Supply contrasting icons instead of a second system tint.
    if (window != null && Build.VERSION.SDK_INT >= 35) {
        DisposableEffect(window, view, dark) {
            val controller = WindowCompat.getInsetsController(window, view)
            val previousIcons = controller.isAppearanceLightNavigationBars
            val previousContrast = window.isNavigationBarContrastEnforced
            controller.isAppearanceLightNavigationBars = !dark
            window.isNavigationBarContrastEnforced = false
            onDispose {
                controller.isAppearanceLightNavigationBars = previousIcons
                window.isNavigationBarContrastEnforced = previousContrast
            }
        }
    }
    Surface(
        color = barColor,
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            HorizontalDivider(color = colorScheme.onSurface.copy(alpha = 0.08f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(MainBottomBarHeight)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomAction(
                    icon = Icons.Default.FilterList,
                    label = currentFilterLabel,
                    accessibilityLabel = stringResource(R.string.menu_filter_shows_list) + ": " + currentFilterLabel,
                    onClick = onFilters,
                    selected = true,
                    modifier = Modifier.weight(1f)
                )
                BottomAction(
                    icon = Icons.Default.Refresh,
                    label = stringResource(R.string.bottom_refresh),
                    onClick = onRefresh,
                    modifier = Modifier.weight(1f)
                )
                BottomAction(
                    icon = Icons.Default.Search,
                    label = stringResource(R.string.bottom_search),
                    onClick = onSearch,
                    selected = isSearching,
                    modifier = Modifier.weight(1f)
                )
                BottomAction(
                    icon = Icons.Default.Add,
                    label = stringResource(R.string.bottom_add),
                    onClick = onAdd,
                    emphasized = true,
                    modifier = Modifier.weight(1f)
                )
                BottomAction(
                    icon = Icons.Default.Settings,
                    label = stringResource(R.string.menu_settings),
                    onClick = onSettings,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun BottomAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    emphasized: Boolean = false,
    accessibilityLabel: String = label
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .semantics { contentDescription = accessibilityLabel }
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .height(58.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(if (emphasized) 34.dp else 28.dp)
                .background(if (emphasized) colors.primary else Color.Transparent, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    emphasized -> colors.onPrimary
                    selected -> colors.primary
                    else -> colors.onSurfaceVariant
                },
                modifier = Modifier.size(23.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) colors.primary else colors.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
