package com.danapodcast.sponsorblock

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit interface for the SponsorBlock API.
 * Docs: https://wiki.sponsor.ajay.app/
 */
interface SponsorBlockApi {

    @GET("api/skipSegments")
    suspend fun getSkipSegments(
        @Query("videoID") videoID: String,
        @Query("categories") categories: List<String>,
        @Query("actionTypes") actionTypes: List<String> = listOf("skip", "mute")
    ): List<SkipSegmentResponse>

    companion object {
        const val BASE_URL = "https://sponsor.ajay.app/"
    }
}

/**
 * Raw API response for a single segment.
 */
data class SkipSegmentResponse(
    val segment: List<Double>,
    val UUID: String,
    val category: String,
    val actionType: String,
    val videoDuration: Double
) {
    fun toSkipSegment(): SkipSegment = SkipSegment(
        startTime = segment[0],
        endTime = segment[1],
        uuid = UUID,
        category = SegmentCategory.fromApiValue(category),
        actionType = ActionType.fromApiValue(actionType)
    )
}
