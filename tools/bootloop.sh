#!/bin/bash
. tools/env.sh; f="$S/srv/run/console.log"
for n in 1 2 3 4 5 6 7 8; do
  python -I tools/dropclient.py "$S"; bash tools/start.sh & p=$!
  while kill -0 $p 2>/dev/null; do sleep 3; grep -q 'RCON running' "$f" 2>/dev/null && { echo "READY after $n"; wait $p; exit 0; }; done
  grep -qE 'has class loading errors|failed to load correctly' "$f" || { echo "other failure"; tail -5 "$f"; exit 1; }
done
