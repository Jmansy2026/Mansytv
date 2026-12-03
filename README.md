# MansyTV — Android IPTV player (0.2.0)

An independent, early-stage Android/Android TV IPTV player. No channels, subscriptions, or copyrighted streams are included. Use only streams you are authorised to access.

## Features
- Direct Xtream-style username/password account login using player_api.php authentication, live categories and live streams; M3U URL or local playlist still optional. No service or credentials are bundled. Enter server address once; account details are saved in app-private preferences.
- Channel groups, search, favourites, and next/previous controls.
- AndroidX Media3 live playback (HLS, DASH, supported progressive formats).
- XMLTV (including gzip) now/next programme data; not a full time-grid guide.
- Landscape and portrait layouts, fullscreen, focusable TV controls.

## Build
Open in Android Studio with JDK 17 and Android SDK 35, or use Gradle 8.11.1: `gradle assembleDebug`. Output: `app/build/outputs/apk/debug/app-debug.apk`. Run `bash tests/run.sh` for playlist parser tests.

## Privacy and limitations
Playlist and guide URLs may include credentials and are stored in app-private storage, not encrypted by this app. HTTP is permitted for legacy providers; prefer HTTPS. Do not commit credentials or private playlists. No recording, catch-up, DRM or full EPG grid. Direct account compatibility and playback have not been tested on a real provider or device. This is an independent player, not a rebranded 4KSTRONG APK. No proprietary login protocols or VOD/series support in this version.
