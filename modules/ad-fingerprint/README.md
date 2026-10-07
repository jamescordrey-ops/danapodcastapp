# Ad Fingerprinting Engine

## Goal
On-device audio fingerprinting to auto-skip recurring ads in RSS podcasts.
User marks an ad once → app fingerprints it → auto-skips on all future episodes.

## Why This Works for Podcasts
Podcast ads are highly repetitive. The same host-read ad or produced spot
runs across dozens of episodes for weeks. Fingerprint once, skip forever.

## Approach: Spectral Fingerprinting (Pure Kotlin)

### Algorithm
1. **Segment audio** into overlapping windows (e.g., 1-second windows, 0.5s overlap)
2. **FFT** each window → frequency spectrum
3. **Extract peaks**: find dominant frequencies in each window (e.g., top 5 peaks)
4. **Create hash**: combine peak frequencies + time deltas into compact hash
5. **Store**: hash → (episode_id, start_time, end_time)

### Matching
1. For new episode, generate fingerprints the same way
2. Compare against stored ad fingerprints
3. If match confidence > threshold (e.g., 80% of hashes match in sequence), mark as ad
4. Auto-skip during playback

### Simplified Implementation (v1)
- Don't need full chromaprint complexity
- Use Android's built-in FFT (or JTransforms library)
- Focus on accuracy over speed (fingerprinting happens once per episode, in background)

## Data Model
```kotlin
data class AdFingerprint(
    val id: String,                    // UUID
    val podcastFeedUrl: String,         // Which podcast this ad is from
    val hashes: List<Long>,            // Fingerprint hashes
    val durationMs: Long,              // Ad segment duration
    val createdAt: Long,               // Timestamp
    val matchCount: Int                // How many times it's matched (for confidence)
)

data class AdSegment(
    val episodeId: String,
    val startMs: Long,
    val endMs: Long,
    val fingerprintId: String,         // Which fingerprint matched
    val confidence: Float              // 0.0-1.0
)
```

## User Flow
1. Dana hears an ad, taps "Mark as Ad"
2. App captures current position ± 30 seconds (or lets her adjust boundaries)
3. App generates fingerprint in background
4. App stores fingerprint, associated with this podcast feed
5. On future episodes from same feed, app scans for matches during download
6. Matched segments auto-skip during playback (with subtle UI indicator)

## Settings
- Enable/disable per podcast
- Sensitivity slider (strict ↔ lenient matching)
- "Always ask before skipping" vs. "Auto-skip silently"
- View/manage saved fingerprints (delete false positives)

## Technical Considerations

### Performance
- Fingerprinting is CPU-intensive → run in background (WorkManager)
- Only fingerprint new episodes once (cache results)
- Match against fingerprints from same podcast feed only (not global)

### Accuracy
- False positives are WORSE than false negatives (skipping real content kills trust)
- Default to conservative matching (high threshold)
- Let user adjust sensitivity if too many ads slip through

### Storage
- Fingerprints are small (few KB each)
- Store in Room database
- No server needed, fully on-device (privacy win)

## Dependencies
- JTransforms (pure Java FFT) or Android Visualizer API
- Room (database)
- WorkManager (background processing)

## Future Improvements (v2+)
- Share fingerprints between users (opt-in, privacy-preserving)
- ML-based ad detection (classify segments without manual marking)
- Automatic boundary detection (find exact ad start/end via silence detection)
