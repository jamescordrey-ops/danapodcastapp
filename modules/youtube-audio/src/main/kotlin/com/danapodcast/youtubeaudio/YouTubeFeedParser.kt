package com.danapodcast.youtubeaudio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.playlist.PlaylistInfo

/**
 * Lists videos from a YouTube channel or playlist, mapping them to episodes.
 */
class YouTubeFeedParser {

    /**
     * Get recent videos from a channel URL.
     * @param channelUrl e.g. "https://www.youtube.com/@SomeChannel" or "/channel/UCxxxx"
     * @param maxResults cap on number of videos to fetch
     */
    suspend fun getChannelVideos(
        channelUrl: String,
        maxResults: Int = 50
    ): List<YouTubeEpisode> = withContext(Dispatchers.IO) {
        try {
            val info = ChannelInfo.getInfo(ServiceList.YouTube, channelUrl)
            val episodes = mutableListOf<YouTubeEpisode>()

            // NewPipe paginates; fetch first page(s) up to maxResults
            var page = info.relatedItems
            var nextPage = info.nextPage

            while (episodes.size < maxResults && page != null) {
                for (item in page) {
                    if (episodes.size >= maxResults) break
                    val streamItem = item as? org.schabi.newpipe.extractor.stream.StreamInfoItem
                        ?: continue
                    episodes.add(
                        YouTubeEpisode(
                            videoId = streamItem.url.substringAfter("v="),
                            title = streamItem.name ?: "Unknown",
                            description = null, // Full description requires per-video fetch
                            channelName = info.name ?: "Unknown",
                            channelId = info.id ?: "",
                            durationSec = streamItem.duration,
                            thumbnailUrl = streamItem.thumbnails.maxByOrNull { it.height }?.url,
                            audioStreamUrl = null, // Resolved lazily at playback time
                            audioBitrate = 0,
                            publishedAt = streamItem.uploadDate?.offsetDateTime()
                                ?.toInstant()?.toEpochMilli(),
                            viewCount = streamItem.viewCount
                        )
                    )
                }
                // Fetch next page if available
                if (nextPage != null && episodes.size < maxResults) {
                    val moreInfo = ChannelInfo.getMoreItems(ServiceList.YouTube, channelUrl, nextPage)
                    page = moreInfo.relatedItems
                    nextPage = moreInfo.nextPage
                } else {
                    break
                }
            }
            episodes
        } catch (e: Exception) {
            emptyList()
        }
    }

    /**
     * Get videos from a playlist URL.
     */
    suspend fun getPlaylistVideos(
        playlistUrl: String,
        maxResults: Int = 100
    ): List<YouTubeEpisode> = withContext(Dispatchers.IO) {
        try {
            val info = PlaylistInfo.getInfo(ServiceList.YouTube, playlistUrl)
            info.relatedItems
                .take(maxResults)
                .mapNotNull { item ->
                    val streamItem = item as? org.schabi.newpipe.extractor.stream.StreamInfoItem
                        ?: return@mapNotNull null
                    YouTubeEpisode(
                        videoId = streamItem.url.substringAfter("v="),
                        title = streamItem.name ?: "Unknown",
                        description = null,
                        channelName = info.uploaderName ?: "Unknown",
                        channelId = "",
                        durationSec = streamItem.duration,
                        thumbnailUrl = streamItem.thumbnails.maxByOrNull { it.height }?.url,
                        audioStreamUrl = null,
                        audioBitrate = 0,
                        publishedAt = streamItem.uploadDate?.offsetDateTime()
                            ?.toInstant()?.toEpochMilli(),
                        viewCount = streamItem.viewCount
                    )
                }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
