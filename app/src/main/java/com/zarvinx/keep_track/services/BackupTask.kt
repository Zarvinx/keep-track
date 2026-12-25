package com.zarvinx.keep_track.services

import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.documentfile.provider.DocumentFile
import com.zarvinx.keep_track.FileUtilities
import com.zarvinx.keep_track.JsonBackup
import com.zarvinx.keep_track.KeepTrackApplication
import com.zarvinx.keep_track.R
import java.io.IOException

class BackupTask(
    private val destinationFileName: String,
    private val showToast: Boolean = true,
    private val maxBackupCount: Int? = null
) : BackgroundTask<Boolean> {
    private val context: Context = KeepTrackApplication.instance.applicationContext

    override suspend fun call(): Boolean {
        val success = try {
            writeBackup()
            true
        } catch (e: IOException) {
            Log.e(TAG, "Cannot write backup", e)
            false
        } catch (e: SecurityException) {
            Log.e(TAG, "Backup folder access revoked", e)
            false
        }
        if (showToast) {
            ContextCompat.getMainExecutor(context).execute {
                val message = if (success) context.getString(R.string.back_up_success_message, destinationFileName)
                else context.getString(R.string.back_up_error_message)
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
        return success
    }

    private suspend fun writeBackup() {
        val dirUri = FileUtilities.get_backup_dir_uri(context) ?: throw IOException("No backup folder")
        val dir = DocumentFile.fromTreeUri(context, dirUri)
        if (dir == null || !dir.canWrite()) throw IOException("Cannot write to backup folder")

        val json = JsonBackup.exportToJson(context)
        val file = dir.createFile("application/json", destinationFileName)
            ?: throw IOException("Could not create backup")
        try {
            val stream = context.contentResolver.openOutputStream(file.uri)
                ?: throw IOException("Could not open backup")
            stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
        } catch (e: Exception) {
            try {
                file.delete()
            } catch (cleanup: RuntimeException) {
                e.addSuppressed(cleanup)
            }
            throw e
        }

        maxBackupCount?.let { FileUtilities.prune_old_backups(context, it, file.uri) }
    }

    companion object {
        private const val TAG = "BackupTask"
    }
}
