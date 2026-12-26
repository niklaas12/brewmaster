#!/bin/bash
# Sichtpruefung: startet das Spiel unsichtbar (verstecktes Fenster, ohne Ton), baut Geraete und Felder auf, oeffnet alle
# Bildschirme und beendet sich selbst. "sicht.sh en_us" prueft die englischen Texte. "SICHT=herbarium sicht.sh" zeigt nur das Herbarium von Botanik. Dauer etwa 1,5 Minuten. Bilder: mod/run-client/screenshots, Protokoll: mod/build/sicht.log
cd "$(dirname "$0")/.." || exit 1
. werkzeuge/java.sh
mkdir -p run-client/config build
rm -rf run-client/saves/sicht run-client/screenshots
printf '%s\n' 'earlyWindowControl = false' 'maxThreads = -1' 'versionCheck = false' > run-client/config/fml.toml
printf '%s\n' 'version:3955' "lang:${1:-de_de}" 'guiScale:2' 'maxFps:30' 'renderDistance:4' 'simulationDistance:5' 'pauseOnLostFocus:false' 'onboardAccessibility:false' 'tutorialStep:none' \
    'soundCategory_master:0.0' 'enableVsync:false' 'narrator:0' 'skipMultiplayerWarning:true' 'joinedFirstServer:true' 'graphicsMode:1' > run-client/options.txt
timeout 420 ./gradlew runClient -Psicht="${SICHT:-1}" --console=plain > build/sicht.log 2>&1
grep -E 'SICHT:|: (error|Fehler):|Mixin apply.*failed|Missing (textures|model)|Unable to load model|FileNotFoundException|Unable to resolve texture' build/sicht.log | grep -iE 'SICHT|brewmaster|error|Fehler' | sort | uniq -c | cut -c1-260 | head -30
ls run-client/screenshots 2> /dev/null | wc -l
