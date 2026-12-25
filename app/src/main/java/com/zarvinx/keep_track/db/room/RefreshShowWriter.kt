package com.zarvinx.keep_track.db.room

import android.content.Context
import androidx.room3.withWriteTransaction
import com.zarvinx.keep_track.tvdb.Episode
import com.zarvinx.keep_track.tvdb.Show
import org.apache.commons.collections4.map.MultiKeyMap

/**
 * Applies TMDB refresh results to local show and episode rows.
 *
 * Writes are performed in a single Room transaction.
 */
class RefreshShowWriter(
    context: Context
) {
    private val roomDb: AppDatabase = AppDatabase.getInstance(context.applicationContext)
    private val refreshDao: RefreshShowRoomDao = roomDb.refreshShowDao()

    /**
     * Reconciles one show and its episode set against remote data.
     */
    suspend fun refreshShow(
        showId: Int,
        show: Show,
        episodes: MutableList<Episode>
    ) {
        refreshWithRoom(showId, show, episodes)
    }

    private suspend fun refreshWithRoom(showId: Int, show: Show, episodes: MutableList<Episode>) {
        roomDb.withWriteTransaction {
            // The user may have deleted the show while the network request was running.
            if (refreshDao.updateShow(show.toRefreshShowUpdate(showId)) == 0) return@withWriteTransaction

            val seasonPairMap = MultiKeyMap<Any, Episode>()
            val seen = HashSet<String>()
            val tmdbMap = HashMap<Int, Episode>()

            episodes.forEach { episode ->
                val tmdbId = episode.tmdbId
                if (tmdbId != null && tmdbId > 0) {
                    tmdbMap[tmdbId] = episode
                }
                seasonPairMap.put(episode.seasonNumber, episode.episodeNumber, episode)
            }

            val existingRows = refreshDao.getEpisodesForShow(showId)
            for (row in existingRows) {
                var matched = row.tmdbId?.let { tmdbMap[it] }
                if (matched == null) {
                    matched = seasonPairMap.get(
                        row.seasonNumber ?: Int.MIN_VALUE,
                        row.episodeNumber ?: Int.MIN_VALUE
                    )
                    if (matched != null) {
                        if (seen.contains(matched.identifier())) {
                            refreshDao.deleteEpisodeById(row.id)
                        } else {
                            seen.add(matched.identifier())
                            episodes.remove(matched)
                        }
                        continue
                    }
                } else if (seen.contains(matched.identifier())) {
                    refreshDao.deleteEpisodeById(row.id)
                    continue
                } else {
                    seen.add(matched.identifier())
                }

                if (matched == null) {
                    refreshDao.deleteEpisodeById(row.id)
                } else {
                    refreshDao.updateEpisode(matched.toRefreshEpisodeUpdate(row.id, showId))
                    episodes.remove(matched)
                }
            }

            episodes.forEach { episode ->
                refreshDao.insertEpisode(episode.toEpisodeInsertEntity(showId))
            }

            val seasonEntities = show.seasonNames
                ?.entries
                ?.map { (seasonNumber, name) -> SeasonEntity(showId = showId, seasonNumber = seasonNumber, name = name) }
                ?: emptyList()
            refreshDao.deleteSeasonNamesForShow(showId)
            if (seasonEntities.isNotEmpty()) {
                refreshDao.upsertSeasonNames(seasonEntities)
            }
        }
    }
}
