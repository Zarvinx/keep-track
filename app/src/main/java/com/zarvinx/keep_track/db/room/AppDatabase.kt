package com.zarvinx.keep_track.db.room

import android.content.Context
import androidx.room3.Database
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.AndroidSQLiteDriver
import androidx.sqlite.execSQL

@Database(
    entities = [EpisodeEntity::class, ShowEntity::class, SeasonEntity::class],
    version = 15,
    exportSchema = true
)
/**
 * App-wide Room database entrypoint.
 *
 * This singleton opens the app's existing SQLite database file through Room.
 */
abstract class AppDatabase : RoomDatabase() {
    /**
     * DAO for watch-state update statements.
     */
    abstract fun episodesDao(): EpisodesRoomDao

    /**
     * DAO for add-show insert and duplicate-lookup statements.
     */
    abstract fun addShowDao(): AddShowRoomDao

    /**
     * DAO for bulk refresh reconciliation statements.
     */
    abstract fun refreshShowDao(): RefreshShowRoomDao

    /**
     * DAO for show mutation statements.
     */
    abstract fun showMutationsDao(): ShowMutationsDao

    /**
     * DAO for focused show detail lookups.
     */
    abstract fun showQueriesDao(): ShowQueriesDao

    /**
     * DAO for read models used by list/detail view models.
     */
    abstract fun appReadDao(): AppReadDao

    /**
     * DAO for backup and restore operations.
     */
    abstract fun backupDao(): BackupDao

    companion object {
        // Older versions deleted shows without their season names. SQLite may reuse those IDs.
        private val removeOrphanSeasons = object : Callback() {
            override suspend fun onOpen(connection: SQLiteConnection) {
                connection.execSQL("DELETE FROM seasons WHERE show_id NOT IN (SELECT _id FROM shows)")
            }
        }

        @Volatile
        private var instance: AppDatabase? = null

        /**
         * Returns a singleton Room database instance bound to the app DB file.
         */
        fun getInstance(context: Context): AppDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    AppDatabaseFile.resolveDbName()
                )
                    .setDriver(AndroidSQLiteDriver())
                    .addCallback(removeOrphanSeasons)
                    .addMigrations(*AppDatabaseMigrations.ALL)
                    .build()
                    .also { instance = it }
            }
        }

        /**
         * Closes and clears the singleton so restore operations can safely replace DB files.
         */
        fun closeInstance() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }
    }
}
