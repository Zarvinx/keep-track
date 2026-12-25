package com.zarvinx.keep_track.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavBackStackSerializer
import androidx.navigation3.ui.NavDisplay
import com.zarvinx.keep_track.AddShowPreviewScaffold
import com.zarvinx.keep_track.AddShowSearchScaffold
import com.zarvinx.keep_track.AboutScreen
import com.zarvinx.keep_track.BackupSettingsRoute
import com.zarvinx.keep_track.EpisodeScreen
import com.zarvinx.keep_track.MainScreen
import com.zarvinx.keep_track.SeasonScreen
import com.zarvinx.keep_track.SettingsScreen
import com.zarvinx.keep_track.refreshAllShows
import com.zarvinx.keep_track.ui.ShowDetailScreen
import com.zarvinx.keep_track.ui.ShowsViewModel

private fun screenFade() = fadeIn(tween(200)) togetherWith fadeOut(tween(150))

@Composable
fun AppNavGraph() {
    val stack = rememberSerializable(serializer = NavBackStackSerializer(AppDestination.serializer())) {
        NavBackStack<AppDestination>(AppDestination.Main)
    }

    NavDisplay(
        backStack = stack,
        modifier = Modifier.fillMaxSize(),
        onBack = stack::pop,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        transitionSpec = { screenFade() },
        popTransitionSpec = { screenFade() },
        predictivePopTransitionSpec = { screenFade() },
        entryProvider = entryProvider {
            entry<AppDestination.Main> {
                val viewModel: ShowsViewModel = hiltViewModel()
                MainScreen(
                    viewModel = viewModel,
                    onShowSelected = { stack.push(AppDestination.Show(it)) },
                    onSettings = { stack.push(AppDestination.Settings) },
                    onRefreshAll = { refreshAllShows() },
                    onAddShow = { stack.push(AppDestination.AddShowSearch()) },
                )
            }
            entry<AppDestination.Settings> {
                SettingsScreen(
                    onNavigateBack = stack::pop,
                    onBackupSettings = { stack.push(AppDestination.BackupSettings) },
                    onAbout = { stack.push(AppDestination.About) },
                )
            }
            entry<AppDestination.About> {
                AboutScreen(onNavigateBack = stack::pop)
            }
            entry<AppDestination.BackupSettings> {
                BackupSettingsRoute(onNavigateBack = stack::pop)
            }
            entry<AppDestination.Show> { show ->
                ShowDetailScreen(
                    showId = show.showId,
                    onNavigateBack = stack::pop,
                    onSeasonSelected = { stack.push(AppDestination.Season(show.showId, it)) },
                )
            }
            entry<AppDestination.Season> { season ->
                SeasonScreen(
                    showId = season.showId,
                    seasonNumber = season.seasonNumber,
                    onNavigateBack = stack::pop,
                    onEpisodeSelected = { episodeId ->
                        stack.push(AppDestination.Episode(season.showId, season.seasonNumber, episodeId))
                    },
                )
            }
            entry<AppDestination.Episode> { episode ->
                EpisodeScreen(
                    showId = episode.showId,
                    seasonNumber = episode.seasonNumber,
                    episodeId = episode.episodeId,
                    onNavigateBack = stack::pop,
                )
            }
            entry<AppDestination.AddShowSearch> { search ->
                AddShowSearchScaffold(
                    query = search.query,
                    onNavigateBack = stack::pop,
                    onShowClick = { stack.push(AppDestination.AddShowPreview(it)) },
                )
            }
            entry<AppDestination.AddShowPreview> { preview ->
                AddShowPreviewScaffold(
                    previewArgs = preview.args,
                    onNavigateBack = stack::pop,
                    onAddShow = stack::returnToLibrary,
                )
            }
        },
    )
}
