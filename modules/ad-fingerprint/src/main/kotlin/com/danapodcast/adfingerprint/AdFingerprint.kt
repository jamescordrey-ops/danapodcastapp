package com.danapodcast.adfingerprint

/**
 * A stored ad fingerprint.
 */
data class AdFingerprint(
    val id: String,
    val podcastFeedUrl: String,
    val hashes: List<Long>,
    val durationMs: Long,
    val createdAt: Long = System.currentTimeMillis(),
    var matchCount: Int = 0
)

/**
 * A detected ad segment in an episode.
 */
data class AdSegment(
    val episodeId: String,
    val startMs: Long,
    val endMs: Long,
    val fingerprintId: String,
    val confidence: Float
)
