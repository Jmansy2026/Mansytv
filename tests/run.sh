#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
OUT=$(mktemp -d)
trap 'rm -rf "$OUT"' EXIT
javac -d "$OUT" app/src/main/java/com/mansytv/player/Playlist.java tests/PlaylistTest.java
java -cp "$OUT" PlaylistTest
