package com.zarvinx.keep_track.db.room

import android.content.Context
import androidx.room3.withWriteTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Encapsulates show-level mutation writes (star/archive/delete).
 */
@Singleton
class ShowMutationsWriter @Inject constructor(
    @ApplicationContext context: Context
) {
    private val roomDb: AppDatabase = AppDatabase.getInstance(context.applicationContext)
    private val dao: ShowMutationsDao = roomDb.showMutationsDao()

    /**
     * Updates the starred flag for one show.
     */
    suspend fun setStarred(showId: Int, starred: Boolean) {
        dao.updateStarred(ShowStarredUpdate(showId, if (starred) 1 else 0))
    }

    /**
     * Updates the archived flag for one show.
     */
    suspend fun setArchived(showId: Int, archived: Boolean) {
        dao.updateArchived(ShowArchivedUpdate(showId, if (archived) 1 else 0))
    }

    /**
     * Deletes a show, its season names and its episodes in one transaction.
     *
     * @return number of episode rows removed.
     */
    suspend fun deleteShow(showId: Int): Int {
        return roomDb.withWriteTransaction {
            val episodes = dao.deleteEpisodesByShowId(showId)
            dao.deleteSeasonsByShowId(showId)
            dao.deleteShowById(ShowDeleteRef(showId))
            episodes
        }
    }
}
