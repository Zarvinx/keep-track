package com.zarvinx.keep_track.db.room

import androidx.room3.Dao
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

/**
 * Projection for show details used by the show detail screen.
 */
data class ShowDetailsRow(
    val name: String,
    val starred: Int?,
    val archived: Int?,
    val bannerPath: String?,
    val posterPath: String?,
    val overview: String?,
    val firstAired: Long?
)

/**
 * DAO exposing focused show-level lookups.
 */
@Dao
interface ShowQueriesDao {
    /**
     * Returns the show name for one id, or null when missing.
     */
    @Query("SELECT name FROM shows WHERE _id = :showId LIMIT 1")
    suspend fun getShowNameById(showId: Int): String?

    /**
     * Returns a show details projection for one id, or null when missing.
     */
    @Query(
        "SELECT name AS name, starred AS starred, archived AS archived, poster_path AS posterPath, " +
            "banner_path AS bannerPath, overview AS overview, first_aired AS firstAired " +
            "FROM shows WHERE _id = :showId LIMIT 1"
    )
    suspend fun getShowDetailsById(showId: Int): ShowDetailsRow?

    @Query(
        "SELECT name AS name, starred AS starred, archived AS archived, poster_path AS posterPath, " +
            "banner_path AS bannerPath, overview AS overview, first_aired AS firstAired " +
            "FROM shows WHERE _id = :showId LIMIT 1"
    )
    fun observeShowDetailsById(showId: Int): Flow<ShowDetailsRow?>
}
