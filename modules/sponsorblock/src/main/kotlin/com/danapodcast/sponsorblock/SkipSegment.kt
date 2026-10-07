package com.danapodcast.sponsorblock

/**
 * Represents a single skip segment from SponsorBlock.
 */
data class SkipSegment(
    val startTime: Double,
    val endTime: Double,
    val uuid: String,
    val category: SegmentCategory,
    val actionType: ActionType
)

/**
 * SponsorBlock segment categories.
 */
enum class SegmentCategory(val apiValue: String) {
    SPONSOR("sponsor"),
    INTRO("intro"),
    OUTRO("outro"),
    SELF_PROMO("selfpromo"),
    INTERACTION("interaction"),
    MUSIC_OFFTOPIC("music_offtopic");

    companion object {
        fun fromApiValue(value: String): SegmentCategory =
            values().find { it.apiValue == value } ?: SPONSOR
    }
}

/**
 * What to do when playback reaches a segment.
 */
enum class ActionType(val apiValue: String) {
    SKIP("skip"),
    MUTE("mute"),
    POI_HIGHLIGHT("poi_highlight");

    companion object {
        fun fromApiValue(value: String): ActionType =
            values().find { it.apiValue == value } ?: SKIP
    }
}
