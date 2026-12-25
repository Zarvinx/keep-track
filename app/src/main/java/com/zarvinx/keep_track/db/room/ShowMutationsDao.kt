package com.zarvinx.keep_track.db.room

import androidx.room3.Dao
import androidx.room3.ColumnInfo
import androidx.room3.Delete
import androidx.room3.Query
import androidx.room3.Update

data class ShowStarredUpdate(
    @ColumnInfo(name = "_id")
    val id: Int,
    @ColumnInfo(name = "starred")
    val starred: Int
)

data class ShowArchivedUpdate(
    @ColumnInfo(name = "_id")
    val id: Int,
    @ColumnInfo(name = "archived")
    val archived: Int
)

data class ShowDeleteRef(
    @ColumnInfo(name = "_id")
    val id: Int
)

/**
 * DAO for show mutation statements used by writer classes.
 */
@Dao
interface ShowMutationsDao {
    /**
     * Sets the starred flag for one show.
     *
     * @return number of updated rows.
     */
    @Update(entity = ShowEntity::class)
    suspend fun updateStarred(update: ShowStarredUpdate): Int

    /**
     * Sets the archived flag for one show.
     *
     * @return number of updated rows.
     */
    @Update(entity = ShowEntity::class)
    suspend fun updateArchived(update: ShowArchivedUpdate): Int

    /**
     * Deletes all episodes for a show.
     *
     * @return number of deleted episode rows.
     */
    @Query("DELETE FROM episodes WHERE show_id = :showId")
    suspend fun deleteEpisodesByShowId(showId: Int): Int

    @Query("DELETE FROM seasons WHERE show_id = :showId")
    suspend fun deleteSeasonsByShowId(showId: Int)

    /**
     * Deletes one show row by id.
     *
     * @return number of deleted show rows.
     */
    @Delete(entity = ShowEntity::class)
    suspend fun deleteShowById(show: ShowDeleteRef): Int
}
