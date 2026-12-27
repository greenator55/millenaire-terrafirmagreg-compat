#!/bin/bash
# starts the test server in a new world with a given add-on jar: try.sh <jar> <world name>
. tools/env.sh; R="$S/srv/run"; for i in $(seq 1 30); do tasklist | grep -qi '^java.exe' || break; sleep 2; done
sed -i "s/^level-name=.*/level-name=$2/" "$R/server.properties"; cp "$1" "$R/mods/tfc-villages.jar"; cp build/tfcv-test.jar "$R/mods/"; rm -f "$R/console.log"; exec bash tools/start.sh
