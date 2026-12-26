#!/bin/bash
# Prueft an der Kopie einer alten Welt, was nach einem Update von Braumeister uebrig bleibt. Das Original wird nur gelesen.
#   welt.sh "../../../saves/Neue Welt (20)" [alt=neu]    benennt in der Kopie vorher Bloecke um, etwa wild_gagel=getreide
cd "$(dirname "$0")/.." || exit 1
. werkzeuge/java.sh
rm -rf run-welt; mkdir -p run-welt/world build
cp -r "$1/region" run-welt/world/
python -I werkzeuge/welt.py run-welt "$2" || exit 1
printf 'eula=true\n' > run-welt/eula.txt
printf 'server-port=25599\nserver-ip=127.0.0.1\nonline-mode=false\nlevel-type=minecraft\\:flat\nmax-tick-time=-1\n' > run-welt/server.properties
timeout 240 ./gradlew runWeltprobe --console=plain > build/welt.log 2>&1
grep -E 'WELT|: (error|Fehler):|Exception' build/welt.log | sed 's/.*WELT/WELT/' | sort | uniq -c | cut -c1-${3:-900} | head -40
