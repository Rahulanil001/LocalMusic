# Local Music Player (Android)

Plays the songs stored on your phone. No internet, no accounts, no external APIs.

## Open and run
1. Install Android Studio (Koala 2024.1 or newer).
2. File > Open > select this `LocalMusic` folder.
3. Let Gradle sync (it downloads dependencies once; accept any prompt to use/upgrade the Gradle wrapper).
4. Run on a real phone (USB debugging on) or an emulator with some audio files added.

## Browser Preview
You can preview and test the UI directly in any modern browser without an Android emulator:
- Open `preview/index.html` directly in your browser, or run `node preview/server.js` and visit `http://127.0.0.1:4173`.
- Includes interactive **Songs / Favorites / Albums / Folders** views, **Full Player** with dynamic album-art color gradients, live **5-band Web Audio Equalizer & Bass Boost**, **Sleep Timer**, **Playing Queue**, Light/Dark theme toggle, and a **Load Local Audio** button to test with your own MP3/WAV/OGG files.

## Features
- Scans all music on the device through MediaStore
- Search by title, artist, or album, and sort by Title, Artist, Duration, or Recent
- **Songs, Favorites, Albums, and Folders** tabs
- **Favorites** with persistent storage, heart animations, and dedicated Liked Songs view
- **Equalizer & Audio FX** with presets, 5-band graphic EQ curve, Bass Boost, and Surround Virtualizer
- **Sleep Timer** with presets, custom duration, end-of-track stop, and 10-second audio fade-out
- Background playback with notification, lock-screen, and Bluetooth controls
- Floating Mini Player + immersive Full-Screen Player with dynamic album-art gradients and Queue sheet
- Shuffle and repeat (off / all / one), pauses on calls and when headphones are unplugged

## Files
- `Song.kt`            song model and MediaStore loader
- `AppPreferences.kt`  persistent favorites, sort order, and audio settings
- `AudioEngine.kt`     hardware Equalizer / BassBoost / Virtualizer and Sleep Timer engine
- `PlaybackService.kt` ExoPlayer inside a MediaSessionService
- `MainActivity.kt`    connects to the service, edge-to-edge setup
- `Theme.kt`           Obsidian Dark / Pearl Light color schemes and typography
- `Components.kt`      album art loader, dynamic palette extraction, animated indicators
- `Sheets.kt`          Equalizer, Sleep Timer, and Queue modal sheets
- `PlayerUiState.kt`   syncs player & queue state into Compose
- `MusicApp.kt`        library tabs, Mini Player, and Full Player UI
- `preview/index.html` standalone interactive browser preview

## Build without Android Studio
Push this project to a GitHub repository. The workflow in `.github/workflows/build.yml`
builds the APK automatically. Download it from the repo's Actions tab > latest run > Artifacts.
