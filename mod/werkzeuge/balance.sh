#!/bin/bash
# Balance-Pruefung ohne Spiel (gradlew balance), nach daten.py. Volles Protokoll: mod/build/balance.log
cd "$(dirname "$0")/.." || exit 1
. werkzeuge/java.sh
PYTHONIOENCODING=utf-8 python werkzeuge/daten.py || exit 1
mkdir -p build
./gradlew balance --console=plain -q > build/balance.log 2>&1
grep -vE "^\s+at |^Hinweis|StatusConsole" build/balance.log | cut -c1-${1:-300} | head -70
