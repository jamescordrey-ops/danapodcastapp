# SponsorBlock Module

## API
Base URL: `https://sponsor.ajay.app/api/`

### Get Skip Segments
```
GET /api/skipSegments?videoID={videoID}&categories=["sponsor","intro","outro","selfpromo","interaction","music_offtopic"]&actionTypes=["skip","mute"]
```

Response (JSON array):
```json
[
  {
    "segment": [0.0, 12.5],
    "UUID": "abc123...",
    "category": "sponsor",
    "actionType": "skip",
    "videoDuration": 600.0
  }
]
```

### Categories
- `sponsor` - Paid promotion segments
- `intro` - Intro/animation sequences
- `outro` - Outro/credits
- `selfpromo` - Creator self-promotion (merch, Patreon, etc.)
- `interaction` - Interaction reminders (like/subscribe)
- `music_offtopic` - Non-music in music videos

### Action Types
- `skip` - Auto-skip the segment
- `mute` - Mute audio during segment (don't skip)
- `poi_highlight` - Point of interest (not a skip)

## Implementation Plan

### Kotlin Data Classes
```kotlin
data class SkipSegment(
    val startTime: Double,
    val endTime: Double,
    val uuid: String,
    val category: String,
    val actionType: String
)
```

### API Client
- Use Retrofit or Ktor for HTTP
- Cache segments per videoID (in-memory LRU + disk)
- Handle API errors gracefully (no segments = no skipping, don't break playback)

### Playback Integration
- Hook into ExoPlayer position updates
- When current position enters a `skip` segment, seek to segment end
- When entering a `mute` segment, set volume to 0 until segment end
- Configurable: user can toggle categories on/off in settings

### Settings
- Enable/disable SponsorBlock per source (YouTube only, not RSS)
- Category toggles (default: sponsor, selfpromo on; intro/outro optional)
- Behavior: auto-skip vs. show skip button

## Dependencies
- Retrofit 2.x or Ktor Client
- No auth required (public API)

## Testing
- Test with known video IDs that have SponsorBlock data
- Verify skip timing accuracy (±0.5s tolerance)
- Verify mute segments don't cause audio glitches
