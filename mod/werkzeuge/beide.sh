#!/bin/bash
# Baut einmal und laesst dann beide Testlaeufe gleichzeitig laufen (zusammen etwa eine Minute).
cd "$(dirname "$0")/.." || exit 1
. werkzeuge/java.sh
./gradlew build gametestClasses --console=plain -q 2>&1 | grep -E 'Fehler|error|FAILED' | head -20
bash werkzeuge/test.sh > build/a.txt 2>&1 & A=$!
bash werkzeuge/test.sh kompat > build/b.txt 2>&1 & B=$!
wait $A; EA=$?; wait $B; EB=$?
echo "Ohne andere Mods: $(cat build/a.txt)"; echo "Mit dem Pack: $(cat build/b.txt)"
exit $((EA + EB))
