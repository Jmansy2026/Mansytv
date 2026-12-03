# MansyTV v0.3.0 — TV, Movies & Series
Independent Android and Android TV IPTV player. No credentials or media bundled; use only content you are authorised to access. The editable provider address and account login are retained from v0.2.

- Live TV category sidebar, search and favourites.
- Direct Xtream API movies and TV series catalogues; series seasons and episode playback.
- Fullscreen video layer with hidden system bars, original aspect ratio retained; Back exits fullscreen.
- Two-hour scrollable XMLTV schedule, programme details and current-time marker; select channel to watch. Guide uses provider data only, with paged channels.
- Media3 playback and standard seek controls for on-demand content.
- Existing M3U support. Movies and series browsing requires an account API.
- Credentials stored in app-private preferences, not encrypted by the app. Prefer HTTPS.

Build with JDK 17, Android SDK 35 and Gradle 8.11.1. CI runs playlist and JVM tests and publishes debug APKs. No device or real provider tests in CI. No DRM, recording, catch-up, or guaranteed support for every codec.