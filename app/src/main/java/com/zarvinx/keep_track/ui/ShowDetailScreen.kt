/*
 * Copyright (C) 2013 Jamie Nicol <jamie@thenicols.net>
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

import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import java.text.DateFormat
import java.util.Date
import com.zarvinx.keep_track.AppMessages
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.zarvinx.keep_track.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShowDetailScreen(
    showId: Int,
    onNavigateBack: () -> Unit,
    onSeasonSelected: (Int) -> Unit
) {
    val viewModel: ShowViewModel = hiltViewModel()
    LaunchedEffect(showId) {
        viewModel.initialize(showId)
    }
    LaunchedEffect(viewModel) {
        viewModel.uiEvents.collect { event ->
            when (event) {
                is ShowUiEvent.Error -> {
                    AppMessages.show(event.messageResId, error = true)
                }
            }
        }
    }
    
    val showDetails by viewModel.showDetails.collectAsState()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showMenu by remember { mutableStateOf(false) }
    
    val star = rememberActionFeedback()
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.content_desc_back))
                    }
                },
                actions = {
                    // Star toggle
                    IconButton(onClick = { star.perform { viewModel.toggleStarred() } }) {
                        Icon(
                            modifier = star.iconModifier,
                            imageVector = if (showDetails?.starred == true) {
                                Icons.Filled.Star
                            } else {
                                Icons.Default.StarBorder
                            },
                            contentDescription = if (showDetails?.starred == true) {
                                stringResource(R.string.menu_unstar_show)
                            } else {
                                stringResource(R.string.menu_star_show)
                            },
                            tint = if (showDetails?.starred == true) Color(0xFFFFD700) else LocalContentColor.current
                        )
                    }
                    
                    // Archive toggle
                    IconButton(onClick = { viewModel.toggleArchived() }) {
                        Icon(
                            painter = if (showDetails?.archived == true) {
                                painterResource(R.drawable.ic_show_archived)
                            } else {
                                painterResource(R.drawable.ic_show_unarchived)
                            },
                            contentDescription = if (showDetails?.archived == true) {
                                stringResource(R.string.menu_unarchive_show)
                            } else {
                                stringResource(R.string.menu_archive_show)
                            }
                        )
                    }
                    
                    // More menu
                    IconButton(onClick = { showMenu = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.content_desc_more))
                    }
                    
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_refresh_show)) },
                            onClick = {
                                showMenu = false
                                viewModel.refreshShow()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_mark_show_watched)) },
                            onClick = {
                                showMenu = false
                                viewModel.markShowWatched(true)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_mark_show_not_watched)) },
                            onClick = {
                                showMenu = false
                                viewModel.markShowWatched(false)
                            }
                        )
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.menu_delete_show)) },
                            onClick = {
                                showMenu = false
                                viewModel.deleteShow()
                                onNavigateBack()
                            }
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            showDetails?.let { ShowHeader(it) }

            ShowTabs(selectedTab) { selectedTab = it }

            // Tab content
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                when (selectedTab) {
                    0 -> ShowOverviewScreen(showDetails?.overview)
                    1 -> SeasonsListTab(showId, onSeasonSelected)
                    2 -> NextEpisodeTab(showId)
                }
            }
        }
    }
}

@Composable
private fun ShowHeader(show: ShowDetails) {
    val colors = MaterialTheme.colorScheme
    val art = show.bannerPath?.takeIf { it.isNotBlank() } ?: show.posterPath?.takeIf { it.isNotBlank() }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = maxHeight < 360.dp
        if (!compact && art != null) {
            Box(Modifier.fillMaxWidth().height(minOf(228.dp, maxHeight * 0.34f))) {
                AsyncImage(
                    model = "https://image.tmdb.org/t/p/w500/$art",
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    error = painterResource(R.drawable.blank_show_banner)
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to colors.background.copy(alpha = 0.12f),
                            0.22f to Color.Transparent,
                            0.64f to colors.background.copy(alpha = 0.92f),
                            1f to colors.background
                        )
                    )
                )
            }
        }
        Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 20.dp, vertical = 10.dp)) {
            Text(
                text = show.name,
                style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                maxLines = if (compact) 1 else 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!compact) show.firstAired?.let {
                Text(
                    text = stringResource(R.string.first_aired, DateFormat.getDateInstance().format(Date(it * 1000))),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ShowTabs(selected: Int, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainer
    ) {
        Row(
            modifier = Modifier.selectableGroup().padding(4.dp).height(IntrinsicSize.Min)
        ) {
            listOf(R.string.show_tab_overview, R.string.show_tab_episodes, R.string.show_tab_next)
                .forEachIndexed { index, label ->
                    val active = selected == index
                    Surface(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) colors.primary else Color.Transparent
                    ) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .selectable(active, role = Role.Tab, onClick = { onSelect(index) })
                                .padding(horizontal = 4.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(label),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) colors.onPrimary else colors.onSurfaceVariant
                            )
                        }
                    }
                }
        }
    }
}

@Composable
fun SeasonsListTab(showId: Int, onSeasonSelected: (Int) -> Unit) {
    SeasonsListScreen(
        showId = showId,
        onSeasonClick = onSeasonSelected
    )
}

@Composable
fun NextEpisodeTab(showId: Int) {
    NextEpisodeScreen(
        showId = showId
    )
}
