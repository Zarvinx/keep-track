package com.zarvinx.keep_track

import android.content.Context
import com.zarvinx.keep_track.services.AsyncTask
import com.zarvinx.keep_track.services.BackupTask
import com.zarvinx.keep_track.services.RestoreTask

/**
 * Coordinates manual backup and restore actions from settings UI.
 */
class BackupRestoreCoordinator(
    private val context: Context,
    private val showLegacyRestoreDialog: () -> Unit
) {
    /**
     * Starts an immediate backup task using configured retention.
     */
    fun backUp() {
        val retention = androidx.preference.PreferenceManager
            .getDefaultSharedPreferences(context)
            .getInt(AutoBackupHelper.KEY_PREF_AUTO_BACKUP_RETENTION, 10)
            .coerceIn(1, 100)

        val filename = FileUtilities.get_suggested_filename()
        AsyncTask().executeAsync(
            BackupTask(filename, maxBackupCount = retention),
            onSuccess = { success ->
                if (success) AppMessages.show(R.string.back_up_success_message, filename)
                else AppMessages.show(R.string.back_up_error_message, error = true)
            },
            onError = { AppMessages.show(R.string.back_up_error_message, error = true) }
        )
    }

    /**
     * Requests UI to show backup selection before restore.
     */
    fun restore() {
        showLegacyRestoreDialog()
    }

    /**
     * Starts restore task for a user-selected backup file path.
     */
    fun onBackupSelected(backupFilename: String) {
        AsyncTask().executeAsync(
            RestoreTask(backupFilename),
            onSuccess = { AppMessages.show(R.string.restore_success_message) },
            onError = { AppMessages.show(R.string.restore_error_message, error = true) }
        )
    }
}
