package com.danapodcast.spotify

/**
 * Match status for a Spotify show → RSS feed lookup.
 */
enum class MatchStatus {
    /** High-confidence automatic match */
    AUTO,
    /** Multiple candidates or low confidence - needs user review */
    NEEDS_REVIEW,
    /** No RSS feed found (likely Spotify exclusive) */
    NO_MATCH
}

/**
 * A Spotify podcast show with its RSS match result.
 */
data class SpotifyShow(
    val spotifyId: String,
    val name: String,
    val publisher: String,
    val imageUrl: String?,
    val totalEpisodes: Int,
    val rssFeedUrl: String? = null,
    val matchConfidence: Float = 0f,
    val matchStatus: MatchStatus = MatchStatus.NO_MATCH,
    val candidates: List<RssCandidate> = emptyList()
)

/**
 * A candidate RSS feed match for a Spotify show.
 */
data class RssCandidate(
    val feedUrl: String,
    val title: String,
    val author: String?,
    val imageUrl: String?,
    val confidence: Float
)

/**
 * A saved Spotify episode.
 */
data class SpotifyEpisode(
    val spotifyId: String,
    val showId: String,
    val showName: String,
    val name: String,
    val description: String?,
    val durationMs: Long,
    val imageUrl: String?
)
