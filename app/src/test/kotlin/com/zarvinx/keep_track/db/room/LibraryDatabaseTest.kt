package com.zarvinx.keep_track.db.room

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.zarvinx.keep_track.JsonBackup
import com.zarvinx.keep_track.tvdb.Episode
import com.zarvinx.keep_track.tvdb.Show
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.json.JSONException
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryDatabaseTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val db get() = AppDatabase.getInstance(context)
    private val library get() = ShowLibraryWriter(context)
    private val mutations get() = ShowMutationsWriter(context)
    private val watch get() = EpisodeWatchStateWriter(context)

    @Before
    @After
    fun resetDatabase() {
        AppDatabase.closeInstance()
        context.deleteDatabase(AppDatabaseFile.resolveDbName())
    }

    private fun episode(number: Int, season: Int = 1) = Episode().apply {
        tmdbId = 100 * season + number
        name = "Episode $number"
        seasonNumber = season
        episodeNumber = number
        firstAired = Date(1_600_000_000_000L)
    }

    private fun series() = Show().apply {
        name = "Night Ferry"
        language = "en"
        tmdbId = 41
        tvdbId = 51
        imdbId = "tt0000061"
        seasonNames = mapOf(0 to "Specials", 1 to "Outbound", 2 to "Return")
        episodes = listOf(
            episode(1, 0), episode(1), episode(2),
            episode(3).apply { firstAired = Date(4_102_444_800_000L) },
            episode(4).apply { firstAired = null },
            episode(1, 2),
        )
    }

    private fun otherSeries() = Show().apply {
        name = "Weather Station"
        language = "en"
        tmdbId = 42
        seasonNames = mapOf(1 to "Winter")
        episodes = listOf(episode(1).apply { tmdbId = 301 })
    }

    private suspend fun add(show: Show): Int {
        assertTrue(library.addShowIfMissing(show))
        return checkNotNull(db.addShowDao().findShowIdByTmdbId(show.tmdbId))
    }

    private suspend fun episodes() = db.backupDao().getAllEpisodes().associateBy { it.tmdbId }
    private suspend fun shows() = db.backupDao().getAllShows().associateBy { it.tmdbId }
    private suspend fun watched() = episodes().filterValues { it.watched == 1 }.keys

    private suspend fun seed() {
        val first = add(series())
        val second = add(otherSeries())
        mutations.setStarred(first, true)
        mutations.setArchived(second, true)
        watch.setEpisodeWatched(episodes().getValue(101).id, true)
    }

    @Test
    fun duplicateRemoteIdsNeverInsertMoreRows() = runBlocking(Dispatchers.IO) {
        val id = add(series())
        for (duplicate in listOf(
            otherSeries().apply { tmdbId = 41 },
            otherSeries().apply { tvdbId = 51 },
            otherSeries().apply { imdbId = "tt0000061" },
        )) {
            assertTrue(library.isAlreadyAdded(duplicate))
            assertFalse(library.addShowIfMissing(duplicate))
        }
        assertEquals(setOf(41), shows().keys)
        assertEquals(6, db.backupDao().getAllEpisodes().size)
        assertEquals(setOf(id), episodes().values.map { it.showId }.toSet())
        assertEquals(setOf("Specials", "Outbound", "Return"),
            db.appReadDao().observeSeasonRows(id).first().map { it.seasonName }.toSet())
    }

    @Test
    fun watchChangesRespectSeasonBoundariesAndSpecials() = runBlocking(Dispatchers.IO) {
        seed()
        val id = checkNotNull(shows().getValue(41).id)
        watch.setEpisodeWatched(episodes().getValue(101).id, false)
        assertTrue(watched().isEmpty())
        watch.setSeasonWatched(id, 1, true)
        assertEquals(setOf(101, 102), watched())
        watch.setSeasonWatched(id, 1, false)
        assertTrue(watched().isEmpty())
        watch.setShowWatched(id, true)
        assertEquals(setOf(101, 102, 103, 104, 201), watched())
        watch.setShowWatched(id, false)
        assertTrue(watched().isEmpty())
    }

    @Test
    fun refreshKeepsHistoryWhenAnEpisodeMovesAndReplacesStaleRows() = runBlocking(Dispatchers.IO) {
        seed()
        val id = checkNotNull(shows().getValue(41).id)
        val original = episodes().getValue(101)
        val updated = series().apply {
            name = "Night Ferry Revised"
            seasonNames = mapOf(1 to "Crossing")
        }
        val moved = episode(1).apply { episodeNumber = 2; name = "New title" }
        RefreshShowWriter(context).refreshShow(id, updated, mutableListOf(moved, episode(5)))
        val rows = episodes()
        assertEquals(setOf(101, 105, 301), rows.keys)
        assertEquals(original.id, rows.getValue(101).id)
        assertEquals("New title", rows.getValue(101).name)
        assertEquals(2, rows.getValue(101).episodeNumber)
        assertEquals(setOf(101), watched())
        assertEquals(updated.name, shows().getValue(41).name)
        assertEquals(1, shows().getValue(41).starred)
        assertEquals(listOf("Crossing", "Crossing"),
            db.appReadDao().observeSeasonRows(id).first().map { it.seasonName })
    }

    @Test
    fun lateRefreshCannotRecreateRowsForADeletedShow() = runBlocking(Dispatchers.IO) {
        seed()
        val id = checkNotNull(shows().getValue(41).id)
        mutations.deleteShow(id)
        RefreshShowWriter(context).refreshShow(id, series(), mutableListOf(episode(1)))
        assertEquals(setOf(42), shows().keys)
        assertEquals(setOf(301), episodes().keys)
        assertTrue(db.backupDao().getAllSeasons().none { it.showId == id })
    }

    @Test
    fun failedRefreshRollsBackMetadataAndEpisodeChanges() = runBlocking(Dispatchers.IO) {
        seed()
        val beforeShows = shows()
        val beforeEpisodes = episodes()
        val id = checkNotNull(beforeShows.getValue(41).id)
        AppDatabase.closeInstance()
        // Fail the insert after the refresh has already deleted stale episodes.
        context.openOrCreateDatabase(AppDatabaseFile.resolveDbName(), Context.MODE_PRIVATE, null)
            .use { sqlite ->
                sqlite.execSQL(
                    "CREATE TRIGGER reject_episode BEFORE INSERT ON episodes " +
                        "BEGIN SELECT RAISE(ABORT, 'simulated insert failure'); END"
                )
            }
        val update = series().apply { name = "Uncommitted title" }
        try {
            RefreshShowWriter(context).refreshShow(id, update, mutableListOf(episode(5)))
            fail("Expected the insert to fail")
        } catch (error: SQLiteException) {
            assertTrue(error.message.orEmpty().contains("simulated insert failure"))
        }
        AppDatabase.closeInstance()
        assertEquals(beforeShows, shows())
        assertEquals(beforeEpisodes, episodes())
    }

    @Test
    fun deleteRemovesOnlyTheSelectedShowAndItsEpisodes() = runBlocking(Dispatchers.IO) {
        seed()
        val other = shows().getValue(42)
        val episode = episodes().getValue(301)
        assertEquals(6, mutations.deleteShow(checkNotNull(shows().getValue(41).id)))
        assertEquals(listOf(SeasonEntity(checkNotNull(other.id), 1, "Winter")), db.backupDao().getAllSeasons())
        assertEquals(listOf(other), db.backupDao().getAllShows())
        assertEquals(listOf(episode), db.backupDao().getAllEpisodes())
    }

    @Test
    fun jsonRestoreIntoFreshDatabasePreservesShowsEpisodesAndHistory() = runBlocking(Dispatchers.IO) {
        seed()
        val originalSeasons = db.backupDao().getAllSeasons().toSet()
        val originalShows = shows()
        val originalEpisodes = episodes()
        val json = JsonBackup.exportToJson(context)
        resetDatabase()
        JsonBackup.importFromJson(context, json)
        AppDatabase.closeInstance()
        assertEquals(originalSeasons, db.backupDao().getAllSeasons().toSet())
        assertEquals(originalShows, shows())
        assertEquals(originalEpisodes, episodes())
    }

    @Test
    fun reopeningCleansOnlySeasonNamesLeftByPreviouslyDeletedShows() = runBlocking(Dispatchers.IO) {
        seed()
        val names = db.backupDao().getAllSeasons().toSet()
        db.backupDao().insertSeason(SeasonEntity(999, 1, "Deleted show"))
        AppDatabase.closeInstance()
        assertEquals(names, db.backupDao().getAllSeasons().toSet())
        assertEquals(setOf(101), watched())
    }

    @Test
    fun legacyBackupClearsStaleNamesAndRetainsWatchHistory() = runBlocking(Dispatchers.IO) {
        seed()
        val legacy = JSONObject(JsonBackup.exportToJson(context)).put("backup_version", 1)
        legacy.remove("seasons")
        JsonBackup.importFromJson(context, legacy.toString())
        assertTrue(db.backupDao().getAllSeasons().isEmpty())
        assertEquals(setOf(101), watched())
    }

    @Test
    fun malformedSeasonRollsBackTheEntireRestore() = runBlocking(Dispatchers.IO) {
        seed()
        val backup = JSONObject(JsonBackup.exportToJson(context))
        backup.getJSONArray("seasons").getJSONObject(1).remove("show_id")
        watch.setEpisodeWatched(episodes().getValue(102).id, true)
        val before = db.backupDao().getAllSeasons().toSet()
        try {
            JsonBackup.importFromJson(context, backup.toString())
            fail("Expected malformed season to fail")
        } catch (_: JSONException) {
            assertEquals(before, db.backupDao().getAllSeasons().toSet())
            assertEquals(setOf(101, 102), watched())
        }
    }

    // Only the copy is writable. Never regenerate these snapshots with the Room version under test.
    private fun installFixture(name: String) {
        val target = AppDatabaseFile.resolveDbPath(context)
        target.parentFile?.mkdirs()
        checkNotNull(javaClass.getResourceAsStream("/databases/$name")).use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
    }

    @Test
    fun opensRoom2LibraryWithSeasonNamesFlagsAndWatchHistory() = runBlocking(Dispatchers.IO) {
        installFixture("room2-v15.db")
        val list = db.appReadDao().observeShowsForList().first()
        assertEquals(mapOf(1 to "Night Ferry", 2 to "Weather Station"), list.associate { it.id to it.name })
        val library = shows()
        assertEquals(setOf(41, 42), library.keys)
        assertEquals(1, library.getValue(41).starred)
        assertEquals(1, library.getValue(42).archived)
        assertEquals(setOf(1, 101, 102, 103, 104, 201, 301), episodes().keys)
        assertEquals(setOf(101), watched())
        assertEquals(listOf("Specials", "Outbound", "Outbound", "Outbound", "Outbound", "Return"),
            db.appReadDao().observeSeasonRows(1).first().map { it.seasonName })
        assertEquals("Winter", db.appReadDao().observeSeasonRows(2).first().single().seasonName)

        watch.setEpisodeWatched(episodes().getValue(102).id, true)
        AppDatabase.closeInstance()
        assertEquals(setOf(101, 102), watched())
        assertEquals(list, db.appReadDao().observeShowsForList().first())
    }

    @Test
    fun migratesSchema14WithoutLosingExistingEpisodes() = runBlocking(Dispatchers.IO) {
        installFixture("legacy-v14.db")
        assertEquals(7, shows().getValue(41).id)
        val pilot = db.backupDao().getAllEpisodes().single()
        assertEquals(95, pilot.id)
        assertEquals(7, pilot.showId)
        assertEquals(1, pilot.watched)
        assertNull(db.appReadDao().observeSeasonRows(7).first().single().seasonName)
        db.addShowDao().insertSeasonNames(listOf(SeasonEntity(7, 1, "Outbound")))
        AppDatabase.closeInstance()
        assertEquals("Outbound", db.appReadDao().observeSeasonRows(7).first().single().seasonName)
        assertEquals(pilot, db.backupDao().getAllEpisodes().single())
    }
}
