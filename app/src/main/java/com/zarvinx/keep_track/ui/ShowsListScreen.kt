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

import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.animation.core.Easing
import androidx.compose.ui.graphics.graphicsLayer
import dev.chrisbanes.haze.HazeProgressive
import androidx.compose.ui.graphics.lerp
import com.zarvinx.keep_track.ui.theme.contrastingInk
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import android.content.res.Resources
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import coil3.compose.AsyncImage
import com.zarvinx.keep_track.R
import com.zarvinx.keep_track.ui.theme.AppShadows

import java.util.concurrent.TimeUnit

@Composable
fun ShowsListScreen(
    viewModel: ShowsViewModel = hiltViewModel(),
    hazeState: HazeState,
    contentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(),
    emptyStateTextColor: Color,
    statusBarTint: Color?,
    onShowClick: (Int) -> Unit
) {
    val screenState by viewModel.listState.collectAsState()
    val shows = screenState.shows
    val listState = rememberLazyGridState()
    var previousShowCount by remember { mutableStateOf(shows.size) }
    
    // Scroll to top when a new show is added
    LaunchedEffect(shows.size) {
        if (shows.size > previousShowCount && listState.firstVisibleItemIndex > 0) {
            listState.animateScrollToItem(0)
        }
        previousShowCount = shows.size
    }
    
    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        if (!screenState.isLoaded) {
            return@Box
        } else if (shows.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding),
                contentAlignment = Alignment.Center
            ) {
                val titleRes = when {
                    screenState.searchQuery.isNotBlank() -> R.string.empty_search_title
                    screenState.hasAnyShows -> R.string.empty_filter_title
                    else -> R.string.empty_library_title
                }
                val messageRes = when {
                    screenState.searchQuery.isNotBlank() -> R.string.empty_search_message
                    screenState.hasAnyShows -> R.string.empty_filter_message
                    else -> R.string.empty_library_message
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(titleRes),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = emptyStateTextColor,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = stringResource(messageRes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = emptyStateTextColor.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val statusBackdrop = rememberHazeState()
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 300.dp),
                state = listState,
                modifier = Modifier.fillMaxSize().hazeSource(statusBackdrop),
                contentPadding = contentPadding
            ) {
                items(
                    items = shows,
                    key = { it.id },
                    contentType = { "show_item" }
                ) { show ->
                    ShowListItem(
                        show = show,
                        hazeState = hazeState,
                        onShowClick = onShowClick,
                        onStarClick = { id -> viewModel.toggleStarred(id, !show.starred) },
                        onArchiveClick = { id -> viewModel.toggleArchived(id, !show.archived) },
                        onWatchNextClick = remember { { episodeId: Int -> viewModel.markEpisodeWatched(episodeId, true) } }
                    )
                }
            }
            if (statusBarTint != null) {
                StatusBarFog(listState, statusBackdrop, statusBarTint)
            }
        }
    }
}

private fun smoothStep(t: Float) = t * t * (3f - 2f * t)

@Composable
private fun StatusBarFog(state: LazyGridState, backdrop: HazeState, tint: Color) {
    val inset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    if (inset <= 0.dp) return

    // Shift both curves down together to keep the lower edge of the icons legible.
    val offset = 8.dp
    val height = inset + 32.dp + offset
    val fade = remember(height) {
        val start = offset / height
        Easing { t -> smoothStep(((t - start) / (1f - start)).coerceIn(0f, 1f)) }
    }
    val blur = remember(tint, fade) {
        HazeBlurStyle {
            backgroundColor(tint)
            blurRadius(16.dp)
            noiseFactor(0f)
            progressive(HazeProgressive.verticalGradient(
                easing = fade, startIntensity = 1f, endIntensity = 0f
            ))
        }
    }
    val fog = remember(tint) {
        val light = contrastingInk(tint) == Color.Black
        val veil = lerp(tint, if (light) Color.White else Color.Black, 0.65f)
        // The mask below gives the tint and blur backing a single shared fade.
        veil.copy(alpha = 0.82f)
    }
    Spacer(
        Modifier.fillMaxWidth().height(height)
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                alpha = if (state.firstVisibleItemIndex > 0) 1f
                    else smoothStep((state.firstVisibleItemScrollOffset / 16.dp.toPx()).coerceIn(0f, 1f))
            }
            // Fade the blur's backing color too, including the gaps between cards.
            .drawWithCache {
                val mask = Brush.verticalGradient(List(17) { i ->
                    Color.Black.copy(alpha = 1f - fade.transform(i / 16f))
                })
                onDrawWithContent {
                    drawContent()
                    drawRect(mask, blendMode = BlendMode.DstIn)
                }
            }
            .hazeBlur(input = HazeInput.Sources(backdrop), style = blur)
            .background(fog)
    )
}

@Composable
fun ShowListItem(
    show: Show,
    hazeState: HazeState,
    onShowClick: (Int) -> Unit,
    onStarClick: (Int) -> Unit,
    onArchiveClick: (Int) -> Unit,
    onWatchNextClick: (Int) -> Unit
) {
    val isLightTheme = MaterialTheme.colorScheme.background.luminance() > 0.5f
    val cardHazeState = rememberHazeState()
    val star = rememberActionFeedback()
    val watch = rememberActionFeedback()

    val glassBorderTop     = if (isLightTheme) Color.Black.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.40f)
    val glassBorderBottom  = if (isLightTheme) Color.Black.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.08f)
    val glassPillShape  = androidx.compose.foundation.shape.RoundedCornerShape(
        topStart = 0.dp, topEnd = 20.dp, bottomStart = 14.dp, bottomEnd = 0.dp
    )
    val glassBarSeparator  = if (isLightTheme) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.22f)
    val episodeBarTextColor = if (isLightTheme) Color(0xFF1A1A1A) else Color.White

    val imageUrl = remember(show.bannerPath) {
        show.bannerPath?.takeIf { it.isNotEmpty() }?.let { "https://image.tmdb.org/t/p/w500/$it" }
    }
    val progress = remember(show.watchedCount, show.totalCount) {
        if (show.totalCount > 0) show.watchedCount.toFloat() / show.totalCount.toFloat() else 0f
    }
    val episodeCode = remember(show.nextEpisodeSeasonNumber, show.nextEpisodeNumber) {
        if (show.nextEpisodeSeasonNumber != null && show.nextEpisodeNumber != null) {
            "S%02dE%02d".format(show.nextEpisodeSeasonNumber, show.nextEpisodeNumber)
        } else null
    }
    val resources = LocalResources.current
    val statusText = remember(resources, show.nextEpisodeAirDate, show.nextEpisodeSeasonNumber, show.nextEpisodeNumber) {
        show.nextEpisodeAirDate?.let { airDate ->
            upcomingStatusText(resources, show.nextEpisodeSeasonNumber, show.nextEpisodeNumber,
                airDate - System.currentTimeMillis())
        }
    }
    
    // Episode is watchable only if it has an air date AND it has already aired
    val isWatchable = remember(show.nextEpisodeAirDate) {
        show.nextEpisodeAirDate?.let { it <= System.currentTimeMillis() } ?: false
    }
    
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(glassBorderTop, glassBorderBottom)
                ),
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp)
            )
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp))
            .background(if (isLightTheme) Color(0xAAFFFFFF) else Color(0x99000D1A))
            .clickable { onShowClick(show.id) }
    ) {
        Column {
            // Banner image with fixed height
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
            ) {
                // Banner image — also serves as haze source for the pill blur
                if (imageUrl != null) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = show.name,
                        modifier = Modifier.fillMaxSize().hazeSource(state = cardHazeState),
                        contentScale = ContentScale.Crop,
                        placeholder = painterResource(R.drawable.blank_show_banner),
                        error = painterResource(R.drawable.blank_show_banner)
                    )
                } else {
                    Image(
                        painter = painterResource(R.drawable.blank_show_banner),
                        contentDescription = show.name,
                        modifier = Modifier.fillMaxSize().hazeSource(state = cardHazeState),
                        contentScale = ContentScale.Crop
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.72f),
                                0.45f to Color.Black.copy(alpha = 0.42f),
                                1f to Color.Transparent
                            )
                        )
                ) {
                    // Show name with marquee effect
                    MarqueeText(
                        text = show.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 6.dp, end = 84.dp),
                        color = Color.White,
                        fontSize = 22.sp,
                        style = MaterialTheme.typography.titleLarge,
                        shadow = AppShadows.TextOnImage,
                        maxLines = 1
                    )
                }
                
                // Star and Archive toggles — frosted glass pill in corner
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(glassPillShape)
                        .thinBackdrop(cardHazeState, Color(0xFF0D0817))
                        .border(0.5.dp, Color.White.copy(alpha = 0.35f), glassPillShape)
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Archive toggle
                        IconButton(
                            onClick = { onArchiveClick(show.id) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (show.archived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                                contentDescription = if (show.archived) {
                                    stringResource(R.string.menu_unarchive_show)
                                } else {
                                    stringResource(R.string.menu_archive_show)
                                },
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        // Star toggle
                        IconButton(
                            onClick = { star.perform { onStarClick(show.id) } },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (show.starred) Icons.Filled.Star else Icons.Filled.StarBorder,
                                contentDescription = if (show.starred) {
                                    stringResource(R.string.menu_unstar_show)
                                } else {
                                    stringResource(R.string.menu_star_show)
                                },
                                tint = if (show.starred) Color(0xFFFFD700) else Color.White,
                                modifier = star.iconModifier.size(24.dp)
                            )
                        }
                    }
                }
                
                // Status text overlay at bottom of banner (for upcoming episodes)
                if (statusText != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomStart)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color(0xCC000818))
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = statusText,
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 12.sp,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            
            if (show.totalCount > 0) {
                val fraction = animateFloatAsState(
                    targetValue = progress.coerceIn(0f, 1f),
                    animationSpec = tween(380),
                    label = "Episodes watched"
                )
                LinearProgressIndicator(
                    progress = { fraction.value },
                    modifier = Modifier.fillMaxWidth().height(2.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = episodeBarTextColor.copy(alpha = 0.18f),
                    gapSize = 0.dp,
                    drawStopIndicator = {}
                )
            }

            // Next episode info — frosted glass panel
            if (show.nextEpisodeName != null && episodeCode != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .thinBackdrop(hazeState)
                        .drawBehind {
                            drawLine(
                                color = glassBarSeparator,
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 0.5.dp.toPx()
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = episodeCode,
                            color = episodeBarTextColor,
                            fontSize = 16.sp,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        MarqueeText(
                            text = show.nextEpisodeName,
                            modifier = Modifier.weight(1f),
                            color = episodeBarTextColor,
                            fontSize = 16.sp,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1
                        )
                    }
                    
                    // Watch button — only shown for aired episodes
                    if (isWatchable) {
                        IconButton(
                            onClick = { show.nextEpisodeId?.let { watch.perform { onWatchNextClick(it) } } },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = stringResource(R.string.mark_as_watched),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = watch.iconModifier.size(28.dp)
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .thinBackdrop(hazeState)
                        .drawBehind {
                            drawLine(
                                color = glassBarSeparator,
                                start = Offset(0f, 0f),
                                end = Offset(size.width, 0f),
                                strokeWidth = 0.5.dp.toPx()
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    StatusText(
                        status = show.status,
                        textColor = episodeBarTextColor
                    )
                }
            }
        }
    }
}

internal fun upcomingStatusText(
    resources: Resources,
    season: Int?,
    episode: Int?,
    millisUntilAir: Long
): String? {
    if (millisUntilAir <= 0) return null
    val days = TimeUnit.MILLISECONDS.toDays(millisUntilAir).toInt()
    val premiere = season != null && season > 0 && episode == 1
    if (days < 2) {
        return when {
            premiere && days == 0 -> resources.getString(R.string.season_starts_today, season)
            premiere -> resources.getString(R.string.season_starts_tomorrow, season)
            days == 0 -> resources.getString(R.string.next_episode_airs_today)
            else -> resources.getString(R.string.next_episode_airs_tomorrow)
        }
    }
    val (id, count) = when {
        days < 7 -> (if (premiere) R.plurals.season_starts_in_days else R.plurals.next_episode_airs_in_days) to days
        days < 30 -> (if (premiere) R.plurals.season_starts_in_weeks else R.plurals.next_episode_airs_in_weeks) to days / 7
        else -> (if (premiere) R.plurals.season_starts_in_months else R.plurals.next_episode_airs_in_months) to days / 30
    }
    return if (premiere) resources.getQuantityString(id, count, season, count)
        else resources.getQuantityString(id, count, count)
}

// Match the thin Material preset from Haze 1.x.
@Composable
private fun Modifier.thinBackdrop(
    state: HazeState,
    containerColor: Color = MaterialTheme.colorScheme.surface,
): Modifier {
    val style = remember(containerColor) {
        val tintAlpha = if (containerColor.luminance() >= 0.5f) 0.6f else 0.65f
        HazeBlurStyle {
            backgroundColor(containerColor)
            blurRadius(24.dp)
            colorEffects(listOf(HazeColorEffect.tint(containerColor.copy(alpha = tintAlpha))))
        }
    }
    return hazeBlur(input = HazeInput.Sources(state), style = style)
}
