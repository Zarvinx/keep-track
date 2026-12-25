package com.zarvinx.keep_track

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.preference.PreferenceManager

@Composable
fun BackupSettingsRoute(onNavigateBack: () -> Unit) {
    val context = LocalContext.current
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupDirDisplayName by remember { mutableStateOf(FileUtilities.get_backup_dir_display_name(context)) }

    val pickBackupDir = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri: Uri? ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
            PreferenceManager.getDefaultSharedPreferences(context)
                .edit()
                .putString(FileUtilities.KEY_PREF_BACKUP_DIR_URI, uri.toString())
                .apply()
            backupDirDisplayName = uri.lastPathSegment?.substringAfter(':')
        }
    }

    val backupRestoreCoordinator = remember(context) {
        BackupRestoreCoordinator(
            context = context,
            showLegacyRestoreDialog = { showBackupDialog = true }
        )
    }

    BackupSettingsScreen(
        onNavigateBack = onNavigateBack,
        onBackupNow = backupRestoreCoordinator::backUp,
        onRestore = backupRestoreCoordinator::restore,
        onChooseBackupFolder = { pickBackupDir.launch(null) },
        backupDirDisplayName = backupDirDisplayName
    )

    if (showBackupDialog) {
        SelectBackupDialog(
            onBackupSelected = { backupUriString ->
                showBackupDialog = false
                backupRestoreCoordinator.onBackupSelected(backupUriString)
            },
            onDismiss = { showBackupDialog = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupSettingsScreen(
    onNavigateBack: () -> Unit,
    onBackupNow: () -> Unit,
    onRestore: () -> Unit,
    onChooseBackupFolder: () -> Unit,
    backupDirDisplayName: String?
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    val scope = rememberCoroutineScope()
    val frequencyLabels = mapOf(
        AutoBackupHelper.PERIOD_DAILY to stringResource(R.string.pref_auto_backup_frequency_daily),
        AutoBackupHelper.PERIOD_WEEKLY to stringResource(R.string.pref_auto_backup_frequency_weekly),
        AutoBackupHelper.PERIOD_MONTHLY to stringResource(R.string.pref_auto_backup_frequency_monthly)
    )

    var autoBackupEnabled by remember {
        mutableStateOf(prefs.getBoolean(AutoBackupHelper.KEY_PREF_AUTO_BACKUP_ENABLED, false))
    }
    var autoBackupFrequency by remember {
        mutableStateOf(
            prefs.getString(
                AutoBackupHelper.KEY_PREF_AUTO_BACKUP_PERIOD,
                AutoBackupHelper.PERIOD_WEEKLY
            ) ?: AutoBackupHelper.PERIOD_WEEKLY
        )
    }
    var backupRetention by remember {
        mutableStateOf(prefs.getInt(AutoBackupHelper.KEY_PREF_AUTO_BACKUP_RETENTION, 10))
    }

    var showFrequencyDialog by remember { mutableStateOf(false) }
    var showRetentionDialog by remember { mutableStateOf(false) }

    val folderSummary = backupDirDisplayName
        ?: stringResource(R.string.pref_backup_folder_not_set)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.pref_backup_restore_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.content_desc_back))
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp)
        ) {
            SettingsGroup(stringResource(R.string.pref_backup_manual_category)) {
                SettingsListItem(
                    title = stringResource(R.string.pref_backup_location_title),
                    summary = folderSummary,
                    onClick = onChooseBackupFolder
                )
                SettingsListItem(
                    title = stringResource(R.string.pref_backup_now_title),
                    summary = stringResource(R.string.pref_backup_now_summary),
                    onClick = onBackupNow
                )
                SettingsListItem(
                    title = stringResource(R.string.menu_restore),
                    summary = stringResource(R.string.pref_restore_summary),
                    onClick = onRestore
                )
            }

            SettingsGroup(stringResource(R.string.pref_backup_auto_category)) {
                SettingsSwitchItem(
                    title = stringResource(R.string.pref_auto_backup_enabled_title),
                    summary = stringResource(R.string.pref_auto_backup_enabled_summary),
                    checked = autoBackupEnabled,
                    onCheckedChange = {
                        autoBackupEnabled = it
                        prefs.edit().putBoolean(AutoBackupHelper.KEY_PREF_AUTO_BACKUP_ENABLED, it).apply()
                    }
                )
                SettingsListItem(
                    title = stringResource(R.string.pref_auto_backup_frequency_title),
                    summary = frequencyLabels[autoBackupFrequency]
                        ?: frequencyLabels[AutoBackupHelper.PERIOD_WEEKLY].orEmpty(),
                    enabled = autoBackupEnabled,
                    onClick = { showFrequencyDialog = true }
                )
                SettingsListItem(
                    title = stringResource(R.string.pref_auto_backup_retention_title),
                    summary = stringResource(R.string.pref_auto_backup_retention_summary, backupRetention),
                    onClick = { showRetentionDialog = true }
                )
            }
        }
    }

    if (showFrequencyDialog) {
        SelectionDialog(
            title = stringResource(R.string.pref_auto_backup_frequency_title),
            options = listOf(
                stringResource(R.string.pref_auto_backup_frequency_daily) to AutoBackupHelper.PERIOD_DAILY,
                stringResource(R.string.pref_auto_backup_frequency_weekly) to AutoBackupHelper.PERIOD_WEEKLY,
                stringResource(R.string.pref_auto_backup_frequency_monthly) to AutoBackupHelper.PERIOD_MONTHLY
            ),
            selectedValue = autoBackupFrequency,
            onSelect = {
                autoBackupFrequency = it
                prefs.edit().putString(AutoBackupHelper.KEY_PREF_AUTO_BACKUP_PERIOD, it).apply()
            },
            onDismiss = { showFrequencyDialog = false }
        )
    }

    if (showRetentionDialog) {
        var retentionInput by remember(showRetentionDialog) { mutableStateOf(backupRetention.toString()) }
        AlertDialog(
            onDismissRequest = { showRetentionDialog = false },
            title = { Text(stringResource(R.string.pref_auto_backup_retention_title)) },
            text = {
                OutlinedTextField(
                    value = retentionInput,
                    onValueChange = { input ->
                        retentionInput = input.filter(Char::isDigit).take(3)
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    supportingText = { Text(stringResource(R.string.pref_auto_backup_retention_hint)) }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val retention = retentionInput.toIntOrNull()?.coerceIn(1, 100) ?: backupRetention
                        backupRetention = retention
                        prefs.edit().putInt(AutoBackupHelper.KEY_PREF_AUTO_BACKUP_RETENTION, retention).apply()
                        scope.launch(Dispatchers.IO) {
                            try {
                                FileUtilities.prune_old_backups(context, retention)
                            } catch (e: SecurityException) {
                                android.util.Log.w("BackupSettings", "Backup folder access revoked", e)
                            }
                        }
                        showRetentionDialog = false
                    }
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRetentionDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            }
        )
    }
}
