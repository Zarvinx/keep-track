package com.zarvinx.keep_track

internal object AutoBackupHelper {
    const val KEY_PREF_AUTO_BACKUP_ENABLED = "pref_auto_backup_enabled"
    const val KEY_PREF_AUTO_BACKUP_PERIOD = "pref_auto_backup_period"
    const val KEY_PREF_AUTO_BACKUP_RETENTION = "pref_auto_backup_retention"

    const val PERIOD_DAILY = "daily"
    const val PERIOD_WEEKLY = "weekly"
    const val PERIOD_MONTHLY = "monthly"
}
