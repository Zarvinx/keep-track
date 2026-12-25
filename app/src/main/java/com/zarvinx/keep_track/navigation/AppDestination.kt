package com.zarvinx.keep_track.navigation

import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.zarvinx.keep_track.ui.AddShowPreviewArgs
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppDestination : NavKey {
    @Serializable data object Main : AppDestination
    @Serializable data object Settings : AppDestination
    @Serializable data object Appearance : AppDestination
    @Serializable data object About : AppDestination
    @Serializable data object BackupSettings : AppDestination
    @Serializable data class Show(val showId: Int) : AppDestination
    @Serializable data class Season(val showId: Int, val seasonNumber: Int) : AppDestination
    @Serializable data class Episode(val showId: Int, val seasonNumber: Int, val episodeId: Int) : AppDestination
    @Serializable data class AddShowSearch(val query: String = "") : AppDestination
    @Serializable data class AddShowPreview(val args: AddShowPreviewArgs) : AppDestination
}

// Ignore repeated taps while the previous screen is fading out.
internal fun NavBackStack<AppDestination>.push(destination: AppDestination) {
    if (last() != destination) add(destination)
}

internal fun NavBackStack<AppDestination>.pop() {
    if (size > 1) removeAt(lastIndex)
}

internal fun NavBackStack<AppDestination>.returnToLibrary() {
    while (size > 1) removeAt(lastIndex)
}
