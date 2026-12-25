package com.zarvinx.keep_track.services

import android.content.Context
import java.io.IOException
import com.zarvinx.keep_track.KeepTrackApplication
import com.zarvinx.keep_track.db.room.ShowLibraryWriter
import com.zarvinx.keep_track.tvdb.Client

/**
 * Background task that fetches and inserts a show selected from add-search flow.
 *
 * Duplicate detection is delegated to [ShowLibraryWriter].
 */
class AddShowTask(
    private val tmdbId: Int,
    private val showLanguage: String
) : BackgroundTask<Boolean> {
    private val context: Context = KeepTrackApplication.instance.applicationContext
    private val showLibraryWriter = ShowLibraryWriter(context)

    /**
     * Fetches show metadata and inserts it when missing.
     */
    override suspend fun call(): Boolean {
        val tmdbClient = Client()
        val showCheck = tmdbClient.getShow(tmdbId, showLanguage, false)

        if (showCheck != null && showLibraryWriter.isAlreadyAdded(showCheck)) return false

        val show = tmdbClient.getShow(tmdbId, showLanguage, true)
            ?: throw IOException("Could not load show and episodes")
        return showLibraryWriter.addShowIfMissing(show)
    }
}
