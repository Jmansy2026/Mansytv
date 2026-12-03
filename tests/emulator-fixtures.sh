#!/usr/bin/env bash
set -euo pipefail
fixtures="$(mktemp -d)"
pid=""
cleanup() { if [ -n "$pid" ]; then kill "$pid" 2>/dev/null || true; fi; rm -rf "$fixtures"; }
trap cleanup EXIT
# Original synthetic test material; no third-party media or provider credentials.
ffmpeg -hide_banner -loglevel error -y -f lavfi -i 'testsrc2=size=320x180:rate=25' -f lavfi -i 'sine=frequency=440:sample_rate=44100' -t 12 -c:v libx264 -profile:v baseline -pix_fmt yuv420p -preset ultrafast -c:a aac -movflags +faststart "$fixtures/one.mp4"
ffmpeg -hide_banner -loglevel error -y -f lavfi -i 'color=c=blue:size=320x180:rate=25' -f lavfi -i 'sine=frequency=660:sample_rate=44100' -t 12 -c:v libx264 -profile:v baseline -pix_fmt yuv420p -preset ultrafast -c:a aac -movflags +faststart "$fixtures/two.mp4"
python3 - "$fixtures" <<'PY'
import datetime as d
import pathlib, sys
p=pathlib.Path(sys.argv[1])
now=d.datetime.now(d.timezone.utc)
def ts(t): return t.strftime("%Y%m%d%H%M%S +0000")
a,b,c=(ts(now+d.timedelta(minutes=m)) for m in (-30,30,90))
p.joinpath("guide.xml").write_text(f"""<?xml version="1.0" encoding="UTF-8"?>
<tv><channel id="fixture.one"><display-name>Fixture One</display-name></channel><channel id="fixture.two"><display-name>Fixture Two</display-name></channel>
<programme channel="fixture.one" start="{a}" stop="{b}"><title>Fixture Morning Show</title><desc>Controlled XMLTV test</desc></programme>
<programme channel="fixture.one" start="{b}" stop="{c}"><title>Fixture Next Show</title></programme>
<programme channel="fixture.two" start="{a}" stop="{b}"><title>Fixture Sports</title></programme></tv>""")
PY
python3 -m http.server 8765 --bind 127.0.0.1 --directory "$fixtures" > /tmp/mansytv-fixture-server.log 2>&1 &
pid=$!
for i in $(seq 1 20); do if curl -fsS http://127.0.0.1:8765/guide.xml >/dev/null; then break; fi; sleep 1; done
curl -fsS http://127.0.0.1:8765/guide.xml >/dev/null
gradle --no-daemon connectedDebugAndroidTest
