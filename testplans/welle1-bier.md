# Testplan – Braumeister: Pflanzen züchten, mälzen und Bier brauen (Welle 1)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

## Tests

### 1. Malz herstellen

**Wo:** Malztenne und Darre — **Weg dorthin:** Kreativinventar → Reiter „Braumeister“, beide Geräte aufstellen

- [ ] Wassereimer auf die Malztenne, Weizen einlegen, „Keimen lassen“ klicken
- [ ] Das soll passieren: Im Trog erscheinen Triebe, nach der eingestellten Zeit liegt Grünmalz im Ausgabefeld
- [ ] Grünmalz und Kohle in die Darre legen, Temperatur und Dauer mit den Reglern verstellen
- [ ] Das soll passieren: Die Farbvorschau ändert sich stufenlos, bei hoher Hitze steht dort „verbrennt“, bei wenig Hitze „bleibt zu feucht“
- [ ] „Darren“ klicken: Das Feuer im Ofen brennt, danach liegt Malz in der angezeigten Farbe im Ausgabefeld

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Würze maischen und kochen

**Wo:** Maischbottich und Sudkessel — **Weg dorthin:** beide auf je ein brennendes Lagerfeuer stellen

- [ ] Maischbottich mit Wasser und etwa 16 Malz füllen, „Maischen“ klicken, danach mit der Sudkanne abfüllen
- [ ] Würze in den Sudkessel gießen, Hopfen auf zwei Plätze legen: einmal 100 °C, einmal 78 °C (Zahlen unter dem Platz anklicken)
- [ ] „Kochen“ klicken. Das soll passieren: Die Temperatur steigt und fällt, jede Gabe verschwindet bei ihrer Temperatur
- [ ] Denselben Sud noch einmal nur mit 100 °C kochen: Der Bitterwert (IBU) ist deutlich höher als mit 78 °C

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Hefe fangen und vergären

**Wo:** Fangglas und Gärbottich — **Weg dorthin:** Fangglas neben ein Weizenfeld stellen, Gärbottich in einen Keller

- [ ] Fangglas mit Würze aus der Sudkanne füllen und etwa 10 Minuten in der Nähe bleiben (schneller: `/gamerule randomTickSpeed 100`, danach wieder `3`)
- [ ] Das soll passieren: Im Glas bildet sich Schaum, beim Anklicken erhältst du eine Hefe
- [ ] Gekochte Würze und Hefe in den Gärbottich geben, „Gären lassen“ klicken. Es dauert etwa einen Spieltag (sofort fertig: `/brewmaster fertig` und den Gärbottich anvisieren)
- [ ] Das soll passieren: Das Fenster zeigt die Temperatur und ob sich die Hefe wohlfühlt. Mit einem Kühlaufsatz sinkt die Temperatur
- [ ] Nach dem Gären liegt frische Hefe der nächsten Generation im Feld „geerntete Hefe“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Reifen, benennen, trinken

**Wo:** Reifefass — **Weg dorthin:** Jungbier mit der Sudkanne in das Reifefass gießen

- [ ] Einen Namen eintragen und das Fass mit einem leeren Bierkrug anklicken
- [ ] Das soll passieren: Der Krug zeigt Name, Braumeister, Stil, Alkohol, Güte und Aromen
- [ ] Bier trinken: Die Wirkung passt zum stärksten Aroma, dazu kommt leichte Trunkenheit
- [ ] Ein zweites, anderes Bier trinken: Die neue Wirkung ersetzt die alte, beide zugleich gibt es nicht
- [ ] Bis zu drei Krüge auf einen Tisch stellen: Jeder behält Farbe und Etikett

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Wilde Mischung

**Wo:** Maischbottich und Sudkessel — **Weg dorthin:** wie in Test 2

- [ ] Kürbis, Kartoffeln und Malz maischen, im Sudkessel Chorusfrucht, Honig und Beeren zugeben, zu Ende brauen
- [ ] Das soll passieren: Es entsteht immer ein Bier mit passendem Namen, keine Zutat wird abgelehnt
- [ ] Nach dem Trinken springst du ab und zu ein Stück zur Seite, beim Schleichen nicht

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Pflanzen kreuzen

**Wo:** Feld mit Zuchtrahmen — **Weg dorthin:** reifen Weizen und reife Gerste mit einem Feld Abstand, den Zuchtrahmen dazwischen

- [ ] Etwa 10 Minuten in der Nähe bleiben, bis im Zuchtrahmen ein fertiger Setzling steht (schneller wie in Test 3), dann anklicken
- [ ] Das soll passieren: Du erhältst Saatgut mit vier Werten. Manchmal ist es Roggen
- [ ] Saatgut säen und ernten: Die Pflanze trägt die Farbe ihrer Sorte, die Ernte gibt wieder Saatgut mit denselben Werten
- [ ] Gleiches Saatgut stapelt sich

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Rezeptkarte und Braubuch

**Wo:** Reifefass und Braubuch — **Weg dorthin:** Rezeptkarte in die Hand nehmen, gefülltes Reifefass anklicken

- [ ] Das soll passieren: Die Karte enthält Mischung, Temperaturen und Zeiten
- [ ] Mit der Karte einen leeren Sudkessel anklicken: Die Temperaturen und Zeiten stehen eingestellt
- [ ] Braubuch öffnen: Das Rezept steht unter „Rezepte“, die benutzten Sorten und Hefen sind eingetragen, Unbekanntes steht als „???“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Abschluss

- [ ] Alle Tests durchgeführt
- [ ] Auffälligkeiten notiert und weitergegeben

Freigabe: ____________  Datum: ____________
