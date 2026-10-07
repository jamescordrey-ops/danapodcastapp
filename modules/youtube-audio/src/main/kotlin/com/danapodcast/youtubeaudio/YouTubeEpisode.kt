package com.danapodcast.youtubeaudio

/**
 * Represents a YouTube video mapped to a podcast episode.
 */
data class YouTubeEpisode(
    val videoId: String,
    val title: String,
    val description: String?,
    val channelName: String,
    val channelId: String,
    val durationSec: Long,
    val thumbnailUrl: String?,
    val audioStreamUrl: String?,
    val audioBitrate: Int,
    val publishedAt: Long?,
    val viewCount: Long
) {
    val watchUrl: String get() = "https://www.youtube.com/watch?v=$videoId"
}
