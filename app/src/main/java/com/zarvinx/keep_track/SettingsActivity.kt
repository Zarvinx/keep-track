/*
 * Copyright (C) 2014 Jamie Nicol <jamie@thenicols.net>
 * Copyright (C) 2026 Zarvinx (Kotlin/Compose conversion)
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

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Surface
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.zarvinx.keep_track.services.AsyncTask
import com.zarvinx.keep_track.services.RefreshAllShowsTask

private object SettingsRefreshScheduler {
    private const val LANGUAGE_REFRESH_DEBOUNCE_MS = 5_000L
    private val languageRefreshHandler = Handler(Looper.getMainLooper())
    private var pendingLanguageRefresh: Runnable? = null

    fun scheduleLanguageRefresh() {
        pendingLanguageRefresh?.let(languageRefreshHandler::removeCallbacks)
        pendingLanguageRefresh = Runnable {
            AsyncTask().executeAsync(RefreshAllShowsTask())
            pendingLanguageRefresh = null
        }.also {
            languageRefreshHandler.postDelayed(it, LANGUAGE_REFRESH_DEBOUNCE_MS)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onBackupSettings: () -> Unit,
    onAppearance: () -> Unit,
    onAbout: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }

    val languageEntries = stringArrayResource(R.array.language_entries)
    val languageValues = stringArrayResource(R.array.language_values)
    val periodEntries = stringArrayResource(R.array.auto_refresh_period_entries)
    val periodValues = stringArrayResource(R.array.auto_refresh_period_values)

    var selectedLanguage by remember { mutableStateOf(prefs.getString("pref_language", "en") ?: "en") }
    var autoRefreshEnabled by remember { mutableStateOf(prefs.getBoolean("pref_auto_refresh_enabled", false)) }
    var autoRefreshPeriod by remember { mutableStateOf(prefs.getString("pref_auto_refresh_period", "168") ?: "168") }
    var autoRefreshWifiOnly by remember { mutableStateOf(prefs.getBoolean("pref_auto_refresh_wifi_only", true)) }

    var showLanguageDialog by remember { mutableStateOf(false) }
    var showPeriodDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.menu_settings)) },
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
            SettingsGroup(stringResource(R.string.pref_interface_category)) {
                SettingsListItem(
                    title = stringResource(R.string.pref_language_title),
                    summary = selectedLanguage.labelFor(languageEntries, languageValues),
                    onClick = { showLanguageDialog = true }
                )

                SettingsListItem(
                    title = stringResource(R.string.appearance),
                    summary = stringResource(R.string.appearance_summary),
                    onClick = onAppearance
                )
            }

            SettingsGroup(stringResource(R.string.pref_auto_refresh_category)) {
                SettingsSwitchItem(
                    title = stringResource(R.string.pref_auto_refresh_enabled_title),
                    summary = null,
                    checked = autoRefreshEnabled,
                    onCheckedChange = {
                        autoRefreshEnabled = it
                        prefs.edit().putBoolean("pref_auto_refresh_enabled", it).apply()
                    }
                )

                SettingsListItem(
                    title = stringResource(R.string.pref_auto_refresh_period_title),
                    summary = autoRefreshPeriod.labelFor(periodEntries, periodValues),
                    enabled = autoRefreshEnabled,
                    onClick = { showPeriodDialog = true }
                )

                SettingsSwitchItem(
                    title = stringResource(R.string.pref_auto_refresh_wifi_only_title),
                    summary = null,
                    checked = autoRefreshWifiOnly,
                    enabled = autoRefreshEnabled,
                    onCheckedChange = {
                        autoRefreshWifiOnly = it
                        prefs.edit().putBoolean("pref_auto_refresh_wifi_only", it).apply()
                    }
                )
            }

            SettingsGroup(stringResource(R.string.pref_data_category)) {
                SettingsListItem(
                    title = stringResource(R.string.pref_backup_restore_title),
                    summary = stringResource(R.string.pref_backup_restore_summary),
                    onClick = onBackupSettings
                )

                SettingsListItem(
                    title = stringResource(R.string.menu_about),
                    summary = stringResource(R.string.about_description),
                    onClick = onAbout
                )
            }
        }
    }

    if (showLanguageDialog) {
        SelectionDialog(
            title = stringResource(R.string.pref_language_title),
            options = languageEntries.zip(languageValues),
            selectedValue = selectedLanguage,
            onSelect = {
                val languageChanged = selectedLanguage != it
                selectedLanguage = it
                prefs.edit().putString("pref_language", it).apply()
                if (languageChanged) {
                    SettingsRefreshScheduler.scheduleLanguageRefresh()
                }
            },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showPeriodDialog) {
        SelectionDialog(
            title = stringResource(R.string.pref_auto_refresh_period_title),
            options = periodEntries.zip(periodValues),
            selectedValue = autoRefreshPeriod,
            onSelect = {
                autoRefreshPeriod = it
                prefs.edit().putString("pref_auto_refresh_period", it).apply()
            },
            onDismiss = { showPeriodDialog = false }
        )
    }
}

@Composable
fun SelectionDialog(
    title: String,
    options: List<Pair<String, String>>,
    selectedValue: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                items(options) { (label, value) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .selectable(selectedValue == value, role = Role.RadioButton) {
                                onSelect(value)
                                onDismiss()
                            }
                            .padding(horizontal = 8.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedValue == value,
                            onClick = null
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun String.labelFor(entries: Array<String>, values: Array<String>): String {
    val index = values.indexOf(this)
    return if (index in entries.indices) entries[index] else entries.firstOrNull() ?: this
}

@Composable
internal fun SettingsGroup(title: String, content: @Composable () -> Unit) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 12.dp, top = 14.dp, bottom = 8.dp).semantics { heading() }
    )
    Column(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        content()
    }
}

@Composable
private fun SettingsRow(
    title: String,
    summary: String?,
    enabled: Boolean,
    action: Modifier,
    trailing: @Composable () -> Unit
) {
    Surface(shape = RoundedCornerShape(5.dp), color = MaterialTheme.colorScheme.surfaceContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(action)
                .heightIn(min = 60.dp)
                .padding(horizontal = 16.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).alpha(if (enabled) 1f else 0.5f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (summary != null) {
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            trailing()
        }
    }
}

@Composable
internal fun SettingsListItem(
    title: String,
    summary: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    SettingsRow(title, summary, enabled, Modifier.clickable(enabled = enabled, onClick = onClick)) {
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 0.8f else 0.4f)
        )
    }
}

@Composable
internal fun SettingsSwitchItem(
    title: String,
    summary: String?,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit
) {
    val action = Modifier.toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    SettingsRow(title, summary, enabled, action) {
        Switch(checked = checked, enabled = enabled, onCheckedChange = null)
    }
}
