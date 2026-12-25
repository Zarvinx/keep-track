package com.zarvinx.keep_track

import android.content.Context
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = KeepTrackApplication::class)
class LibraryScheduleTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private val prefs get() = PreferenceManager.getDefaultSharedPreferences(context)

    @Before
    fun setup() {
        val config = Configuration.Builder().setExecutor(SynchronousExecutor()).build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        LibrarySchedule.start(context)
    }

    @After
    fun tearDown() {
        WorkManagerTestInitHelper.closeWorkDatabase()
    }

    private fun active(name: String) = WorkManager.getInstance(context)
        .getWorkInfosForUniqueWork(name).get(5, TimeUnit.SECONDS).filterNot { it.state.isFinished }

    @Test
    fun refreshUpdatesNetworkAndPeriodWithoutDuplicatingOrRestarting() {
        assertTrue(active(LibrarySchedule.REFRESH).isEmpty())
        prefs.edit().putBoolean("pref_auto_refresh_enabled", true).apply()
        val initial = active(LibrarySchedule.REFRESH).single()
        assertEquals(NetworkType.UNMETERED, initial.constraints.requiredNetworkType)
        assertEquals(TimeUnit.DAYS.toMillis(7), initial.initialDelayMillis)
        LibrarySchedule.start(context)
        assertEquals(initial.id, active(LibrarySchedule.REFRESH).single().id)

        prefs.edit().putString("pref_auto_refresh_period", "84")
            .putBoolean("pref_auto_refresh_wifi_only", false).apply()
        val changed = active(LibrarySchedule.REFRESH).single()
        assertEquals(NetworkType.CONNECTED, changed.constraints.requiredNetworkType)
        assertEquals(TimeUnit.HOURS.toMillis(84), changed.periodicityInfo?.repeatIntervalMillis)
        prefs.edit().putBoolean("pref_auto_refresh_enabled", false).apply()
        assertTrue(active(LibrarySchedule.REFRESH).isEmpty())
    }

    @Test
    fun backupRequiresFolderAndHonorsPreviousRunAndFrequency() {
        prefs.edit().putBoolean(AutoBackupHelper.KEY_PREF_AUTO_BACKUP_ENABLED, true)
            .putLong(LibrarySchedule.LAST_BACKUP, System.currentTimeMillis() - TimeUnit.DAYS.toMillis(2))
            .apply()
        assertTrue(active(LibrarySchedule.BACKUP).isEmpty())
        prefs.edit().putString(FileUtilities.KEY_PREF_BACKUP_DIR_URI, "content://test/tree/library").apply()
        val weekly = active(LibrarySchedule.BACKUP).single()
        assertEquals(NetworkType.NOT_REQUIRED, weekly.constraints.requiredNetworkType)
        assertTrue(weekly.initialDelayMillis in TimeUnit.HOURS.toMillis(119)..TimeUnit.HOURS.toMillis(120))
        prefs.edit().putString(AutoBackupHelper.KEY_PREF_AUTO_BACKUP_PERIOD, "monthly").apply()
        assertEquals(TimeUnit.DAYS.toMillis(30), active(LibrarySchedule.BACKUP).single().periodicityInfo?.repeatIntervalMillis)
        prefs.edit().remove(FileUtilities.KEY_PREF_BACKUP_DIR_URI).apply()
        assertTrue(active(LibrarySchedule.BACKUP).isEmpty())
    }

    @Test
    fun backgroundRefreshCanReadLanguageBeforeAnyActivityOpens() {
        prefs.edit().putString("pref_language", "bg").apply()
        assertEquals("bg", Preferences.getSharedPreferences().getString("pref_language", "en"))
    }

    @Test
    fun missingFolderDoesNotRecordASuccessfulBackup() = runBlocking {
        val result = TestListenableWorkerBuilder<BackupWorker>(context).build().doWork()
        assertEquals(ListenableWorker.Result.failure(), result)
        assertFalse(prefs.contains(LibrarySchedule.LAST_BACKUP))
    }

    @Test
    fun retentionRecognizesGeneratedNamesAndLeavesOtherFilesAlone() {
        assertTrue(FileUtilities.isManagedBackup("keep_track_2026-01-02_1234.json"))
        assertTrue(FileUtilities.isManagedBackup("keep_track_2026-01-02_1234 (1).json"))
        assertFalse(FileUtilities.isManagedBackup("budget.json"))
        assertFalse(FileUtilities.isManagedBackup("keep_track_notes.json"))
        assertFalse(FileUtilities.isManagedBackup(null))
    }
}
