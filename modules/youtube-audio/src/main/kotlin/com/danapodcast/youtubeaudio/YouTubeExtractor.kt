package com.danapodcast.youtubeaudio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.stream.StreamInfo

/**
 * Extracts audio stream URLs from YouTube videos using NewPipe Extractor.
 *
 * Stream URLs expire after ~6 hours, so they are cached briefly and
 * re-extracted on demand when stale.
 */
class YouTubeExtractor {

    private data class CachedStream(
        val audioUrl: String,
        val bitrate: Int,
        val extractedAt: Long
    )

    // videoID -> cached stream (6 hour TTL, matching YouTube's URL expiry)
    private val streamCache = mutableMapOf<String, CachedStream>()
    private val cacheTtlMs = 6 * 60 * 60 * 1000L

    init {
        // NewPipe requires explicit init with a downloader; the Android app
        // should call NewPipe.init() once at startup with its own downloader.
        // See: https://teamnewpipe.github.io/documentation/
    }

    /**
     * Get the best audio-only stream URL for a video.
     * Returns cached URL if still fresh, otherwise re-extracts.
     */
    suspend fun getAudioStreamUrl(videoId: String): AudioStream? = withContext(Dispatchers.IO) {
        synchronized(streamCache) {
            streamCache[videoId]?.let { cached ->
                if (System.currentTimeMillis() - cached.extractedAt < cacheTtlMs) {
                    return@withContext AudioStream(cached.audioUrl, cached.bitrate)
                }
                streamCache.remove(videoId)
            }
        }

        try {
            val url = "https://www.youtube.com/watch?v=$videoId"
            val info = StreamInfo.getInfo(ServiceList.YouTube, url)

            val bestAudio = info.audioStreams
                .filter { it.content != null }
                .maxByOrNull { it.averageBitrate ?: 0 }

            if (bestAudio?.content == null) return@withContext null

            val result = AudioStream(
                url = bestAudio.content!!,
                bitrate = bestAudio.averageBitrate ?: 0
            )

            synchronized(streamCache) {
                streamCache[videoId] = CachedStream(
                    audioUrl = result.url,
                    bitrate = result.bitrate,
                    extractedAt = System.currentTimeMillis()
                )
            }
            result
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Get full episode metadata for a video (title, duration, thumbnails, etc.)
     * Also resolves the audio stream URL.
     */
    suspend fun getEpisode(videoId: String): YouTubeEpisode? = withContext(Dispatchers.IO) {
        try {
            val url = "https://www.youtube.com/watch?v=$videoId"
            val info = StreamInfo.getInfo(ServiceList.YouTube, url)
            val audio = getAudioStreamUrl(videoId)

            YouTubeEpisode(
                videoId = videoId,
                title = info.name ?: "Unknown",
                description = info.description?.content,
                channelName = info.uploaderName ?: "Unknown",
                channelId = info.uploaderUrl?.substringAfterLast("/") ?: "",
                durationSec = info.duration,
                thumbnailUrl = info.thumbnails.maxByOrNull { it.height }?.url,
                audioStreamUrl = audio?.url,
                audioBitrate = audio?.bitrate ?: 0,
                publishedAt = info.uploadDate?.offsetDateTime()?.toInstant()?.toEpochMilli(),
                viewCount = info.viewCount
            )
        } catch (e: Exception) {
            null
        }
    }

    fun clearCache() {
        synchronized(streamCache) { streamCache.clear() }
    }

    data class AudioStream(val url: String, val bitrate: Int)
}
