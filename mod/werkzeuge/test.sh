#!/bin/bash
# Baut den Mod und fuehrt die GameTests aus. Gibt nur das Ergebnis und echte Fehler aus.
#   test.sh            einmal bauen und testen (etwa 1,5 Minuten)
#   test.sh 3          dreimal, um wacklige Tests zu finden
#   test.sh kompilieren   nur kompilieren (schnell)
#   test.sh kompat     mit den echten Jars der Mods, an die brewmaster andockt
# Volles Protokoll: mod/build/test.log, test-kompat.log (beide Laeufe duerfen gleichzeitig laufen,
# nach Codeaenderungen aber erst einmal "./gradlew build", sonst bauen sie sich gegenseitig in die Quere)
cd "$(dirname "$0")/.." || exit 1
. werkzeuge/java.sh
mkdir -p build
LOG=build/test${1:+-$1}.log
if [ "$1" = "kompilieren" ]; then
    ZIEL="compileJava compileGametestJava"; N=1
elif [ "$1" = "kompat" ]; then
    ZIEL="runGameTestServerKompat"; N=1
else
    ZIEL="build runGameTestServer"; N=${1:-1}
fi
SCHLECHT=0
for ((i = 1; i <= N; i++)); do
    ./gradlew $ZIEL --console=plain > $LOG 2>&1; ENDE=$?
    # Startet der Server gar nicht erst, meldet Gradle trotzdem Erfolg: Ohne bestandene Tests ist der Lauf gescheitert
    if [ $ENDE = 0 ] && { [ "$1" = "kompilieren" ] || grep -qE 'All [0-9]+ required tests passed' $LOG; }; then
        echo "Lauf $i: OK $(grep -oE 'All [0-9]+ required tests passed' $LOG)"
    else
        SCHLECHT=1
        echo "Lauf $i: FEHLER"
        # Compilerfehler samt Codezeile, fehlgeschlagene Tests, ungueltige Daten
        grep -E -A1 '\.java:[0-9]+: (error|Fehler)' $LOG | sed 's|.*fantasyserver[\\/]brewmaster[\\/]||' | cut -c1-260 | head -40
        grep -E 'failed at' $LOG | sed -E 's/.*Reporter\]: //; s/ failed at [-0-9, ]+!/:/' | cut -c1-300 | head -20
        grep -E "Couldn't parse|Parsing error|Failed to (load|parse)" $LOG | grep -i brewmaster | cut -c1-300 | head -10
        grep -A4 'Loading errors encountered' $LOG | cut -c1-250 | head -8
        grep -qE 'failed at|: (error|Fehler)|Loading errors' $LOG || grep -vE '^\s+at |Warnung' $LOG | tail -15 | cut -c1-250
    fi
done
exit $SCHLECHT
