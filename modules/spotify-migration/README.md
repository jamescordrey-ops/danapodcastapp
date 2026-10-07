# Spotify Migration Module

## Goal
One-tap migration of Dana's Spotify podcasts to the new app.

## Flow
1. User taps "Import from Spotify"
2. OAuth 2.0 login via Spotify (Custom Tab / browser)
3. App fetches saved shows and episodes
4. For each show, search for RSS feed match
5. Show confirmation list (auto-matched + needs-review)
6. User confirms, app subscribes to RSS feeds

## Spotify API Setup

### Developer App
1. Go to https://developer.spotify.com/dashboard
2. Create app, get Client ID
3. Add redirect URI: `podcastapp://spotify-callback`
4. No Client Secret needed (use PKCE flow for mobile)

### OAuth (PKCE)
- Authorization URL: `https://accounts.spotify.com/authorize`
- Scopes: `user-library-read`
- PKCE: generate code_verifier + code_challenge (S256)
- Token URL: `https://accounts.spotify.com/api/token`

### API Endpoints
```
GET /v1/me/shows?limit=50          # Saved shows (podcasts)
GET /v1/me/episodes?limit=50       # Saved episodes
GET /v1/shows/{id}/episodes        # Episodes for a show
```

## RSS Matching

### Strategy
For each Spotify show:
1. Try Podcast Index API: `https://api.podcastindex.org/api/1.0/search/byterm?q={showName}`
   - Requires API key (free at podcastindex.org)
   - Returns RSS feed URLs
2. Fallback: iTunes Search API: `https://itunes.apple.com/search?term={showName}&media=podcast`
   - No auth required
   - Returns feedUrl field

### Matching Logic
- Exact name match → auto-approve
- Close match (>0.8 similarity) → auto-approve with note
- Multiple matches or low confidence → user review screen

### Spotify Exclusives
- Shows with no RSS match → mark as "Spotify exclusive, cannot transfer"
- Show in a separate list so user knows what they're losing

## Data Model
```kotlin
data class SpotifyShow(
    val spotifyId: String,
    val name: String,
    val publisher: String,
    val imageUrl: String?,
    val rssFeedUrl: String?,      // null if no match
    val matchConfidence: Float,    // 0.0-1.0
    val matchStatus: MatchStatus   // AUTO, NEEDS_REVIEW, NO_MATCH
)

enum class MatchStatus { AUTO, NEEDS_REVIEW, NO_MATCH }
```

## UI
- Import button in settings or onboarding
- Progress indicator during fetch + matching
- Review screen: list of shows with match status
  - Green check: auto-matched
  - Yellow ?: tap to pick from candidates
  - Red X: no match found (Spotify exclusive)
- Confirm button → subscribes to all confirmed feeds

## Limitations (documented for user)
- Playback positions do NOT transfer (Spotify API doesn't expose them)
- Saved episodes marked as "started" but position resets to 0
- Spotify exclusives cannot be imported

## Dependencies
- AppAuth-Android for OAuth PKCE flow
- Retrofit for API calls
- Podcast Index API key (free, user provides or bundled)
