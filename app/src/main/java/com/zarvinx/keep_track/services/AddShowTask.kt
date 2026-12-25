package com.zarvinx.keep_track.services

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import java.io.IOException
import com.zarvinx.keep_track.KeepTrackApplication
import com.zarvinx.keep_track.R
import com.zarvinx.keep_track.db.room.ShowLibraryWriter
import com.zarvinx.keep_track.tvdb.Client

/**
 * Background task that fetches and inserts a show selected from add-search flow.
 *
 * Duplicate detection is delegated to [ShowLibraryWriter].
 */
class AddShowTask(
    private val tmdbId: Int,
    private val showName: String,
    private val showLanguage: String
) : BackgroundTask<Void?> {
    private val context: Context = KeepTrackApplication.instance.applicationContext
    private val showLibraryWriter = ShowLibraryWriter(context)

    /**
     * Fetches show metadata and inserts it when missing.
     */
    override suspend fun call(): Void? {
        val tmdbClient = Client()
        val showCheck = tmdbClient.getShow(tmdbId, showLanguage, false)

        if (showCheck == null || !showLibraryWriter.isAlreadyAdded(showCheck)) {
            showMessage(context.getString(R.string.adding_show, showName))
            val show = tmdbClient.getShow(tmdbId, showLanguage, true)
                ?: throw IOException("Could not load show and episodes")
            val added = showLibraryWriter.addShowIfMissing(show)
            if (added) {
                showMessage(context.getString(R.string.show_added, showName))
            } else {
                showMessage(context.getString(R.string.show_already_added, showName))
            }
        } else {
            showMessage(context.getString(R.string.show_already_added, showName))
        }
        return null
    }

    private fun showMessage(message: String) {
        val handler = Handler(Looper.getMainLooper())
        handler.post {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

}
