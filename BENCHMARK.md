# MansyTV competitive research and product backlog
Reviewed public feature descriptions on 3 December 2026. Not hands-on performance testing.

- TiviMate (https://tivimate.com/ and https://play.google.com/store/apps/details?id=ar.tvplayer.tv): guide-first viewing, catch-up, recording, multiview.
- Sparkle (https://www.sparkleplayer.com/): guide, sorting and hiding, track selection, timeshift, programme search, recording, multiview, VOD, themes, remote customization and sleep timer.
- Televizo (https://play.google.com/store/apps/details?id=com.ottplay.ottplay): multiple playlists, search, catch-up, favourites, track selection and parental controls.
- Android TV (https://developer.android.com/training/tv/get-started/navigation and https://developer.android.com/develop/adaptive-apps/quality-guidelines/tv-app-quality): D-pad focus, legibility, predictable back navigation and media control.

## Priorities
1. Preserve login; improve guide matching/search and browsing; explicit track controls; test using fixtures and Android emulator. v0.5 implements these.
2. TV-first navigation and design; category hide/reorder; cached catalogue and EPG with refresh timestamps; next episode; diagnostics without credentials; large catalogue and physical remote testing.
3. Provider-supported catch-up, PIN parental controls, sleep timer, backup/restore without credentials.
4. Recording and local timeshift (permissions, storage, foreground service, lawful recording and stream formats), multiview (connection and decoder limits), automatic frame-rate switching. Prototype and test independently.

Release acceptance: compile, unit tests, Android fixture smoke test, physical TV sign-in/playback/navigation verification. Actual device and provider verification are separate from CI. Keep versioned APK and original Downloader URL. No proprietary code or bundled credentials.
