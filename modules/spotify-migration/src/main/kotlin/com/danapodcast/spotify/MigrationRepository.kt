package com.danapodcast.spotify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Orchestrates the full Spotify → RSS migration flow:
 * 1. Fetch saved shows from Spotify
 * 2. Match each to an RSS feed
 * 3. Return results for user review
 */
class MigrationRepository(
    private val spotifyApi: SpotifyApi,
    private val rssMatcher: RssMatcher
) {
    constructor(
        podcastIndexKey: String,
        podcastIndexSecret: String
    ) : this(
        Retrofit.Builder()
            .baseUrl(SpotifyApi.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SpotifyApi::class.java),
        RssMatcher(podcastIndexKey, podcastIndexSecret)
    )

    /**
     * Fetch all saved shows and match to RSS feeds.
     * @param accessToken Spotify OAuth access token (with user-library-read scope)
     * @param onProgress callback for UI progress updates (0.0 - 1.0)
     */
    suspend fun migrateShows(
        accessToken: String,
        onProgress: (Float) -> Unit = {}
    ): List<SpotifyShow> = withContext(Dispatchers.IO) {
        val auth = "Bearer $accessToken"

        // Fetch all saved shows (paginated)
        val allShows = mutableListOf<SpotifyShowResponse>()
        var offset = 0
        while (true) {
            val response = try {
                spotifyApi.getSavedShows(auth, limit = 50, offset = offset)
            } catch (e: Exception) {
                break
            }
            allShows.addAll(response.items.map { it.show })
            if (response.next == null) break
            offset += 50
        }

        // Match each show to RSS
        val results = mutableListOf<SpotifyShow>()
        for ((index, show) in allShows.withIndex()) {
            onProgress(index.toFloat() / allShows.size * 0.9f)

            val candidates = try {
                rssMatcher.findCandidates(show.name, show.publisher)
            } catch (e: Exception) {
                emptyList()
            }

            val (status, feedUrl, confidence) = when {
                candidates.isEmpty() -> Triple(MatchStatus.NO_MATCH, null, 0f)
                candidates[0].confidence >= 0.85f -> Triple(
                    MatchStatus.AUTO,
                    candidates[0].feedUrl,
                    candidates[0].confidence
                )
                else -> Triple(MatchStatus.NEEDS_REVIEW, null, candidates[0].confidence)
            }

            results.add(
                SpotifyShow(
                    spotifyId = show.id,
                    name = show.name,
                    publisher = show.publisher,
                    imageUrl = show.images.maxByOrNull { it.width ?: 0 }?.url,
                    totalEpisodes = show.total_episodes,
                    rssFeedUrl = feedUrl,
                    matchConfidence = confidence,
                    matchStatus = status,
                    candidates = candidates.take(5)
                )
            )
        }

        onProgress(1.0f)
        results
    }

    /**
     * Fetch saved episodes (for marking as "started" in the new app).
     * Note: Spotify does NOT expose playback positions, so these are
     * marked as started but position resets to 0.
     */
    suspend fun getSavedEpisodes(accessToken: String): List<SpotifyEpisode> =
        withContext(Dispatchers.IO) {
            val auth = "Bearer $accessToken"
            val allEpisodes = mutableListOf<SpotifyEpisode>()
            var offset = 0

            while (true) {
                val response = try {
                    spotifyApi.getSavedEpisodes(auth, limit = 50, offset = offset)
                } catch (e: Exception) {
                    break
                }
                allEpisodes.addAll(
                    response.items.map { item ->
                        SpotifyEpisode(
                            spotifyId = item.episode.id,
                            showId = item.episode.show.id,
                            showName = item.episode.show.name,
                            name = item.episode.name,
                            description = item.episode.description,
                            durationMs = item.episode.duration_ms,
                            imageUrl = item.episode.images.firstOrNull()?.url
                        )
                    }
                )
                if (response.next == null) break
                offset += 50
            }
            allEpisodes
        }
}
