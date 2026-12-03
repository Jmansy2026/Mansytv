# MansyTV — Android IPTV player (0.1.0)

An independent, early-stage Android/Android TV IPTV player. No channels, subscriptions, or copyrighted streams are included. Use only streams you are authorised to access.

## Features
- M3U URL or local playlist; Xtream-style login via provider M3U endpoint.
- Channel groups, search, favourites, and next/previous controls.
- AndroidX Media3 live playback (HLS, DASH, supported progressive formats).
- XMLTV (including gzip) now/next programme data; not a full time-grid guide.
- Landscape and portrait layouts, fullscreen, focusable TV controls.

## Build
Open in Android Studio with JDK 17 and Android SDK 35, or use Gradle 8.11.1: `gradle assembleDebug`. Output: `app/build/outputs/apk/debug/app-debug.apk`. Run `bash tests/run.sh` for playlist parser tests.

## Privacy and limitations
Playlist and guide URLs may include credentials and are stored in app-private storage, not encrypted by this app. HTTP is permitted for legacy providers; prefer HTTPS. Do not commit credentials or private playlists. No recording, catch-up, DRM or full EPG grid. APK compilation, playback and remote navigation have not been verified on a device.
