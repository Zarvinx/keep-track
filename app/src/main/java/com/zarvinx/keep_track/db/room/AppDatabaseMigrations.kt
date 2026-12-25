package com.zarvinx.keep_track.db.room

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

object AppDatabaseMigrations {
    val MIGRATION_14_15 = object : Migration(14, 15) {
        override suspend fun migrate(connection: SQLiteConnection) {
            connection.execSQL(
                "CREATE TABLE IF NOT EXISTS seasons (" +
                    "show_id INTEGER NOT NULL, " +
                    "season_number INTEGER NOT NULL, " +
                    "name TEXT, " +
                    "PRIMARY KEY(show_id, season_number))"
            )
        }
    }

    val ALL = arrayOf(MIGRATION_14_15)
}
