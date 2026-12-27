#!/bin/bash
# stops the first test server, waits until it is really gone, refreshes the shipped content and starts the newest builds
. tools/env.sh; unset RPORT
pid() { for p in $(tasklist | grep -i '^java.exe' | awk '{print $2}'); do "$S/b/jdk/bin/jcmd.exe" $p VM.command_line 2>/dev/null | grep -q 'Xmx8g' && echo $p; done; }
python tools/rcon.py "save-all flush" >/dev/null 2>&1; python tools/rcon.py stop >/dev/null 2>&1
for i in $(seq 1 60); do [ -z "$(pid)" ] && break; sleep 2; done
[ -n "$(pid)" ] && { echo "server did not stop"; exit 1; }
rm -f "$S/srv/run/console.log"; cp build/tfc-villages.jar build/tfcv-test.jar "$S/srv/run/mods/"
rm -rf "$S/srv/run/millenaire-custom/tfg-compat" "$S/srv/run/defaultconfigs/millenaire-server.toml"
exec bash tools/start.sh
