package com.danapodcast.sponsorblock

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Repository for fetching and caching SponsorBlock segments.
 */
class SponsorBlockRepository(
    private val api: SponsorBlockApi,
    private val enabledCategories: Set<SegmentCategory> = setOf(
        SegmentCategory.SPONSOR,
        SegmentCategory.SELF_PROMO
    )
) {
    // Simple in-memory LRU cache: videoID -> segments
    private val cache = object : LinkedHashMap<String, List<SkipSegment>>(100, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<SkipSegment>>): Boolean {
            return size > 100
        }
    }

    constructor() : this(
        Retrofit.Builder()
            .baseUrl(SponsorBlockApi.BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(SponsorBlockApi::class.java)
    )

    /**
     * Get skip segments for a video. Returns cached result if available.
     * Returns empty list on any error (fail open - don't break playback).
     */
    suspend fun getSegments(videoID: String): List<SkipSegment> = withContext(Dispatchers.IO) {
        synchronized(cache) {
            cache[videoID]?.let { return@withContext it }
        }

        try {
            val categories = enabledCategories.map { it.apiValue }
            val response = api.getSkipSegments(videoID, categories)
            val segments = response
                .map { it.toSkipSegment() }
                .filter { it.category in enabledCategories }
                .sortedBy { it.startTime }

            synchronized(cache) {
                cache[videoID] = segments
            }
            segments
        } catch (e: Exception) {
            // Fail open: no segments means no skipping, playback continues normally
            emptyList()
        }
    }

    /**
     * Check if the given playback position falls within a skip segment.
     * Returns the segment to skip to, or null if no skip needed.
     */
    fun shouldSkip(positionMs: Long, segments: List<SkipSegment>): SkipSegment? {
        val positionSec = positionMs / 1000.0
        return segments.firstOrNull { segment ->
            segment.actionType == ActionType.SKIP &&
                positionSec >= segment.startTime &&
                positionSec < segment.endTime
        }
    }

    /**
     * Check if the given playback position falls within a mute segment.
     */
    fun shouldMute(positionMs: Long, segments: List<SkipSegment>): Boolean {
        val positionSec = positionMs / 1000.0
        return segments.any { segment ->
            segment.actionType == ActionType.MUTE &&
                positionSec >= segment.startTime &&
                positionSec < segment.endTime
        }
    }

    fun clearCache() {
        synchronized(cache) { cache.clear() }
    }
}
