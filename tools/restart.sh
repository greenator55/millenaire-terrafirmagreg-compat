#!/bin/bash
# stop the test server, install the newest build, start again (runs until the server exits)
. tools/env.sh; python tools/rcon.py "save-all flush" stop >/dev/null 2>&1
for i in $(seq 1 40); do tasklist | grep -qi '^java.exe' || break; sleep 2; done
rm -f "$S/srv/run/console.log"; cp build/tfc-villages.jar build/tfcv-test.jar "$S/srv/run/mods/"; exec bash tools/start.sh
