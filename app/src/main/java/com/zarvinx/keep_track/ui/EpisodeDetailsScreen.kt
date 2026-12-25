/*
 * Copyright (C) 2012-2015 Jamie Nicol <jamie@thenicols.net>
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

package com.zarvinx.keep_track.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zarvinx.keep_track.R
import java.text.DateFormat
import java.util.Date

@Composable
fun EpisodeDetailsScreen(
    episode: Episode,
    onWatchedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val feedback = rememberActionFeedback()
    val airDate = episode.firstAired?.let { Date(it * 1000) }
    val season = if (episode.seasonNumber == 0) stringResource(R.string.season_name_specials)
        else stringResource(R.string.season_name, episode.seasonNumber)
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)
    ) {
        Text(
            text = season + "  ·  " + stringResource(R.string.episode_label, episode.episodeNumber),
            style = MaterialTheme.typography.labelLarge,
            color = colors.primary
        )
        Text(
            text = episode.name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp)
        )
        if (airDate != null) {
            Text(
                text = DateFormat.getDateInstance(DateFormat.LONG).format(airDate),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
            if (airDate.time <= System.currentTimeMillis()) {
                val background = animateColorAsState(
                    if (episode.watched) colors.primary.copy(alpha = 0.14f) else colors.surfaceContainerHigh,
                    label = "Watched background"
                )
                Surface(
                    modifier = Modifier.padding(top = 20.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = background.value
                ) {
                    Row(
                        Modifier.toggleable(episode.watched, role = Role.Checkbox) {
                            feedback.perform { onWatchedChange(it) }
                        }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            stringResource(R.string.watched_check_box),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            if (episode.watched) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = null,
                            modifier = feedback.iconModifier,
                            tint = if (episode.watched) colors.primary else colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
        episode.overview?.trim()?.takeIf { it.isNotEmpty() }?.let { overview ->
            Text(
                text = stringResource(R.string.episode_synopsis),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 28.dp, bottom = 8.dp)
            )
            Text(text = overview, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
