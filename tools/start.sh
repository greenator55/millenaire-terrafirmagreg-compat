#!/bin/bash
# starts the test server and returns once it is ready or has failed
. tools/env.sh; cd "$S/srv/run"; rm -f logs/latest.log console.log
exec "$JB/java" -Xms4g -Xmx8g -XX:+UseG1GC "$@" @libraries/net/minecraftforge/forge/1.20.1-47.4.13/win_args.txt nogui > console.log 2>&1
