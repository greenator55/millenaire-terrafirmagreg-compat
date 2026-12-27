#!/bin/bash
# puts an invulnerable test player on the server: player.sh <x> <y> <z>
python tools/rcon.py "millenaire test spawn-player" "gamemode creative TestPlayer" "millenaire test move $1 $2 $3" | grep -v '^$' | cut -c1-120
