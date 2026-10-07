# YouTube Audio Pipeline Module

## Goal
Extract audio-only stream URLs from YouTube videos for playback in the podcast app.

## Approach: NewPipe Extractor

### Why NewPipe Extractor
- Pure Java, no native dependencies
- Android-friendly (used by NewPipe, an Android app)
- Actively maintained by TeamNewPipe
- No Python/FFmpeg needed (unlike yt-dlp)

### Repo
https://github.com/TeamNewPipe/NewPipeExtractor

### Gradle Dependency
```gradle
implementation 'com.github.TeamNewPipe:NewPipeExtractor:v0.24.4'
```
(Check for latest version at build time)

### Usage
```kotlin
// Get video info
val service = ServiceList.YouTube
val streamInfo = StreamInfo.getInfo(service, "https://www.youtube.com/watch?v={videoID}")

// Get audio-only streams
val audioStreams = streamInfo.audioStreams
// Pick best quality audio stream
val bestAudio = audioStreams.maxByOrNull { it.averageBitrate }

// Get the direct URL
val audioUrl = bestAudio.content
```

### Integration Points
1. **YouTube Subscription**: User adds a YouTube channel URL or playlist
2. **Feed Parsing**: Use NewPipe Extractor to list channel videos
3. **Episode Model**: Map YouTube videos to podcast episode objects (title, description, duration, thumbnail, audio URL)
4. **Playback**: Feed audio URL to ExoPlayer (AntennaPod's player)
5. **SponsorBlock**: Pass videoID to SponsorBlock module for skip segments

### Caching
- Cache extracted stream URLs (they expire after ~6 hours)
- Re-extract on playback if URL is stale
- Cache channel video lists (refresh on user pull-to-refresh)

### Error Handling
- YouTube changes break extraction periodically (NewPipe team usually fixes within days)
- Fallback: show error, suggest retry later
- Don't crash the app if extraction fails

## Alternative: yt-dlp
- More reliable extraction (larger community, faster fixes)
- BUT requires Python + FFmpeg on device (heavy for Android)
- Not recommended for mobile

## Testing
- Test with various video types (regular, Shorts, live replays, age-restricted)
- Verify audio URL extraction speed (<2s target)
- Verify expired URL re-extraction works
