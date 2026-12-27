#!/bin/bash
# Compiles the add-on against readable names, then renames it to the names Forge uses at run time.
. tools/env.sh; W="$(cygpath -m "$PWD")"; SRC=${1:-src}; NAME=${2:-tfc-villages}; MF=${3:-tfcvillages.mixins.json}
O="$S/b/out-$NAME"; mkdir -p "$O/cls" build; find "$O/cls" -name '*.class' -delete
CP="$S/b/lib/forge-server.jar;$S/b/lib/mc.jar;$S/b/lib/forge.jar;$S/b/lib/millenaire.jar;$S/b/lib/tfgcore.jar;$S/b/out-tfc-villages/cls"
while read -r j; do CP="$CP;$j"; done < <(find "$L" -name '*.jar' | grep -vE 'net/minecraft/server|forge-1.20.1|AutoRenaming|installertools|srgutils/0.4')
printf '%s\n' "-cp" "\"$CP\"" > "$O/args"
find $SRC/java -name '*.java' | sed "s#^#\"$W/#;s#\$#\"#" > "$O/files"
"$JB/javac" -nowarn -proc:none --release 17 -d "$O/cls" "@$O/args" "@$O/files" 2>&1 | grep -v '^Note' | head -60
[ "${PIPESTATUS[0]}" = 0 ] || exit 1
if [ "$MF" = none ]; then printf 'Manifest-Version: 1.0\n' > "$O/mf"; else printf 'Manifest-Version: 1.0\nMixinConfigs: %s\n' "$MF" > "$O/mf"; fi
"$JB/jar" cfm "$O/named.jar" "$O/mf" -C "$O/cls" . -C "$W/$SRC/resources" .
"$JB/java" -jar "$FART" --input "$O/named.jar" --output "$O/$NAME.jar" --map "$S/b/srg2named.tsrg" --reverse --lib "$S/b/lib/mc.jar" --lib "$S/b/lib/forge-server.jar" --lib "$S/b/lib/forge.jar" --lib "$S/b/lib/tfgcore.jar" --lib "$S/b/lib/millenaire.jar" > "$O/fart.log" 2>&1 || { tail "$O/fart.log"; exit 1; }
cp "$O/$NAME.jar" build/; ls -la build/$NAME.jar
python -I tools/linkcheck.py "$S" "build/$NAME.jar"
