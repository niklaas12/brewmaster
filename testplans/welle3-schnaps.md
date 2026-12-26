# Testplan – Braumeister: Schnaps und Likör (Welle 3)

**Tester:** ____________  **Datum:** ____________  **Umgebung:** ____________

Am besten in einer Testwelt mit OP-Rechten. Fertigen Schnaps gibt es mit `/brewmaster schnaps wuerzig 70`. Warten kannst du mit `/brewmaster fertig <ort>` (Gärung oder Brennen beenden) und `/brewmaster reife <ort> <tage>` (Tage im Fass) abkürzen.

## Tests

### 1. Brennblase bauen und füllen

**Wo:** Brennblase — **Weg dorthin:** aus 5 Kupferbarren, 2 Kupferblöcken, 1 Kessel und 1 Glasflasche bauen, auf ein Lagerfeuer stellen

- [ ] Mit einem Wassereimer anklicken: Die blaue Anzeige im Menü füllt sich
- [ ] Jungwein oder Jungbier mit der Sudkanne aus dem Gärbottich einfüllen: Alkohol, Flaschenzahl und Aromen stehen im Menü
- [ ] An den vier Reglern drehen: Die Vorschau ändert sich sofort

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 2. Brennen

**Wo:** dieselbe Brennblase — **Weg dorthin:** „Brennen“ drücken, dann warten oder `/brewmaster fertig <ort>`

- [ ] Der Knopf zählt die Zeit herunter, die Regler sind gesperrt
- [ ] Danach sind aus 8 Portionen 4 geworden. Die Sudkanne nimmt sie auf
- [ ] Ohne Feuer oder ohne Wasser startet sie nicht, und das Menü sagt warum

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 3. Klar abfüllen und trinken

**Wo:** Reifefass — **Weg dorthin:** Schnaps mit der Sudkanne einfüllen, Schnapsflaschen aus 3 Glasscheiben und 1 Brett bauen

- [ ] Ein leerer Bierkrug und eine leere Weinflasche werden nicht gefüllt, der Schnaps bleibt im Fass
- [ ] Mit leerer Schnapsflasche anklicken: Du hältst eine kleine Flasche mit klarem Schnaps. Das Etikett nennt Alkohol und Zahl der Durchgänge
- [ ] Trinken: Die Wirkung auf dem Etikett setzt ein, der Bildschirm schwankt deutlich, die leere Flasche bleibt übrig
- [ ] Zwei Gläser hintereinander: Das Schwanken ist stärker, aber noch spielbar

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 4. Zu wenig Vorlauf

**Wo:** Brennblase — **Weg dorthin:** wie Test 1, Regler „Vorlauf“ auf 0 %

- [ ] Im Menü steht eine rote Warnung
- [ ] Brennen, abfüllen und trinken: Dir wird kurz übel, du verlierst keine Herzen

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 5. Whisky im Fass

**Wo:** Reifefass — **Weg dorthin:** gebranntes Bier einfüllen, Eichenstamm bei „Holz“ einlegen, „Zugeben“ drücken, dann `/brewmaster reife <ort> 17`

- [ ] Der Schnaps wird goldbraun und heißt „Whisky“
- [ ] Die Güte ist höher als am ersten Tag

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 6. Gin und Likör

**Wo:** Brennblase und Reifefass — **Weg dorthin:** etwa 8 Wacholder in den Aromakorb legen. Für Likör 5 Honigflaschen zu Honigbrand ins Reifefass geben

- [ ] Mit Wacholder gebranntes Bier heißt „Gin“ und bleibt klar
- [ ] Aus Honigbrand mit Honig wird „Bärenfang“, mit weniger Alkohol als vorher

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 7. Flaschen abstellen

**Wo:** ein beliebiger Block — **Weg dorthin:** geduckt mit Schnaps in der Hand auf den Boden klicken

- [ ] Bis zu drei Flaschen stehen auf einem Block, klare und braune sind zu unterscheiden
- [ ] Abbauen: Alle Flaschen kommen mit ihrem Schnaps zurück

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 8. Große Brennblase

**Wo:** Würfel aus 27 Kesselblechen — **Weg dorthin:** 3 × 3 × 3 bauen und mit einer einfachen Brennblase anklicken, Feuer unter einen der unteren Blöcke

- [ ] Die Brennblase steht vollständig da, vorn sind Schauglas und Thermometer
- [ ] Eine Pumpe bringt Jungwein vom großen Gärbottich hinein, eine zweite an einer Wasserquelle das Kühlwasser
- [ ] Beim Brennen steigt der Zeiger des Thermometers
- [ ] Aus 64 Portionen werden 32, eine Pumpe bringt sie in das große Reifefass

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 9. Neustart

**Wo:** laufende Brennblase und Fass mit Schnaps — **Weg dorthin:** wie Test 2 und 5

- [ ] Server neu starten: Restzeit, Regler, Schnaps und Reifetage sind unverändert
- [ ] Bier, Wein und Met aus der Zeit vor diesem Update sind noch da und unverändert

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

### 10. Braubuch, Rezeptkarte und JEI

**Wo:** Braubuch und JEI — **Weg dorthin:** Braubuch öffnen, links ganz nach unten scrollen

- [ ] Die Kapitel „Brennen“ und „Schnaps und Likör“ sind lesbar und stimmen mit dem Erlebten überein
- [ ] Eine Rezeptkarte vom Schnapsfass stellt die Regler einer Brennblase ein
- [ ] JEI zeigt den Weg vom Jungwein zum Schnaps

☐ OK  ☐ Nicht OK — Bemerkung: ______________________________

## Abschluss

- [ ] Alle Tests durchgeführt
- [ ] Auffälligkeiten notiert und weitergegeben
