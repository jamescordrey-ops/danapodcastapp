# Dana's Podcast App

Android podcast player with YouTube support, ad-skipping, and Spotify migration. Built for Dana.

## What It Does

- **Plays podcasts** from RSS feeds (AntennaPod base)
- **Plays YouTube** channels and playlists as audio podcasts
- **Skips ads** automatically: SponsorBlock for YouTube, on-device audio fingerprinting for RSS (mark an ad once, never hear it again)
- **Migrates from Spotify**: one-tap import of saved shows, matched to RSS feeds

## Project Structure

```
├── docs/
│   ├── ARCHITECTURE.md         # System design and module specs
│   └── BUILD_WORKFLOW.md       # Build plan with time estimates
├── modules/
│   ├── sponsorblock/           # SponsorBlock API client (YouTube ad-skip)
│   ├── youtube-audio/          # NewPipe Extractor wrapper (YouTube as podcast source)
│   ├── spotify-migration/      # Spotify OAuth + RSS feed matching
│   └── ad-fingerprint/         # On-device audio fingerprinting for RSS ads
├── STATUS.md                   # Current project status and next steps
└── README.md                   # This file
```

The AntennaPod base (`base/`) is not in this repo, it's public upstream code. Clone it separately:
```
git clone https://github.com/AntennaPod/AntennaPod.git base
```

## Status

- [x] Architecture designed
- [x] All 4 modules speced and coded (Kotlin)
- [x] Android SDK set up (Java 21, API 34, emulator)
- [x] Project files on build PC
- [ ] Base AntennaPod compile verified
- [ ] Modules integrated (SponsorBlock → YouTube → Spotify → Fingerprinting)
- [ ] UI wiring and testing
- [ ] Release APK for Dana

## Build

On the build PC (Windows):
```powershell
cd C:\Users\james\podcast-app\base\
.\gradlew.bat assembleDebug
```

APK output: `base\app\build\outputs\apk\debug\app-debug.apk`

## Requirements

- Android SDK (API 34, build-tools 34.0.0)
- Java 21
- For Spotify migration: Spotify Developer App credentials
- For RSS matching: Podcast Index API key (free)

## License

AntennaPod base: GPL-3.0. All new modules are also GPL-3.0 to comply.
