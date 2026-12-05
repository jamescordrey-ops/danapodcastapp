# Dana's Podcast App

![License](https://img.shields.io/badge/license-MIT-blue)
![Last commit](https://img.shields.io/github/last-commit/jamescordrey-ops/danapodcastapp)
![Top language](https://img.shields.io/github/languages/top/jamescordrey-ops/danapodcastapp)
![Stars](https://img.shields.io/github/stars/jamescordrey-ops/danapodcastapp)

An Android podcast player built for Dana, with YouTube support, automatic ad-skipping, and one-tap Spotify migration.

## Project Overview

Dana listens to podcasts on Spotify but is thinking of moving to YouTube. This app meets her where she is: it plays podcasts from **both RSS feeds and YouTube**, so she doesn't have to choose.

**The ad problem:** Podcast ads are unskippable on most platforms. This app solves it two ways:
- **YouTube podcasts:** Uses the SponsorBlock crowdsourced database to auto-skip sponsor segments, intros, outros, and self-promo
- **RSS podcasts:** On-device audio fingerprinting. Dana marks an ad once by tapping a button, the app fingerprints that audio, and automatically skips matching segments in all future episodes. No server, no account, everything stays on her phone.

**The Spotify problem:** Switching platforms usually means losing your library. The migration tool connects to Spotify via OAuth, pulls her saved shows, and matches each one to its RSS feed using the Podcast Index and iTunes Search APIs. Shows that match cleanly transfer automatically; ambiguous matches get a manual confirmation screen. Spotify exclusives can't transfer (they have no RSS feed), and playback positions can't transfer (Spotify's API doesn't expose them).

**The base:** Built on AntennaPod, the best open-source Android podcast player (GPL-3.0). We get RSS parsing, downloads, playback, queue management, and a polished UI for free, and only build the parts that don't exist yet.

## What It Does

| Feature | How |
|---|---|
| Play RSS podcasts | AntennaPod base |
| Play YouTube as podcasts | NewPipe Extractor (pure Java, no native deps) |
| Skip YouTube sponsor segments | SponsorBlock API (free, no auth) |
| Skip RSS ads | On-device fingerprinting (mark once, skip forever) |
| Import from Spotify | OAuth + Podcast Index/iTunes matching |

## Project Structure

```
├── docs/
│   ├── ARCHITECTURE.md         # System design and module specs
│   └── BUILD_WORKFLOW.md       # Build plan with time/token estimates
├── modules/
│   ├── sponsorblock/           # SponsorBlock API client
│   │   └── src/main/kotlin/com/danapodcast/sponsorblock/
│   │       ├── SkipSegment.kt          # Data model for skip segments
│   │       ├── SponsorBlockApi.kt      # Retrofit API client
│   │       └── SponsorBlockRepository.kt  # Caching + skip logic
│   ├── youtube-audio/          # YouTube as podcast source
│   │   └── src/main/kotlin/com/danapodcast/youtubeaudio/
│   │       ├── YouTubeEpisode.kt       # Episode data model
│   │       ├── YouTubeExtractor.kt     # NewPipe Extractor wrapper
│   │       └── YouTubeFeedParser.kt    # Channel/playlist to feed
│   ├── spotify-migration/      # Spotify import tool
│   │   └── src/main/kotlin/com/danapodcast/spotify/
│   │       ├── SpotifyModels.kt        # API data models
│   │       ├── SpotifyApi.kt           # OAuth + API client
│   │       ├── RssMatcher.kt           # Feed matching with confidence scores
│   │       └── MigrationRepository.kt  # Import orchestration
│   └── ad-fingerprint/         # On-device ad detection
│       └── src/main/kotlin/com/danapodcast/adfingerprint/
│           ├── AdFingerprint.kt        # Fingerprint data model
│           ├── AudioFingerprinter.kt   # Spectral fingerprinting engine
│           └── AdDetector.kt           # Matching + auto-skip logic
├── STATUS.md                   # Current build status and next steps
└── README.md                   # This file
```

The AntennaPod base is not in this repo (it's public upstream). Clone it separately:
```
git clone https://github.com/AntennaPod/AntennaPod.git base
```

## Build Status

- [x] Architecture designed
- [x] All 4 modules speced and coded
- [x] Android SDK set up on build PC (Java 21, API 34)
- [x] Emulator configured (Pixel_Test AVD)
- [ ] Base AntennaPod compile verified
- [ ] SponsorBlock integrated
- [ ] YouTube audio integrated
- [ ] Spotify migration integrated
- [ ] Ad fingerprinting integrated
- [ ] UI wiring and testing
- [ ] Release APK

## Building

On the build PC (Windows, PowerShell):
```powershell
cd C:\Users\james\podcast-app\base\
.\gradlew.bat assembleDebug
```

APK output: `base\app\build\outputs\apk\debug\app-debug.apk`

To test on the emulator:
```powershell
C:\Android\Sdk\emulator\emulator.exe -avd Pixel_Test
# Drag the APK onto the emulator window to install
```

## Requirements

- Android SDK (API 34, build-tools 34.0.0)
- Java 21 (Eclipse Temurin)
- Spotify Developer App credentials (for migration feature)
- Podcast Index API key, free at podcastindex.org (for RSS matching)

## Design Decisions

- **Fork, don't reinvent:** AntennaPod handles playback, downloads, and UI. We only build what's missing.
- **On-device fingerprinting:** Ad fingerprints never leave the phone. No server, no tracking.
- **Conservative skipping:** False positives (skipping real content) are worse than false negatives (missing an ad). The confidence threshold defaults to 0.8.
- **Separate Gradle modules:** Each feature is an independent module for clean separation and easier testing.
- **GPL-3.0:** AntennaPod's license requires derivatives to also be GPL-3.0.

## License

AntennaPod base: GPL-3.0. All new modules: GPL-3.0.
