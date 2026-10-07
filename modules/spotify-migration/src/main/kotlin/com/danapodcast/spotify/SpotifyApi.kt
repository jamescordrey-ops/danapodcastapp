package com.danapodcast.spotify

import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Retrofit interface for Spotify Web API podcast endpoints.
 * Docs: https://developer.spotify.com/documentation/web-api
 *
 * Requires OAuth token with `user-library-read` scope.
 */
interface SpotifyApi {

    @GET("v1/me/shows")
    suspend fun getSavedShows(
        @Header("Authorization") auth: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0
    ): SavedShowsResponse

    @GET("v1/me/episodes")
    suspend fun getSavedEpisodes(
        @Header("Authorization") auth: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
        @Query("market") market: String = "US"
    ): SavedEpisodesResponse

    @GET("v1/shows/{id}/episodes")
    suspend fun getShowEpisodes(
        @Header("Authorization") auth: String,
        @Path("id") showId: String,
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
        @Query("market") market: String = "US"
    ): ShowEpisodesResponse

    companion object {
        const val BASE_URL = "https://api.spotify.com/"
    }
}

// --- Response models ---

data class SavedShowsResponse(
    val items: List<SavedShowItem>,
    val total: Int,
    val limit: Int,
    val offset: Int,
    val next: String?
)

data class SavedShowItem(
    val added_at: String,
    val show: SpotifyShowResponse
)

data class SpotifyShowResponse(
    val id: String,
    val name: String,
    val publisher: String,
    val description: String?,
    val total_episodes: Int,
    val images: List<SpotifyImage>
)

data class SpotifyImage(
    val url: String,
    val height: Int?,
    val width: Int?
)

data class SavedEpisodesResponse(
    val items: List<SavedEpisodeItem>,
    val total: Int,
    val next: String?
)

data class SavedEpisodeItem(
    val added_at: String,
    val episode: SpotifyEpisodeResponse
)

data class SpotifyEpisodeResponse(
    val id: String,
    val name: String,
    val description: String?,
    val duration_ms: Long,
    val images: List<SpotifyImage>,
    val show: ShowRef
)

data class ShowRef(
    val id: String,
    val name: String
)

data class ShowEpisodesResponse(
    val items: List<SpotifyEpisodeResponse>,
    val total: Int,
    val next: String?
)
