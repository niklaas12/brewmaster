# Testplan – Braumeister: Sekt und Rüttelpult (Stufe 2d)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

Am besten in einer Testwelt mit OP-Rechten. Flaschen gibt es mit `/brewmaster wein fruchtig 70` und `/brewmaster met blumig 70`, Hefe mit `/brewmaster hefe sekthefe 1`. Warten kannst du mit `/brewmaster fertig <ort>` (Gärung beenden) und `/brewmaster reife <ort> <tage>` (Tage auf der Hefe) abkürzen.

## Tests

### 1. Pult füllen und verkorken

**Wo:** Rüttelpult — **Weg dorthin:** aus 6 Brettern, 2 Stöcken und 1 Welle bauen, in einen kühlen Keller stellen

- [ ] Mit einer Weinflasche in der Hand anklicken: Eine Flasche steckt im Pult und ist außen in ihrer Farbe zu sehen. Geduckt gehen alle auf einmal hinein, höchstens 12
- [ ] Zucker und Sekthefe im Menü einlegen, Regler auf 24 g, „Verkorken“ drücken
- [ ] Das soll passieren: Der Knopf zählt die Zeit herunter. Flaschen lassen sich nicht mehr herausnehmen, auch nicht mit einem Trichter
- [ ] Ein Bier und ein fertiger Sekt passen nicht in das Pult

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Rütteln

**Wo:** dasselbe Pult nach der Gärung — **Weg dorthin:** warten oder `/brewmaster fertig <ort>`

- [ ] Rechtsklick mit leerer Hand: Es klirrt, Jade zeigt „Gerüttelt 1 von 4“
- [ ] Gleich noch einmal klicken: Es öffnet sich das Menü, der Zähler bleibt stehen
- [ ] Am nächsten Tag geht es wieder, nach viermal ist der Sekt klar

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Öffnen und trinken

**Wo:** dasselbe Pult — **Weg dorthin:** etwa 10 Tage auf der Hefe liegen lassen oder `/brewmaster reife <ort> 10`

- [ ] Geduckt mit leerer Hand anklicken: Es knallt, du hältst eine Flasche Sekt. Carry On hebt das Pult dabei nicht hoch
- [ ] „Degorgieren“ im Menü öffnet alle übrigen Flaschen auf einmal
- [ ] Auf dem Etikett stehen Druck, Tage auf der Hefe und der Grundwein. Die Güte ist höher als beim Wein davor
- [ ] Trinken: Zur Wirkung des Weins kommt kurz „Party-Starter“. Jeder Treffer gegen ein Monster sprüht bunte Funken

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Zu viel Zucker

**Wo:** zweites Rüttelpult — **Weg dorthin:** ein paar einfache Flaschen einlegen

- [ ] Regler auf 40 g stellen: Der Druck steht rot da, darunter, wie viele Flaschen platzen
- [ ] Trotzdem verkorken und gären lassen: Die Flaschen platzen mit einem Knall, du verlierst keine Herzen, danach ist das Pult leer und wieder offen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Pét-Nat

**Wo:** Rüttelpult — **Weg dorthin:** wie Test 1, aber Regler auf 12 g

- [ ] Nach der Gärung nicht rütteln und sofort öffnen: Trockener Wein wird zu „Pét-Nat“, auf dem Etikett steht „Hefetrüb“, die Güte ist nicht gesunken
- [ ] Dasselbe mit 24 g: Der Sekt ist trüb und hat deutlich weniger Güte

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Antrieb

**Wo:** Rüttelpulte in einer Reihe nebeneinander — **Weg dorthin:** Stirlingmotor mit Feuer darunter, eine Welle an die linke oder rechte Seite des ersten Pults

- [ ] Alle Pulte der Reihe rütteln nach der Gärung von selbst, ohne Rechtsklick
- [ ] Welle entfernen: Sie hören auf

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Neustart und Umzug

**Wo:** verkorktes Pult mit Flaschen — **Weg dorthin:** wie Test 1

- [ ] Server neu starten: Flaschen, Zeit und Zähler sind unverändert
- [ ] Pult abbauen und wieder aufstellen: Die Flaschen sind noch darin

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Braubuch und JEI

**Wo:** Braubuch und JEI — **Weg dorthin:** Braubuch öffnen, links ganz nach unten scrollen

- [ ] Das Kapitel „Sekt“ ist lesbar und stimmt mit dem Erlebten überein
- [ ] JEI zeigt beim Rüttelpult den Weg vom Wein zum Sekt

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Abschluss

- [ ] Alle Tests durchgeführt
- [ ] Auffälligkeiten notiert und weitergegeben

Freigabe: ____________  Datum: ____________
