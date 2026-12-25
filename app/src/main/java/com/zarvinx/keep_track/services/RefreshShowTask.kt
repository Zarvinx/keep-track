package com.zarvinx.keep_track.services

import com.zarvinx.keep_track.RefreshShowUtil

/**
 * Background task that refreshes one show from TMDB into local storage.
 *
 * Throws when refresh fails so callers using [AsyncTask] can surface a UI error.
 */
class RefreshShowTask(private val showId: Int) : BackgroundTask<Void?> {
    /**
     * Performs the refresh and signals failure via exception.
     */
    override suspend fun call(): Void? {
        val refreshed = RefreshShowUtil.refreshShow(showId)
        if (!refreshed) {
            throw IllegalStateException("Refresh failed for showId=$showId")
        }
        return null
    }

    companion object {
        private val TAG = RefreshShowTask::class.java.name
    }
}
