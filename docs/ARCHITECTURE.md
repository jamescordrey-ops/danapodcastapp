# Podcast App - Architecture & Build Plan

## Overview
Android podcast player for Dana, based on AntennaPod (open source, GPL-3.0).
Adds: YouTube audio support, SponsorBlock ad-skip, RSS ad fingerprinting, Spotify migration.

## Base
- **AntennaPod** (cloned to `~/workspace/podcast-app/base/`)
- Provides: RSS parsing, downloads, playback, queue, UI
- License: GPL-3.0 (our fork must also be GPL-3.0 if distributed)

## New Modules

### 1. Spotify Migration (`spotify-migration/`)
- OAuth 2.0 flow (Spotify Web API)
- Scopes: `user-library-read`
- Endpoints: `GET /me/shows`, `GET /me/episodes`
- Match to RSS via iTunes Search API or Podcast Index API
- Manual confirmation UI for ambiguous matches

### 2. SponsorBlock Integration (`sponsorblock/`)
- API: `https://sponsor.ajay.app/api/skipSegments?videoID={id}&categories=["sponsor","intro","outro","selfpromo"]`
- Free, no auth required
- Apply skip segments during YouTube playback

### 3. YouTube Audio Pipeline (`youtube-audio/`)
- Extract audio-only stream URLs from YouTube videos
- Options: NewPipe Extractor (Java, no native deps) or yt-dlp (needs Python/FFmpeg)
- Recommendation: NewPipe Extractor (pure Java, Android-friendly)
- Repo: https://github.com/TeamNewPipe/NewPipeExtractor

### 4. Ad Fingerprinting (`ad-fingerprint/`)
- On-device audio fingerprinting for RSS podcasts
- User marks ad segment → generate fingerprint → store locally
- On future episodes, match fingerprints → auto-skip
- Approach: chromaprint/AcoustID algorithm (C library, needs NDK) or simplified spectral hash in pure Java/Kotlin
- Recommendation: Start with simplified spectral fingerprint in Kotlin, no native deps

## Build Requirements (on the khan's PC)
- Android SDK (downloading to C:/Android/Sdk/)
- Java 17+
- Gradle (wrapper included in AntennaPod)

## Project Structure
```
~/workspace/podcast-app/
├── base/                   # AntennaPod clone (upstream)
├── docs/
│   └── ARCHITECTURE.md     # This file
├── modules/
│   ├── spotify-migration/  # Spotify OAuth + import
│   ├── sponsorblock/       # SponsorBlock API client
│   ├── youtube-audio/      # NewPipe Extractor integration
│   └── ad-fingerprint/     # Audio fingerprinting engine
└── README.md
```

## Build Order
1. Verify base builds (AntennaPod as-is)
2. Add SponsorBlock module (simplest, well-defined API)
3. Add YouTube audio pipeline (NewPipe Extractor)
4. Add Spotify migration (OAuth + matching)
5. Build ad fingerprinting engine (most complex, most custom)

## Notes
- Keep GPL-3.0 compliance (AntennaPod's license)
- All new modules should be separate Gradle modules for clean separation
- Fingerprinting runs on-device, no server needed
