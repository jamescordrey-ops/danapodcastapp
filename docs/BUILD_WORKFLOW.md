# Podcast App - Build Workflow

## Project: Dana's Podcast Player (Android)

**Base:** AntennaPod (GPL-3.0, open source)
**New features:** YouTube audio, SponsorBlock ad-skip, RSS ad fingerprinting, Spotify migration

---

## Phase 0: Environment Setup

### the khan does:
- [ ] Wait for Android SDK download to finish (C:/Android/Sdk/)
- [ ] Install Java 17+ (if not already installed)
  - Source: https://adoptium.net/ (Temurin 17 LTS)
- [ ] Extract SDK command line tools to `C:/Android/Sdk/cmdline-tools/latest/`
- [ ] Run `sdkmanager` to install:
  - `platform-tools`
  - `platforms;android-34`
  - `build-tools;34.0.0`
- [ ] Set `ANDROID_HOME=C:/Android/Sdk` environment variable
- [ ] Verify: run `sdkmanager --list_installed` in terminal

### Muse does:
- [x] Download SDK command line tools to PC
- [ ] Provide exact extraction + install commands once download completes

**Sources:**
- SDK: https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip
- Java: https://adoptium.net/

**Time estimate:** 30 minutes (mostly download + install)
**Token estimate:** ~2k (mostly commands, minimal reasoning)

---

## Phase 1: Verify Base Build

### the khan does:
- [ ] Clone or receive the project files from Muse
- [ ] Open `~/workspace/podcast-app/base/` in Android Studio (or command line)
- [ ] Run `./gradlew assembleDebug` (Linux/Mac) or `gradlew.bat assembleDebug` (Windows)
- [ ] Confirm APK builds successfully

### Muse does:
- [ ] Package the base project + docs for transfer to the khan's PC
- [ ] Troubleshoot build errors if they occur

**Sources:**
- AntennaPod: https://github.com/AntennaPod/AntennaPod (already cloned)
- Build docs: AntennaPod CONTRIBUTING.md

**Time estimate:** 1-2 hours (first build downloads many dependencies)
**Token estimate:** ~5k (troubleshooting, build log analysis)

---

## Phase 2: SponsorBlock Module

### Muse does:
- [ ] Create Gradle module `sponsorblock/` with:
  - `SponsorBlockApi.kt` - Retrofit interface for the API
  - `SkipSegment.kt` - Data class
  - `SponsorBlockRepository.kt` - Caching + API logic
  - `SponsorBlockPlayer.kt` - ExoPlayer integration (skip/mute logic)
- [ ] Write unit tests for parsing and segment matching
- [ ] Write integration guide for AntennaPod's player

### the khan does:
- [ ] Add module to `settings.gradle`
- [ ] Wire `SponsorBlockPlayer` into AntennaPod's playback service
- [ ] Add settings UI toggles (enable/disable, category selection)
- [ ] Build and test with a known YouTube video

**Sources:**
- SponsorBlock API docs: https://wiki.sponsor.ajay.app/
- API endpoint: `https://sponsor.ajay.app/api/skipSegments`
- Retrofit: https://square.github.io/retrofit/

**Time estimate:** 4-6 hours (Muse: 2-3h coding, the khan: 2-3h integration + testing)
**Token estimate:** ~15k (Kotlin code generation, API integration logic)

---

## Phase 3: YouTube Audio Pipeline

### Muse does:
- [ ] Create Gradle module `youtube-audio/` with:
  - `YouTubeExtractor.kt` - NewPipe Extractor wrapper
  - `YouTubeFeedParser.kt` - Channel/playlist to episode list
  - `YouTubeEpisode.kt` - Data class mapping video → episode
  - Cache layer for stream URLs (Room or in-memory)
- [ ] Write integration guide for adding YouTube as a "feed source"

### the khan does:
- [ ] Add NewPipe Extractor dependency to Gradle
- [ ] Add "Add YouTube Channel" UI in the app
- [ ] Wire YouTube episodes into AntennaPod's episode list
- [ ] Test with real YouTube channels
- [ ] Connect SponsorBlock module (pass videoID → get skip segments)

**Sources:**
- NewPipe Extractor: https://github.com/TeamNewPipe/NewPipeExtractor
- Version: check latest release (v0.24.x as of late 2026)
- Docs: https://teamnewpipe.github.io/documentation/

**Time estimate:** 6-8 hours (Muse: 3-4h coding, the khan: 3-4h integration + testing)
**Token estimate:** ~20k (Kotlin code, extractor API research, integration logic)

---

## Phase 4: Spotify Migration

### Muse does:
- [ ] Create Gradle module `spotify-migration/` with:
  - `SpotifyAuth.kt` - OAuth PKCE flow (AppAuth-Android)
  - `SpotifyApi.kt` - Retrofit interface (`/me/shows`, `/me/episodes`)
  - `RssMatcher.kt` - Podcast Index + iTunes Search matching logic
  - `MigrationRepository.kt` - Orchestrates fetch → match → import
- [ ] Write matching algorithm (name similarity, confidence scoring)
- [ ] Write UI spec for review screen

### the khan does:
- [ ] Register Spotify Developer app at https://developer.spotify.com/dashboard
  - Get Client ID
  - Set redirect URI to `podcastapp://spotify-callback`
- [ ] Add AppAuth-Android dependency
- [ ] Implement OAuth login UI
- [ ] Implement review screen UI (auto-matched / needs review / no match)
- [ ] Test with Dana's actual Spotify account

**Sources:**
- Spotify Web API: https://developer.spotify.com/documentation/web-api
- AppAuth-Android: https://github.com/openid/AppAuth-Android
- Podcast Index API: https://podcastindex.org/api (free key required)
- iTunes Search API: https://developer.apple.com/library/archive/documentation/AudioVideo/Conceptual/iTuneSearchAPI/ (no auth)

**Time estimate:** 8-10 hours (Muse: 4-5h coding, the khan: 4-5h including Spotify dev setup + UI + testing)
**Token estimate:** ~25k (OAuth flow logic, API integration, matching algorithm)

---

## Phase 5: Ad Fingerprinting Engine

### Muse does:
- [ ] Create Gradle module `ad-fingerprint/` with:
  - `AudioFingerprinter.kt` - FFT + spectral peak extraction + hashing
  - `FingerprintDatabase.kt` - Room database for stored fingerprints
  - `AdDetector.kt` - Match new episodes against stored fingerprints
  - `FingerprintWorker.kt` - WorkManager background job
- [ ] Design the FFT windowing and peak detection algorithm
- [ ] Write matching logic with configurable confidence threshold
- [ ] Write unit tests with synthetic audio data

### the khan does:
- [ ] Add JTransforms dependency (pure Java FFT)
- [ ] Add Room database dependency
- [ ] Implement "Mark as Ad" UI (capture current position, adjustable boundaries)
- [ ] Implement fingerprint management UI (view/delete saved fingerprints)
- [ ] Wire auto-skip into playback
- [ ] Test with real podcast episodes (mark ads, verify auto-skip on next episode)

**Sources:**
- JTransforms: https://github.com/wendykierp/JTransforms (pure Java FFT)
- Room: https://developer.android.com/training/data-storage/room
- WorkManager: https://developer.android.com/topic/libraries/architecture/workmanager
- Chromaprint algorithm reference: https://acoustid.org/chromaprint (for algorithm design, not direct use)

**Time estimate:** 12-16 hours (Muse: 6-8h algorithm design + coding, the khan: 6-8h integration + UI + real-world testing)
**Token estimate:** ~35k (DSP algorithm design, Kotlin implementation, database schema, background worker logic)

---

## Phase 6: Integration & Polish

### the khan does:
- [ ] Full app testing (all modules together)
- [ ] UI polish (make it look good for Dana)
- [ ] Battery/performance testing (fingerprinting shouldn't drain battery)
- [ ] Build release APK
- [ ] Install on Dana's phone

### Muse does:
- [ ] Help troubleshoot integration issues
- [ ] Review code for bugs
- [ ] Suggest UI/UX improvements

**Time estimate:** 8-10 hours (mostly the khan testing + polishing)
**Token estimate:** ~10k (troubleshooting, code review)

---

## Summary

| Phase | the khan (hours) | Muse (hours) | Tokens (est.) |
|-------|--------------|--------------|---------------|
| 0: Environment | 0.5 | 0.1 | 2k |
| 1: Verify base | 1-2 | 0.5 | 5k |
| 2: SponsorBlock | 2-3 | 2-3 | 15k |
| 3: YouTube audio | 3-4 | 3-4 | 20k |
| 4: Spotify migration | 4-5 | 4-5 | 25k |
| 5: Ad fingerprinting | 6-8 | 6-8 | 35k |
| 6: Integration | 8-10 | 1-2 | 10k |
| **Total** | **25-33** | **18-23** | **~112k** |

## Token Usage Notes
- Estimates are for Muse's output tokens (code generation, docs, troubleshooting)
- Input tokens (reading your messages, build logs, etc.) add ~30-40% on top
- Realistic total: **~150k tokens** across the entire project
- This will span multiple sessions/days, not one sitting

## Critical Dependencies (the khan must provide)
1. Spotify Developer App credentials (Phase 4)
2. Podcast Index API key - free at https://podcastindex.org/api (Phase 4)
3. Dana's feedback on UI/UX (Phase 6)
4. Real-world testing with actual podcasts (Phases 2-5)

## Risks
- **YouTube extraction breaks**: Google changes things; NewPipe team usually fixes in days, but the app breaks until then
- **Fingerprint false positives**: Skipping real content is worse than missing ads; default to conservative
- **GPL-3.0 license**: If Dana shares the APK with anyone, source must be available (AntennaPod's license requirement)
- **Spotify API changes**: Spotify has been reducing API access; podcast endpoints could be deprecated
