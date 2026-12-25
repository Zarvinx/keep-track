/*
 * Copyright (C) 2014 Jamie Nicol <jamie@thenicols.net>
 * Copyright (C) 2026 Zarvinx (Kotlin conversion)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.zarvinx.keep_track

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

internal object LibrarySchedule : SharedPreferences.OnSharedPreferenceChangeListener {
    const val REFRESH = "library-refresh"
    const val BACKUP = "library-backup"
    const val LAST_REFRESH = "last_auto_refresh_time"
    const val LAST_BACKUP = "last_auto_backup_time"
    private const val ENABLED = "pref_auto_refresh_enabled"
    private const val PERIOD = "pref_auto_refresh_period"
    private const val UNMETERED = "pref_auto_refresh_wifi_only"
    private lateinit var manager: WorkManager

    fun start(context: Context) {
        manager = WorkManager.getInstance(context)
        val prefs = PreferenceManager.getDefaultSharedPreferences(context)
        prefs.registerOnSharedPreferenceChangeListener(this)
        // Opening the app must never postpone an existing job.
        schedule(REFRESH, refreshRequest(prefs), ExistingPeriodicWorkPolicy.KEEP)
        schedule(BACKUP, backupRequest(prefs), ExistingPeriodicWorkPolicy.KEEP)
    }

    override fun onSharedPreferenceChanged(prefs: SharedPreferences, key: String?) {
        when (key) {
            ENABLED, PERIOD, UNMETERED -> schedule(REFRESH, refreshRequest(prefs))
            AutoBackupHelper.KEY_PREF_AUTO_BACKUP_ENABLED,
            AutoBackupHelper.KEY_PREF_AUTO_BACKUP_PERIOD,
            FileUtilities.KEY_PREF_BACKUP_DIR_URI -> schedule(BACKUP, backupRequest(prefs))
        }
    }

    private fun schedule(
        name: String,
        request: PeriodicWorkRequest?,
        policy: ExistingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.UPDATE
    ) {
        if (request == null) manager.cancelUniqueWork(name)
        else manager.enqueueUniquePeriodicWork(name, policy, request)
    }

    fun refreshRequest(prefs: SharedPreferences): PeriodicWorkRequest? {
        if (!prefs.getBoolean(ENABLED, false)) return null
        val hours = prefs.getString(PERIOD, "168")?.toLongOrNull() ?: return null
        if (hours <= 0) return null
        val interval = TimeUnit.HOURS.toMillis(hours)
        val network = if (prefs.getBoolean(UNMETERED, true)) NetworkType.UNMETERED else NetworkType.CONNECTED
        return PeriodicWorkRequestBuilder<RefreshWorker>(interval, TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(network).build())
            .setInitialDelay(delay(prefs, LAST_REFRESH, interval), TimeUnit.MILLISECONDS)
            .build()
    }

    fun backupRequest(prefs: SharedPreferences): PeriodicWorkRequest? {
        if (!prefs.getBoolean(AutoBackupHelper.KEY_PREF_AUTO_BACKUP_ENABLED, false) ||
            prefs.getString(FileUtilities.KEY_PREF_BACKUP_DIR_URI, null).isNullOrBlank()
        ) return null
        val days = when (prefs.getString(AutoBackupHelper.KEY_PREF_AUTO_BACKUP_PERIOD, null)) {
            AutoBackupHelper.PERIOD_DAILY -> 1L
            AutoBackupHelper.PERIOD_MONTHLY -> 30L
            else -> 7L
        }
        val interval = TimeUnit.DAYS.toMillis(days)
        return PeriodicWorkRequestBuilder<BackupWorker>(interval, TimeUnit.MILLISECONDS)
            .setInitialDelay(delay(prefs, LAST_BACKUP, interval), TimeUnit.MILLISECONDS)
            .build()
    }

    private fun delay(prefs: SharedPreferences, key: String, interval: Long): Long {
        val last = prefs.getLong(key, 0)
        if (last == 0L) return interval
        val elapsed = (System.currentTimeMillis() - last).coerceIn(0L, interval)
        return interval - elapsed
    }
}
