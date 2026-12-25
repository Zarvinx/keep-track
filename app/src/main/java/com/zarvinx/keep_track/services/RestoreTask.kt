package com.zarvinx.keep_track.services

import android.content.Context
import android.net.Uri
import android.util.Log
import com.zarvinx.keep_track.JsonBackup
import com.zarvinx.keep_track.KeepTrackApplication
import java.io.IOException

class RestoreTask(private val backupUriString: String) : BackgroundTask<Void?> {
    private val context: Context = KeepTrackApplication.instance.applicationContext

    override suspend fun call(): Void? {
        val backupUri = Uri.parse(backupUriString)

        context.contentResolver.openInputStream(backupUri)?.use { inputStream ->
            val json = inputStream.bufferedReader(Charsets.UTF_8).readText()
            JsonBackup.importFromJson(context, json)
        } ?: throw IOException("Cannot open backup")
        Log.i(TAG, "Library restored successfully.")
        return null
    }

    companion object {
        private val TAG = RestoreTask::class.java.name
    }
}
