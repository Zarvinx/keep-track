package com.zarvinx.keep_track.db.room

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query

@Dao
interface BackupDao {
    @Query("SELECT * FROM seasons")
    suspend fun getAllSeasons(): List<SeasonEntity>

    @Query("DELETE FROM seasons")
    suspend fun deleteAllSeasons()

    @Insert
    suspend fun insertSeason(season: SeasonEntity)

    @Query("SELECT * FROM shows")
    suspend fun getAllShows(): List<ShowEntity>

    @Query("SELECT * FROM episodes")
    suspend fun getAllEpisodes(): List<EpisodeEntity>

    @Query("DELETE FROM episodes")
    suspend fun deleteAllEpisodes()

    @Query("DELETE FROM shows")
    suspend fun deleteAllShows()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertShow(show: ShowEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEpisode(episode: EpisodeEntity)
}
