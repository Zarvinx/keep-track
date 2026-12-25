package com.zarvinx.keep_track.ui

import kotlinx.serialization.Serializable

@Serializable
data class AddShowPreviewArgs(
    val tmdbId: Int,
    val name: String,
    val language: String,
    val overview: String,
    val firstAiredMillis: Long?
)
