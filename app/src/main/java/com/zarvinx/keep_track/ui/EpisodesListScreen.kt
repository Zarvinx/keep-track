/*
 * Copyright (C) 2012-2014 Jamie Nicol <jamie@thenicols.net>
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

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.zarvinx.keep_track.R
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import java.text.DateFormat
import java.util.Date

@Composable
fun EpisodesListScreen(
    showId: Int,
    seasonNumber: Int,
    onEpisodeClick: (Int) -> Unit
) {
    val viewModel: EpisodesViewModel = hiltViewModel()
    LaunchedEffect(showId, seasonNumber) {
        viewModel.initialize(showId, seasonNumber)
    }
    
    val episodes by viewModel.episodes.collectAsState()
    
    if (episodes.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "No episodes found",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(
                items = episodes,
                key = { it.id },
                contentType = { "episode_item" }
            ) { episode ->
                EpisodeListItem(
                    episode = episode,
                    seasonNumber = seasonNumber,
                    onClick = { onEpisodeClick(episode.id) },
                    onWatchedChange = { watched ->
                        viewModel.toggleEpisodeWatched(episode.id, watched)
                    }
                )
            }
        }
    }
}

@Composable
fun EpisodeListItem(
    episode: Episode,
    seasonNumber: Int,
    onClick: () -> Unit,
    onWatchedChange: (Boolean) -> Unit
) {
    val now = Date()
    
    val isWatchable = episode.firstAired?.let { Date(it * 1000).before(now) || Date(it * 1000) == now } ?: false
    
    val textColor = if (!isWatchable) {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // Episode name
                Text(
                    text = if (seasonNumber == 0) {
                        episode.name
                    } else {
                        "${episode.episodeNumber} - ${episode.name}"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor
                )
                
                // Air date
                episode.firstAired?.let { timestamp ->
                    val date = Date(timestamp * 1000)
                    val dateText = DateFormat.getDateInstance().format(date)
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodySmall,
                        color = textColor,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            
            if (isWatchable) {
                val feedback = rememberActionFeedback()
                IconToggleButton(
                    checked = episode.watched,
                    onCheckedChange = { feedback.perform { onWatchedChange(it) } }
                ) {
                    Icon(
                        modifier = feedback.iconModifier,
                        imageVector = if (episode.watched) Icons.Rounded.CheckCircle
                            else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = stringResource(R.string.watched_check_box),
                        tint = if (episode.watched) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
