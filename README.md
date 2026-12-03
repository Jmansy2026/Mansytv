# MansyTV 0.5.2 — Ultimate Player preview

Independent TV IPTV player, inspired by the usability of established players, not their source code. No media or user credentials bundled. Use authorised streams only.

Live TV, VOD, series, categories, artwork, remote focus outlines, long-press item actions, favourites, scoped recent viewing and resume, configurable buffering, retry, picture fit/zoom/stretch, timeline guide with descriptions and day navigation, standard Xtream account and M3U login. Back exits fullscreen; Menu opens playback options. Guide and catalogue coverage depend on provider.

CI builds the debug APK, runs model tests and gates publication on a fixture-based Android emulator UI smoke test. Physical TV remote navigation, stream quality, live provider and actual codec support still require testing. Up to 15 saved Xtream accounts with switchable profiles, per-account favourites and history. No recording, catch-up playback, multiview or parental controls yet. Credentials stored in app-private preferences, not encrypted by the app; prefer HTTPS. Debug signing may require uninstalling previous build.

Guide search matches upcoming programme titles and channel names, with unique XMLTV display-name fallback for unmatched IDs. Provider/A–Z/Z–A sorting and explicit audio, subtitle and video track selection are available. See BENCHMARK.md for research priorities.

The 0.5.2 interface uses a consistent dark TV theme, dedicated guide navigation, readable category rows, a clock and more prominent fullscreen control. Visual polish still requires physical-TV review.

VOD and series accept common wrapped/indexed JSON responses and retry per category when the provider's bulk catalogue is empty or unavailable. Partial failures are visible and refresh retries them. Provider integration is not verified until tested on the actual account.

## 0.6.0
Guide update in toolbar and guide, XMLTV plus per-stream Xtream EPG fallback, fullscreen D-pad up/down channel switching and left guide shortcut when player controls are hidden, player reuse for live streams, new vector logo and banner and gradient background. Programme availability and actual playback depend on provider and TV. 

## 0.6.1 — Playback integration test
Publication also requires the emulator to download a generated XMLTV guide, match programmes, update via the guide button, decode two synthetic HTTP video streams and switch with the remote D-pad while reusing the player. No real provider credentials or test videos ship in the app. Physical television and subscription provider verification remain separate.
