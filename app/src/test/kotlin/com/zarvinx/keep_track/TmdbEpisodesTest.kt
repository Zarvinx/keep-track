package com.zarvinx.keep_track

import com.uwetrottmann.tmdb2.entities.TvSeason
import com.uwetrottmann.tmdb2.entities.TvShow
import com.zarvinx.keep_track.tvdb.Episode
import com.zarvinx.keep_track.tvdb.GetShowParser
import com.zarvinx.keep_track.tvdb.loadCompleteEpisodes
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TmdbEpisodesTest {
    private fun series() = TvShow().apply {
        number_of_seasons = 2
        number_of_episodes = 2
        seasons = listOf(1, 2).map { number ->
            TvSeason().apply {
                season_number = number
                episode_count = 1
            }
        }
    }

    private fun season(number: Int) = listOf(Episode().apply {
        seasonNumber = number
        episodeNumber = 1
    })

    @Test
    fun missingShowIdIsRejected() {
        assertNull(GetShowParser().parse(series(), "en"))
    }

    @Test
    fun partialSeasonFetchCannotBecomeAReplacementEpisodeList() {
        assertNull(loadCompleteEpisodes(series()) { if (it == 2) null else season(it) })
        assertNull(loadCompleteEpisodes(series()) { if (it == 1) emptyList() else season(it) })
        assertNull(loadCompleteEpisodes(series()) { season(1) })
        assertNull(loadCompleteEpisodes(series().apply { seasons = null }, ::season))
        assertNull(loadCompleteEpisodes(series().apply { number_of_seasons = 3 }, ::season))
    }

    @Test
    fun validSeasonsIncludeSpecials() {
        val show = series()
        show.seasons = listOf(TvSeason().apply { season_number = 0 }) + show.seasons.orEmpty()
        assertEquals(listOf(0, 1, 2), loadCompleteEpisodes(show, ::season)?.map { it.seasonNumber })
    }
}
