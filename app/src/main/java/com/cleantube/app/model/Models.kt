package com.cleantube.app.model

data class VideoItem(
    val id: String,
    val title: String,
    val channel: String,
    val isShort: Boolean = false
)

data class PlaylistItem(
    val id: String,
    val title: String,
    val videoCount: Int,
    val isPrivate: Boolean = false
)
