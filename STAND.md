# Braumeister – Stand 25.12.2026

| | |
|---|---|
| Version | 0.5.1, Mod-ID `brewmaster` |
| Spiel | Minecraft 1.21.1, NeoForge 21.1.268, Java 21 |
| Pflicht | **Botanik ab 0.3** (seit 0.5.1), Let's Do Foundation und Farm & Charm ab 1.1, Brewery ab 2.1, Vinery ab 1.5, dazu Architectury |
| Freiwillig angebunden | Ecliptic Seasons, JEI, Jade, Wesen der Fremde |
| Umfang | Bier, Wein, Obstwein, Met, Sekt, Schnaps und Likör, große Geräte mit Pumpen und Antrieb |
| Letzte Änderung am Mod | 25.12.2026 |
| Automatische Tests | alle grün: 84 Tests, mit den echten Mod-Jars ebenfalls 84. Die Tests zur Zucht laufen in Botanik (46) |
| Im Spiel geprüft | **noch nicht**, Testpläne in `testplans/` |

## Neu seit dem Paket vom 22.12.2026 (Version 0.3.0)

| Version | Inhalt | Testplan |
|---|---|---|
| 0.4.1 | Schnaps und Likör: Brennblase, eigene Schnapsflasche, eigene Wirkungen | `welle3-schnaps.md` |
| 0.4.2 | alle Geräte im Stil von Minecraft neu gebaut, Pflanzen vertragen Gnom und Aschkrähe aus „Wesen der Fremde“ | `aussehen-und-fremde.md` |
| 0.4.3 | acht Materialien aus „Wesen der Fremde“ als Zutaten, Braugeräte zählen dort als bewohntes Gebiet | `aussehen-und-fremde.md` |
| 0.4.4 | Bedienfehler behoben, Menüs, Sudkessel und Braubuch überarbeitet. Ein reifendes Fass leert sich nur noch geduckt, beim Nachfüllen mischt sich das Alter nach Menge | `bedienung.md` |
| 0.4.5 | Gärbottich zeigt die Umgebungstemperatur und ob der Aufsatz heizt oder kühlt, Aufsätze reichen bis 30 °C. Ohne Aufsatz ist der Regler gesperrt | `bedienung.md` |
| 0.5.0 | Pflanzen, Zucht, Sorten und Klima gehören jetzt Botanik. Getränke, Geräte und Werte sind unverändert, die Ernte ist normale Ware | `../botanik/testplans/b1-umzug.md` |
| 0.5.1 | Welche Sorten jemand kennt, dazu Klima, Kreuzung und Saatgut, steht jetzt im Herbarium von Botanik. Das Braubuch zeigt nur noch den Geschmack | `../botanik/testplans/b3-herbarium.md` |

## Offen

- Spieltests aller Wellen, von `welle1-bier.md` bis `bedienung.md`.

Vorgeschlagen, noch nicht entschieden:

1. Geräte per Redstone starten
2. Klick im Gerätemenü öffnet die Rezepte in JEI
3. Fortschritte (Advancements)
4. Rückmeldung am Zuchtrahmen
5. Erklärung von °P, EBC und IBU im Spiel
6. Weitere Verbindungen zu „Wesen der Fremde“: Gelée royale als Hefenahrung, Hainblüte für die Pflanzen des Braumeisters, Saatgut vom Wanderer

## Weiterarbeiten

- Zuerst `CLAUDE.md` lesen, dann `README.md` (Spielbeschreibung).
- **Pfad prüfen:** `modpack_mods` in `mod/gradle.properties` zeigt auf `../../../mods`. Das passt, wenn der Mod unter `_tools/brewmaster/` im Ordner des Modpacks liegt. Gegen diese Jars wird kompiliert.
- `werkzeuge/java.sh` sucht Java 21 selbst. Findet es keins, `JAVA_HOME_21` setzen.
- Bauen und testen in `mod/`: `bash werkzeuge/test.sh`, nur kompilieren: `bash werkzeuge/test.sh kompilieren`
- Vorschaubilder fehlen in diesem Paket absichtlich. Bildverweise in den Dokumenten laufen deshalb ins Leere. Die Texturen des Mods sind vollständig dabei.
