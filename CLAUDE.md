# Braumeister – Hinweise für Arbeiten am Mod

Mod-ID `brewmaster`, Paket `fantasyserver.brewmaster`, NeoForge 21.1.268, Java 21. Spielbeschreibung: [README.md](README.md). Kein Git-Repo.

## Regeln

- **Erzeugte Dateien nie von Hand ändern.** Alles unter `mod/src/main/resources/{data,assets}` kommt aus `mod/werkzeuge`:
  - `daten.py`: Brauprofile der Sorten, Zutaten, Hefen, Stile, Wirkungen, Tags, Rezepte, Sprachdateien
  - `texte.txt`: feste Texte, `schluessel | deutsch | englisch`, danach `daten.py` ausführen
  - `bilder.py`: Texturen, `modelle.py`: Blockstates und Modelle, `kleingeraete.py`: kleine Geräte und Rüttelpult, `anlage.py`: große Geräte, bewegte Teile, Rohre und Antrieb (beide laufen über `modelle.py`)
- **Pflanzen, Zucht, Klima und Sorten gehören Botanik** (`_tools/botanik`, Pflichtmod seit 0.5.0). Braumeister ergänzt nur das Brauprofil einer Sorte (`data/botanik/brewmaster/brauprofil/<sorte>.json`). Nach Änderungen an Botanik dort `gradlew build` ausführen, dieses Projekt bindet die zuletzt gebaute Jar ein.
- Alte Schlüssel `brewmaster:sorte/…` übersetzt `Zutaten.SCHLUESSEL` beim Lesen. Neue Felder mit Schlüsseln müssen ihn statt `ResourceLocation.CODEC` benutzen.
- Gibt eine Pflanze im Zuchtrahmen den Einschlag einer Zutat, steht sie als `pflanzen` in `daten.py` und wird zu `botanik/fremdpflanze/zutat/<name>.json`.
- Java-Quellen nur in ASCII (ae, oe, `\uXXXX`), Klammern auf eigener Zeile, deutsche Bezeichner. Umlaute nur in Texten.
- Die Rechnung in `gebraeu/` kennt keine Welt. Neue Regeln gehören dorthin und bekommen einen Test in `RechnerTests`.
- Balance: Stärke kommt nur aus der Güte. Nach jeder Änderung an Zahlen `balance.sh` ausführen.
- **Stil wie Minecraft** (Vorgabe des Users): gerade Quader auf ganzen Pixeln, keine Rundungen oder Achtecke. Texturen aus dem Spiel direkt verwenden (`minecraft:block/…`: Fass, Fichtenbretter, Kupfer, Amboss, Ziegel). Eigene Bilder nur, wo es nichts Passendes gibt, in den Farben von `HOLZ`, `EISEN`, `KUPFER`, `MESSING` und fein gemasert (`koernung`, `dauben`). Graue Lagen (`_f`) färbt das Spiel nach der Sorte ein.
- Schmale Blöcke (Rohre, Wellen, Geräte) brauchen `forceSolidOn`, sonst spült fließendes Wasser sie weg.
- Modellteile dürfen nur von −16 bis 32 reichen, sonst lädt das ganze Modell nicht. Große Geräte schneidet `anlage.py` deshalb in 27 Teile. Behälter baut `rund()` aus geraden Quadern, große mit einer Stufe an den Ecken (`kerbe`).
- Bildausschnitte (`uv`) müssen in 0 bis 16 bleiben, sonst erscheint das nächste Bild im Atlas (in der Vorschau unsichtbar). `pruefe.py` meldet das.
- Testplätze (`platz`) nicht überbauen: Ohne freien Himmel gilt der Ort als Keller. Hallen für große Aufbauten stehen abseits (`AnlageTests.halle`).
- Die Art des Getränks folgt nur aus der Mischung (`Herkunft.art()`), nie aus dem Gerät. Regeln je Art gehören in `Getraenkeart` und `Braurechner`.
- Honig ist immer Klasse 2 (`klasse` in `daten.py`). Nichts darf mit einfachen Zutaten Stufe III erreichen, feste Boni auf die Güte deshalb vermeiden.
- Trauben sind Sorten, nicht Zutaten. Die Lese (kommt als `botanik:guete` an der Ernte, steht dann in der `Ware`) hängt nur an eigenen Reben und ändert Zucker und Aroma, nie direkt die Güte.
- Sekt (`Sektrechner`, `Perlage` in den `Weinwerten`) entsteht nur im Rüttelpult aus fertigen Flaschen. Stile mit `perlt` gelten nur für ihn, alle anderen nie. Er erreicht Stufe III nur, wenn der Grundwein sie schon hatte: Das Hefelager gibt sonst einfachem Met zu viel.
- Schnaps ist ein Sud in Phase `GEBRANNT` mit `Brand` im Rezept, `Herkunft` bleibt die des Grundgetränks (`basis` im Stil). Stile mit `art='schnaps'` gelten nur für ihn. Die Dauer rechnet mit höchstens 15 % Alkohol.
- Bitterstoffe gehen beim Brennen kaum über: Bitterer Schnaps entsteht nur durch Kräuter im Reifefass.
- Wirkungen nur aus Minecraft, dem eigenen Mod oder einer Pflichtmod. Ausnahme: Eigenheiten von Zutaten aus „Wesen der Fremde“ dürfen deren Wirkungen nutzen, fehlt der Mod, fehlt auch die Zutat. Candlelight ist keine Pflicht. „Verbrennung“ der Brewery zündet zufällig Lebewesen in der Nähe an, deshalb nicht verwenden.
- Geräte mit der Geste „geduckt und leere Hand“ gehören in den Tag `carryon:block_blacklist` (in `daten.py`), sonst hebt Carry On sie auf.
- Neue Wertegrenzen in Stilen brauchen einen Text `wert.brewmaster.<name>`, `pruefe.py` meldet fehlende.
- Effekte von Herbal Brews nicht verwenden: „Wild“ und „Balance“ sind zu stark, „Glück“ kann nach dem Ablauf hängen bleiben.
- Vinery ist Pflicht (leere Weinflasche, Wirkungen, Trauben). Die Jars der Mods holt `gradle.properties` über `modpack_mods` aus `mods/` der Instanz.
- „Wesen der Fremde“ läuft in `test.sh kompat` mit (zuletzt gebaute Jar aus `docs/fremde`). `FremdeTests` spricht ihre Klassen über Reflexion an.
- Menüs (`GeraetMenu.BREITE` × `HOEHE` = 240 × 210, Braubuch 400 × 224): Schrift immer in Originalgröße, Farben aus `Zeichner` (Kontrast mindestens 4,5). `Zeichner.passend` verkleinert nur im Notfall, `sicht.sh` (und `sicht.sh en_us` für Englisch) meldet jeden Text unter 80 % als „SICHT: Schrift“. Ist ein Grund (`hindernis.brewmaster.…`) zu lang für den Startknopf, braucht er eine Kurzfassung `knopf.brewmaster.…`. Die größte GUI-Größe lässt nur 240 Punkte Höhe.
- Komparator: `signal()` rechnet, `signalisiere()` meldet es an alle 27 Teile. Der Zustand `AN` steht am Kern und an `OBEN_MITTE` (dort dampft es).
- Lehnt ein Gerät etwas ab, bekommt der Spieler immer einen Grund (`hindernis()` oder `GeraetBlock.melde`). `BedienTests` prüft die Meldungen am ausgehenden Paket.
- Die fertige Jar erst nach `mods/` kopieren, wenn der User es sagt.

## Werkzeuge (in `mod/werkzeuge`, Python mit `PYTHONIOENCODING=utf-8`)

| Aufruf | Zweck |
|---|---|
| `pruefe.py` | Sekundenschnell: fehlende Modelle, Texturen, Texte, Sorten ohne Brauprofil |
| `test.sh kompilieren` | nur kompilieren |
| `test.sh` | bauen und GameTests |
| `beide.sh` | baut und startet beide Testläufe gleichzeitig, etwa eine Minute |
| `welt.sh "<Welt>" [alt=neu]` | öffnet Chunks aus der **Kopie** einer alten Welt und zeigt, was von Braumeister übrig ist |
| `./gradlew build`, danach `test.sh` und `test.sh kompat` gleichzeitig | spart Zeit. Ohne vorheriges Bauen stören sich die Läufe. Mit `BUILD SUCCESSFUL` prüfen, dass wirklich gebaut wurde |
| `java.sh` | sucht JDK 21, wird von den Skripten eingebunden. Vor direktem `./gradlew` mit `. werkzeuge/java.sh` laden |
| `test.sh kompat` | GameTests mit den echten Jars der angebundenen Mods. Zählt nur, wenn eine Testzahl erscheint |
| `balance.sh` | würfelt Tausende Mischungen, prüft Grenzen und Vielfalt |
| `sicht.sh` | startet das Spiel **unsichtbar**, öffnet alle Bildschirme, Bilder in `mod/run-client/screenshots` |
| `SICHT=herbarium sicht.sh` | nur das Herbarium von Botanik |
| `bogen.py`, `vorschau_bloecke.py` | Vorschaubilder in `bilder/` ohne Spiel |

## Aufbau

`zutat` Profile, `hefe` Stämme und Fangglas, `gebraeu` Rechnung (`Getraenkeart` Bier, Wein, Obstwein, Met oder Schnaps, `Herkunft` Zucker je Quelle und Rotanteil, `Kelterrechner` Most, `Sektrechner` Flaschengärung, `Brennrechner` Schnaps), `geraet` die neun Geräte (`Ruettelpult` hat zwei Phasen: gären, dann auf der Hefe) und `Saft` (fertiger Most aus Vinery-Flaschen), `anlage` große Geräte, Rohre, Ventil und Pumpe, `antrieb` Wasserrad, Stirlingmotor, Wellen und Getriebe (`Triebwerk` verteilt die Kraft, nur bei Änderungen und alle 200 Ticks), `getraenk` Krug und Wirkung, `braubuch` Wissen und Rezeptkarte, `kompat` JEI und Jade, `client` Oberfläche, `befehl`.

Zutaten haben Schlüssel: `botanik:sorte/<x>`, `brewmaster:zutat/<x>` oder `<mod>:item/<x>` für abgeleitete Lebensmittel.

## Offen

**Version 0.5.1:** Welche Sorten jemand kennt, weiß das Herbarium von Botanik (`Wissen.fuerBuch`). `Wissen.sorten` am Spieler ist nur noch für alte Spielstände da und zieht beim Anmelden um.

**Version 0.5.0:** Zucht nach Botanik ausgelagert, Einzelheiten in [../botanik/STAND.md](../botanik/STAND.md). Spieltest offen ([testplan](../botanik/testplans/b1-umzug.md)).

**Welle 2 ist fertig gebaut** (Version 0.3.0, Plan und Abweichungen in [plaene/welle2-wein-met.md](plaene/welle2-wein-met.md)): 2a Wein und Kelter, 2b Met, 2c Rebsorten und Lese, 2d Sekt.

**Welle 3 (Schnaps) ist fertig gebaut** (Version 0.4.0, Plan und Abweichungen in [plaene/welle3-schnaps.md](plaene/welle3-schnaps.md)). Alle Spieltests der drei Wellen und der großen Anlage stehen aus (`testplans/`).

**Version 0.4.5:** Gärbottich zeigt `umgebung()` und die Wirkung des Aufsatzes (`aufsatz()`), Aufsätze reichen bis 30 °C, ohne Aufsatz ist der Regler gesperrt (Rückmeldung des Users aus dem Spieltest).

**Version 0.4.4:** Bedienfehler behoben, Menüs, Sudkessel und Braubuch überarbeitet ([testplans/bedienung.md](testplans/bedienung.md), Spieltest offen). Noch nicht gebaute Ideen: Start per Redstone, JEI-Klick im Gerätemenü, Fortschritte, Erklärung von °P, EBC und IBU.
