package com.danapodcast.adfingerprint

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Detects ad segments in episodes by matching against stored fingerprints.
 *
 * Only matches fingerprints from the same podcast feed (ads are feed-specific).
 * Uses a configurable confidence threshold - defaults to conservative to
 * avoid false positives (skipping real content is worse than missing ads).
 */
class AdDetector(
    private val fingerprinter: AudioFingerprinter = AudioFingerprinter(),
    private var confidenceThreshold: Float = 0.8f
) {
    /**
     * Scan an episode's audio for known ad fingerprints.
     *
     * @param episodeId Unique episode identifier
     * @param feedUrl Podcast feed URL (only match fingerprints from this feed)
     * @param samples Mono PCM audio for the full episode
     * @param sampleRate Audio sample rate
     * @param storedFingerprints All stored fingerprints for this feed
     * @return List of detected ad segments, sorted by start time
     */
    suspend fun detectAds(
        episodeId: String,
        feedUrl: String,
        samples: FloatArray,
        sampleRate: Int,
        storedFingerprints: List<AdFingerprint>
    ): List<AdSegment> = withContext(Dispatchers.Default) {
        if (storedFingerprints.isEmpty()) return@withContext emptyList()

        // Generate fingerprints for the episode
        val episodeHashes = fingerprinter.fingerprint(samples, sampleRate)

        // Build hash -> positions index for the episode
        val episodeIndex = mutableMapOf<Long, MutableList<Int>>()
        for ((idx, hash) in episodeHashes.withIndex()) {
            episodeIndex.getOrPut(hash) { mutableListOf() }.add(idx)
        }

        val segments = mutableListOf<AdSegment>()

        for (fingerprint in storedFingerprints) {
            // Count matching hashes
            var matchCount = 0
            val matchedPositions = mutableListOf<Int>()

            for (hash in fingerprint.hashes) {
                episodeIndex[hash]?.let { positions ->
                    matchCount += positions.size
                    matchedPositions.addAll(positions)
                }
            }

            val confidence = if (fingerprint.hashes.isNotEmpty()) {
                matchCount.toFloat() / fingerprint.hashes.size
            } else 0f

            if (confidence >= confidenceThreshold && matchedPositions.isNotEmpty()) {
                // Estimate segment boundaries from matched positions
                matchedPositions.sort()
                val firstPos = matchedPositions.first()
                val lastPos = matchedPositions.last()

                // Convert hash positions to milliseconds
                // Each hash position ≈ HOP_SIZE samples
                val startMs = (firstPos * AudioFingerprinter.HOP_SIZE * 1000L /
                    sampleRate)
                // Use stored duration as the segment length
                val endMs = startMs + fingerprint.durationMs

                segments.add(
                    AdSegment(
                        episodeId = episodeId,
                        startMs = startMs,
                        endMs = endMs,
                        fingerprintId = fingerprint.id,
                        confidence = confidence
                    )
                )
            }
        }

        // Merge overlapping segments and sort
        mergeOverlapping(segments).sortedBy { it.startMs }
    }

    /**
     * Merge segments that overlap significantly.
     */
    private fun mergeOverlapping(segments: List<AdSegment>): List<AdSegment> {
        if (segments.size <= 1) return segments

        val sorted = segments.sortedBy { it.startMs }
        val merged = mutableListOf(sorted[0])

        for (i in 1 until sorted.size) {
            val last = merged.last()
            val current = sorted[i]

            if (current.startMs <= last.endMs) {
                // Overlapping - merge
                merged[merged.size - 1] = last.copy(
                    endMs = maxOf(last.endMs, current.endMs),
                    confidence = maxOf(last.confidence, current.confidence)
                )
            } else {
                merged.add(current)
            }
        }

        return merged
    }

    fun setConfidenceThreshold(threshold: Float) {
        require(threshold in 0f..1f) { "Threshold must be between 0 and 1" }
        confidenceThreshold = threshold
    }
}
