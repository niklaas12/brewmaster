# Testplan – Braumeister 0.4.5: Bedienung der Geräte und Braubuch

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

## Tests

### 1. Reifendes Fass und leere Sudkanne

**Wo:** Reifefass — **Weg dorthin:** Reifefass aufstellen, mit einer Sudkanne Jungbier einfüllen, im Menü einen Holzstamm einlegen und „Zugeben“ klicken

- [ ] Das Fass mit einer leeren Sudkanne anklicken: Es erscheint „Das Fass reift schon. Geduckt klicken leert es trotzdem“, das Bier bleibt im Fass
- [ ] Geduckt anklicken: Die Kanne ist voll, das Fass leer
- [ ] Frisches Jungbier ohne Holz einfüllen und gleich mit der leeren Kanne anklicken: Es kommt ohne Ducken zurück

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Reifefass nachfüllen und umstellen

**Wo:** Reifefass — **Weg dorthin:** Reifefass mit Jungbier füllen. Älter machen: `/brewmaster reife` eingeben, das Fass anvisieren, mit der Tabulatortaste den Ort übernehmen und dahinter `8` schreiben (OP-Rechte nötig)

- [ ] Bis auf einen Krug auszapfen und mit einer vollen Sudkanne nachfüllen: Im Menü steht ein deutlich kleinerer Tag als vorher
- [ ] Das gefüllte Fass abbauen und woanders aufstellen: Auf der Tafel vorn stehen wieder Kreidestriche

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Fass nimmt nichts mehr an

**Wo:** Menü des Reifefasses — **Weg dorthin:** gefülltes Reifefass anklicken

- [ ] Einen Holzstamm zugeben, dann einen zweiten einlegen: Auf dem Knopf steht „Holz ist drin“, beim Darüberfahren „Es liegt schon Holz im Fass“
- [ ] Sechsmal etwas zugeben, dann noch etwas einlegen: Auf dem Knopf steht „Fass ist voll“, beim Darüberfahren „Mehr als 6 Zugaben fasst das Fass nicht“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Rezeptkarte

**Wo:** Malztenne und Gärbottich — **Weg dorthin:** mit einer Rezeptkarte ein gefülltes Reifefass anklicken, danach die beiden Geräte

- [ ] Malztenne anklicken: Es erscheint „Einstellungen übernommen“, im Menü steht die Keimdauer aus dem Rezept
- [ ] Gärbottich anklicken: Es erscheint „Das Rezept stellt an diesem Gerät nichts ein“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Sudkessel beim Kochen

**Wo:** Menü des Sudkessels — **Weg dorthin:** Sudkessel über Feuer mit Würze füllen, drei Gaben mit verschiedenen Temperaturen einlegen und starten

- [ ] Das soll passieren: Die drei Gaben bleiben blass in ihren Plätzen stehen, auf der Kurve steht für jede ein Strich
- [ ] Mit der Maus auf eine Gabe fahren: Menge, Temperatur, Dauer und „kommt in … Min.“ oder „ist im Kessel“ stehen da
- [ ] Warten, bis eine Gabe an der Reihe ist: Das Feld unter ihr wird grün, beim gerade gewählten Feld nur der untere Rand
- [ ] Mit einem Holzstamm in der Hand den kochenden Kessel anklicken: Das Holz bleibt in der Hand
- [ ] Mit einer vollen Sudkanne anklicken: Es erscheint „Hier läuft schon etwas“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Komparator und Dampf am großen Gerät

**Wo:** großer Sudkessel — **Weg dorthin:** großen Sudkessel über Feuer bauen, an eine Ecke einen Komparator mit einer Reihe Redstone setzen, Würze einfüllen und starten

- [ ] Das soll passieren: Über der Mitte steigt Dampf auf
- [ ] Zusehen: Die Redstone-Reihe leuchtet während des Kochens immer weiter und ist am Ende ganz an

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Menüs lesen

**Wo:** Menüs aller Geräte — **Weg dorthin:** jedes Gerät einmal mit Inhalt anklicken, in den Optionen vorher die gewohnte GUI-Größe einstellen

- [ ] Das soll passieren: Alle Texte sind ohne Anstrengung zu lesen
- [ ] Ein leeres Gerät öffnen und mit der Maus auf den grauen Knopf fahren: Dort steht, was fehlt
- [ ] Das darf nicht passieren: Texte überdecken sich oder ragen aus dem Fenster

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Braubuch durchsuchen

**Wo:** Braubuch → „Stile“ — **Weg dorthin:** Braubuch in die Hand nehmen und Rechtsklick

- [ ] „Apfel“ tippen, ohne vorher etwas anzuklicken: Die Liste zeigt nur noch Stile mit Apfel, unbekannte als „???“
- [ ] Auf die Bilder über der Liste klicken: Die Liste zeigt nur diese Getränkeart, der Name steht beim Darüberfahren da
- [ ] Unten links steht „Entdeckt: … von …“, die Zahlen passen zur gewählten Getränkeart
- [ ] Unsinn eintippen: Es erscheint „Dazu steht hier nichts.“

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Temperatur im Gärbottich

**Wo:** Menü des Gärbottichs — **Weg dorthin:** Gärbottich aufstellen und anklicken, dazu `/give @s brewmaster:heizaufsatz` und `/give @s brewmaster:kuehlaufsatz`

- [ ] Ohne Aufsatz: In der Mitte steht „Umgebung“ mit der Temperatur, der Regler ist grau, darüber „Kein Aufsatz eingelegt“
- [ ] Heizaufsatz einlegen und den Regler ganz nach rechts schieben: Es steht „Aufsatz heizt +30 °C“, bei „Gärt bei“ steht die Umgebung plus 30 (höchstens 50)
- [ ] Kühlaufsatz einlegen: Es steht „Aufsatz kühlt -30 °C“, „Gärt bei“ sinkt entsprechend (mindestens 1)
- [ ] Ein Dach aus festen Blöcken über den Bottich bauen, Menü neu öffnen: In kalten Gegenden steigt die Umgebung

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Abschluss

- [ ] Alle Tests durchgeführt
- [ ] Auffälligkeiten notiert und weitergegeben

Freigabe: ____________  Datum: ____________
