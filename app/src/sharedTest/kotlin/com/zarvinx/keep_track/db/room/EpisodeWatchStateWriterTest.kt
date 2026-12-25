package com.zarvinx.keep_track.db.room

import androidx.room3.executeSQL
import androidx.room3.withWriteTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EpisodeWatchStateWriterTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Before
    fun setUp() {
        AppDatabase.closeInstance()
        context.deleteDatabase(AppDatabaseFile.resolveDbName())
    }

    @After
    fun tearDown() {
        AppDatabase.closeInstance()
        context.deleteDatabase(AppDatabaseFile.resolveDbName())
    }

    @Test
    fun setSeasonWatched_marksOnlyAlreadyAiredEpisodes() = runBlocking(Dispatchers.IO) {
        val db = AppDatabase.getInstance(context)
        val showId = 1001
        val nowSeconds = System.currentTimeMillis() / 1000
        db.withWriteTransaction {
            executeSQL("INSERT INTO shows (_id, tmdb_id, name) VALUES ($showId, 1001, 'Test Show')")
            executeSQL(
                "INSERT INTO episodes (show_id, name, season_number, episode_number, first_aired, watched) VALUES " +
                    "($showId, 'Aired episode', 1, 1, ${nowSeconds - 86400}, 0), " +
                    "($showId, 'Future episode', 1, 2, ${nowSeconds + 86400}, 0)"
            )
        }

        val writer = EpisodeWatchStateWriter(context)
        writer.setSeasonWatched(showId = showId, seasonNumber = 1, watched = true)

        val episodes = db.appReadDao().getEpisodesForSeason(showId, 1)
        val watchedByEpisodeNumber = episodes.associate { it.episodeNumber to (it.watched ?: 0) }

        assertEquals(1, watchedByEpisodeNumber[1])
        assertEquals(0, watchedByEpisodeNumber[2])
    }
}
