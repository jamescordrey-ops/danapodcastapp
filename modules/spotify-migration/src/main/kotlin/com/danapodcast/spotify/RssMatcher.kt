package com.danapodcast.spotify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Matches Spotify shows to RSS feeds using Podcast Index and iTunes Search.
 */
class RssMatcher(
    private val podcastIndexApi: PodcastIndexApi,
    private val iTunesApi: ITunesApi
) {
    constructor(podcastIndexKey: String, podcastIndexSecret: String) : this(
        Retrofit.Builder()
            .baseUrl("https://api.podcastindex.org/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(PodcastIndexApi::class.java),
        Retrofit.Builder()
            .baseUrl("https://itunes.apple.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ITunesApi::class.java)
    )

    /**
     * Find RSS feed candidates for a Spotify show name.
     * Returns list sorted by confidence descending.
     */
    suspend fun findCandidates(showName: String, publisher: String): List<RssCandidate> =
        withContext(Dispatchers.IO) {
            val candidates = mutableListOf<RssCandidate>()

            // Try Podcast Index first (better podcast-specific data)
            try {
                val piResults = podcastIndexApi.searchByTerm(showName)
                for (feed in piResults.feeds) {
                    val confidence = nameSimilarity(showName, feed.title, publisher, feed.author)
                    if (confidence > 0.3f) {
                        candidates.add(
                            RssCandidate(
                                feedUrl = feed.url,
                                title = feed.title,
                                author = feed.author,
                                imageUrl = feed.image,
                                confidence = confidence
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                // Fall through to iTunes
            }

            // Fallback/augment with iTunes Search
            try {
                val itunesResults = iTunesApi.searchPodcasts(showName)
                for (result in itunesResults.results) {
                    val feedUrl = result.feedUrl ?: continue
                    // Skip duplicates
                    if (candidates.any { it.feedUrl == feedUrl }) continue
                    val confidence = nameSimilarity(
                        showName, result.collectionName,
                        publisher, result.artistName
                    )
                    if (confidence > 0.3f) {
                        candidates.add(
                            RssCandidate(
                                feedUrl = feedUrl,
                                title = result.collectionName,
                                author = result.artistName,
                                imageUrl = result.artworkUrl600,
                                confidence = confidence * 0.9f // Slight penalty vs Podcast Index
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                // Return what we have
            }

            candidates.sortedByDescending { it.confidence }
        }

    /**
     * Simple name similarity: normalized Levenshtein + publisher bonus.
     */
    private fun nameSimilarity(
        spotifyName: String,
        candidateName: String,
        spotifyPublisher: String,
        candidateAuthor: String?
    ): Float {
        val normSpotify = normalize(spotifyName)
        val normCandidate = normalize(candidateName)

        if (normSpotify == normCandidate) return 1.0f

        val distance = levenshtein(normSpotify, normCandidate)
        val maxLen = maxOf(normSpotify.length, normCandidate.length)
        var score = if (maxLen == 0) 0f else 1f - (distance.toFloat() / maxLen)

        // Publisher/author match boosts confidence
        if (candidateAuthor != null &&
            normalize(candidateAuthor).contains(normalize(spotifyPublisher))
        ) {
            score = minOf(1.0f, score + 0.15f)
        }

        return score
    }

    private fun normalize(s: String): String =
        s.lowercase()
            .replace(Regex("[^a-z0-9 ]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun levenshtein(a: String, b: String): Int {
        val dp = Array(a.length + 1) { IntArray(b.length + 1) }
        for (i in 0..a.length) dp[i][0] = i
        for (j in 0..b.length) dp[0][j] = j
        for (i in 1..a.length) {
            for (j in 1..b.length) {
                dp[i][j] = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1
                )
            }
        }
        return dp[a.length][b.length]
    }
}

/** Podcast Index API (requires free API key). */
interface PodcastIndexApi {
    @GET("api/1.0/search/byterm")
    suspend fun searchByTerm(@Query("q") query: String): PodcastIndexResponse
}

data class PodcastIndexResponse(val feeds: List<PodcastIndexFeed>)
data class PodcastIndexFeed(
    val url: String,
    val title: String,
    val author: String?,
    val image: String?
)

/** iTunes Search API (no auth required). */
interface ITunesApi {
    @GET("search")
    suspend fun searchPodcasts(
        @Query("term") term: String,
        @Query("media") media: String = "podcast",
        @Query("limit") limit: Int = 10
    ): ITunesResponse
}

data class ITunesResponse(val results: List<ITunesResult>)
data class ITunesResult(
    val collectionName: String,
    val artistName: String?,
    val feedUrl: String?,
    val artworkUrl600: String?
)
