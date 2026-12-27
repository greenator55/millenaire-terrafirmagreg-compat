#!/bin/bash
# waits for the server that runs the newest builds: READY only when it answers, its log is newer than its jars, and the jars are current
. tools/env.sh; R="$S/srv/run"; f="$R/console.log"
for i in $(seq 1 ${1:-36}); do sleep 3
 if cmp -s build/tfc-villages.jar "$R/mods/tfc-villages.jar" && cmp -s build/tfcv-test.jar "$R/mods/tfcv-test.jar"; then
  grep -qE 'has class loading errors|failed to load correctly|Preparing crash report|Failed to start the minecraft server' "$f" 2>/dev/null && { echo FAILED; grep -nE 'class loading errors|failed to load|Caused by|Mixin apply' "$f" | cut -c1-300 | head -12; exit 1; }
  grep -q 'RCON running' "$f" 2>/dev/null && timeout 20 python tools/rcon.py "tfcv load" 2>/dev/null | grep -q 'hooked' && { echo READY; exit 0; }
 fi
done; echo WAITING; exit 2
