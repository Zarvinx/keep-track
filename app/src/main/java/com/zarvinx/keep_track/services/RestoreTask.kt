package com.zarvinx.keep_track.services

import android.content.Context
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.zarvinx.keep_track.JsonBackup
import com.zarvinx.keep_track.KeepTrackApplication
import com.zarvinx.keep_track.R
import java.io.IOException

class RestoreTask(private val backupUriString: String) : BackgroundTask<Void?> {
    private val context: Context = KeepTrackApplication.instance.applicationContext

    override suspend fun call(): Void? {
        val backupUri = Uri.parse(backupUriString)

        try {
            context.contentResolver.openInputStream(backupUri)?.use { inputStream ->
                val json = inputStream.bufferedReader(Charsets.UTF_8).readText()
                JsonBackup.importFromJson(context, json)
            } ?: throw IOException("Cannot open backup")

            ContextCompat.getMainExecutor(context).execute {
                Toast.makeText(
                    context,
                    context.getString(R.string.restore_success_message),
                    Toast.LENGTH_LONG
                ).show()
            }

            Log.i(TAG, "Library restored successfully.")
        } catch (e: Exception) {
            if (e is kotlinx.coroutines.CancellationException) throw e
            Log.e(TAG, "Error restoring library", e)
            ContextCompat.getMainExecutor(context).execute {
                Toast.makeText(context, R.string.restore_error_message, Toast.LENGTH_LONG).show()
            }
        }

        return null
    }

    companion object {
        private val TAG = RestoreTask::class.java.name
    }
}
