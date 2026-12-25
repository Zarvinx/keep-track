package com.zarvinx.keep_track

import android.content.Context
import androidx.preference.PreferenceManager
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.zarvinx.keep_track.services.BackupTask
import com.zarvinx.keep_track.services.RefreshAllShowsTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RefreshWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
        if (!RefreshAllShowsTask().call()) return@withContext Result.failure()
        prefs.edit().putLong(LibrarySchedule.LAST_REFRESH, System.currentTimeMillis()).apply()
        Result.success()
    }
}

class BackupWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(applicationContext)
        val task = BackupTask(
            destinationFileName = FileUtilities.get_suggested_filename(),
            showToast = false,
            maxBackupCount = prefs.getInt(AutoBackupHelper.KEY_PREF_AUTO_BACKUP_RETENTION, 10)
        )
        if (!task.call()) return@withContext Result.failure()
        prefs.edit().putLong(LibrarySchedule.LAST_BACKUP, System.currentTimeMillis()).apply()
        Result.success()
    }
}
