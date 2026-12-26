# Plan – Braumeister Welle 2: Wein, Obstwein und Met

**Stand:** 22.12.2026, Entscheidungen getroffen (siehe Ende). **Alle vier Stufen sind gebaut und automatisch getestet**, die Spieltests stehen aus ([2a](../testplans/welle2a-wein.md), [2b](../testplans/welle2b-met.md), [2c](../testplans/welle2c-rebsorten.md), [2d](../testplans/welle2d-sekt.md)).
**Voraussetzung:** Welle 1 (0.2.0) baut, alle 45 GameTests grün. Der Spieltest von Welle 1 steht noch aus. Was er findet, wird vor Stufe 2a behoben.

## Ziel

Wein, Met und Sekt fühlen sich an wie das Bier: fast jede Zutat ist erlaubt, Zeit und Temperatur stellst du selbst ein, die Mischung bestimmt Geschmack, Farbe, Stärke, Güte und Wirkung. Neu sind die **Kelter**, **Weinhefen**, die **Flasche** als Gefäß und eigene Wirkungen. Gärbottich, Reifefass, Sudkanne, Rohre, Pumpen und große Geräte bleiben dieselben.

Die Weine, die Apfelpresse und das Gärfass von Vinery bleiben unverändert und stehen daneben.

## Leitideen

1. **Eine Rechnung für alle.** Wein und Met laufen durch dieselbe Rechnung in `gebraeu/` wie Bier, mit eigenen Regeln je Art. Die Rechnung kennt weiterhin keine Welt.
2. **Die Art ergibt sich aus der Mischung:** Woher der meiste vergärbare Zucker stammt, bestimmt, was im Krug landet.
   - Getreide und andere Stärke → **Bier**
   - Trauben → **Wein**
   - anderes Obst, Beeren, Gemüse → **Obstwein** (Apfelwein, Kirschwein …)
   - Honig → **Met**
   - Zucker und Sirup zählen nicht mit, sie stärken nur die anderen. Nur Zucker ergibt „Zuckerwein“, schwach und einfach.
   - Damit Fruchtbiere aus Welle 1 Bier bleiben, gilt: Mindestens 40 % des Extrakts aus Stärke ergibt Bier. Mischformen sind eigene Stile: Braggot (Honig + Malz), Pyment (Honig + Traube), Melomel (Honig + Obst).
3. **Stärke kommt weiter nur aus der Güte.** Höchstens Stufe III, höchstens 10 Minuten, ein Getränk löst das vorige ab, egal welche Art. Wein und Met bekommen andere Wirkungen, keine stärkeren.
4. **Lange Reife ist der Preis.** Bier hat seinen Höhepunkt nach 1 bis 14 Tagen, Wein nach 3 bis 20, Met nach 4 bis 24 Spieltagen. Dafür trägt das Holz viel mehr Aroma bei.

## Stufe 2a: Wein und Obstwein (gebaut)

**Abweichungen vom Plan:** Röstig gibt Standfestigkeit, rauchig Nachtsicht statt Frostrüstung. Wein, Obstwein und Met teilen sich vorerst dieselben Wirkungen, eigene für Met kommen mit 2b. Die drei Hefen sind schon alle da. Aus dem Glühwein-Ansatz wurde der Gewürzwein. Statt eines Feldes `art` speichert der Sud die Herkunft des Zuckers, daraus ergibt sich die Art. In Vinerys kleine Weinregale passen die Flaschen.

### Kelter (neues Gerät)

Obst einlegen, einstellen, keltern. Ergebnis: **Most** im Gerät. Abfüllen wie gewohnt mit Sudkanne oder Pumpe.

| Regler | Bereich | Wirkung |
|---|---|---|
| Standzeit | 0 bis 20 Minuten | Wie lange die Maische vor dem Pressen steht. Lang: mehr Farbe, Gerbstoff (zählt als bitter) und Fruchtaroma. Rote Trauben mit langer Standzeit geben Rotwein, mit kurzer Rosé, weiße Trauben geben Weißwein |
| Pressdruck | 1 bis 5 | Hoch: mehr Most aus derselben Menge (stärker), aber herb und Güteabzug. 2 bis 3 sind ein guter Mittelweg |

- 6 Plätze für Obst. Für einen Sud üblicher Stärke (etwa 11 bis 13 %) braucht es etwa 24 Trauben. Genaue Zahl kommt aus `balance.sh`.
- Der Traubensaft von Vinery (alle acht Sorten) und Apfelsaft zählen als fertig gepresster Most und kommen direkt in den Gärbottich.
- Kein Feuer nötig. Wird der Most im Sudkessel gekocht, schmeckt er gekocht (Abzug), außer bei Met (siehe 2b).
- **Große Kelter:** wie die anderen großen Geräte aus 27 Kesselblechen und einer einfachen Kelter, 64 Flaschen je Sud.

### Gärung

Im vorhandenen Gärbottich. Most braucht nicht gekocht zu werden (kein Abzug für ungekochten Most). Wilde Gärung ohne Hefe bleibt möglich, kostet aber wie beim Bier.

**Neue Hefen** (Fangglas mit Most füllen):

| Hefe | Temperatur | Charakter | Fundort |
|---|---|---|---|
| Weinhefe | 12 bis 24 °C | sauber, fruchtig, bis 14 % | neben Weinreben und Weinregalen von Vinery |
| Sekthefe | 10 bis 18 °C | neutral, sehr trocken, bis 17 % | kühle Keller mit Kalkstein (Calcit, Tropfstein) |
| Methefe | 16 bis 24 °C | blumig, langsam, bis 15 % | neben Bienenstöcken und Bienennestern |

Die vorhandenen Hefen gehen auch: Wildhefe gibt herbe Landweine, Kveik schnellen, fruchtigen Obstwein.

### Ausbau und Abfüllen

- Im Reifefass wie beim Bier. Das Holz wirkt bei Wein und Met etwa dreimal so stark und braucht länger.
- **Gefäß:** Wein, Obstwein und Met werden in die leere **Weinflasche von Vinery** gezapft. Vinery wird dafür Pflicht. Bier weiter in den Bierkrug.
- Flaschen lassen sich wie Krüge abstellen und in die Weinregale von Vinery legen, wenn deren Regale fremde Flaschen annehmen (wird geprüft).

### Etikett

Je Art eigene Angaben:

| Art | Etikett |
|---|---|
| Bier | wie bisher: Stil, Alkohol, IBU, EBC, Güte, Aromen |
| Wein, Obstwein | Stil, Jahrgang (Spieljahr bei Ecliptic Seasons), Alkohol, Süße (trocken, halbtrocken, lieblich, süß), Farbe (weiß, rosé, rot), Güte, Aromen |
| Met | Stil, Alkohol, Süße, Güte, Aromen |

### Stile (Auswahl)

Wein: Weißwein, Rotwein, Rosé, Landwein (Wildhefe), Süßwein (viel Restsüße), Likörwein (über 15 %), Barrique (lange im Holz), Glühwein-Ansatz (würzig, Gaben im Sudkessel).
Obstwein: Apfelwein, Cidre (unter 7 %, trocken), Kirschwein, Beerenwein, Holunderwein, Melonenwein, Kürbiswein und Namen aus der auffälligsten Zutat wie beim Bier.
Wilde Zutaten wie bisher: Enderwein (Chorus), Netherwein, Sternenwein.

### Wirkungen (Vorschlag, wird vor dem Bau im Spiel geprüft)

Leitaroma → Wirkung, nur für Wein und Obstwein:

| Aroma | Wirkung | Aroma | Wirkung |
|---|---|---|---|
| fruchtig | Glück (Vinery) | blumig | Erfahrung (Vinery) |
| süß | Gesundheit (Vinery) | würzig | Klettern (Vinery) |
| bitter (Gerbstoff) | Rüstung (Vinery) | sauer | Wasserläufer (Vinery) |
| röstig | Widerstand (Vinery) | rauchig | Frostrüstung (Vinery) |
| malzig | Genährt (Farm & Charm) | | |

Nicht verwendet, weil zu stark oder zu albern für Dauerwirkungen: Teleport, Explosion, Lavaläufer, Doppelsprung, Magnet.

## Stufe 2b: Met (gebaut)

**Abweichungen vom Plan:** Die Wirkungen aus Herbal Brews sind zu stark oder fehlerhaft. Met bekommt stattdessen milde Reise-Wirkungen (laufen, springen, schwimmen, Feuerschutz) und die eigene Wirkung Bienenfreund. Honig enthält mehr Zucker als in Welle 1, damit 16 Flaschen für einen Sud reichen, Honigbier wird dadurch etwas stärker. Kochen gibt kein festes Güteplus, es gleicht nur kleine Fehler aus. Der Honigblock zählt wie 4 Flaschen.

Kein neues Gerät:

1. **Maischbottich:** Wasser und Honig hinein, Temperatur einstellen. Kühl angesetzt bleibt das Honigaroma, heiß löst es sich schneller, verliert aber Blumiges. Der Abzug „ohne Korn fehlt Körper“ gilt nur für Bier.
2. **Sudkessel (freiwillig):** Kochen klärt (kleiner Güteplus) und kostet Aroma. Gewürze als heiße Gaben ergeben Metheglin, Obst Melomel.
3. **Gärbottich:** Honig enthält kaum Nährstoffe. Met gärt deshalb doppelt so lang und verliert Güte, außer es kommt etwas Nahrung dazu: eine Handvoll Obst, Malz oder Pollen (Honigwabe). Das ist die eine neue Regel für Met.
4. **Reifefass:** lange Reife, Höhepunkt nach 4 bis 24 Tagen.

**Honig:** Honigflasche, Honigwabe (wenig Zucker, gibt Nahrung), Fremdhonig. Sortenhonig nach Blumen im Umkreis des Bienenstocks wäre schön, ist aber eine eigene Baustelle und nicht Teil dieser Welle.

**Stile:** Met, Süßmet, trockener Met, Metheglin (Gewürze), Melomel (Obst), Pyment (Traube), Cyser (Apfel), Braggot (Malz), Sack-Met (über 14 %).

**Wirkungen** aus Herbal Brews und Bakery (Vorschlag): süß → Vitalität, blumig → Glück (Fortune), würzig → Zäh (Tough), fruchtig → Ausgeglichen (Balanced), bitter → Wild (Feral), sauer → Gut bedient (Candlelight), röstig/rauchig → Feuerschutz, malzig → Gesättigt.

## Stufe 2c: Rebsorten und Lese (gebaut)

**Abweichungen vom Plan:** Als Eltern taugen nur Sorten, deshalb sind die acht Trauben von Vinery jetzt eigene Sorten mit leicht verschiedenem Geschmack statt nur „rot“ und „weiß“. Ihr Zucker bleibt fast gleich, und ohne eigene Rebe gibt es weiter keine Lese. Am Zaun ersetzt die Rebe keinen Zaun, er muss daneben stehen. Eigene Rebsorten und ihre Spätlesen und Eisweine sind je ein eigener Stil. Weiße Savannen- und Dschungeltraube haben noch keine Kreuzung.

- Neue Pflanzenform **Rebe** (rankt an Zaun oder Seil wie Hopfen). Eltern dürfen die Reben von Vinery sein.
- Kreuzungen (Vorschlag): rote × weiße Traube = Muskateller (sehr blumig) · weiße × Taiga-weiße = Riesling (frisch, sauer) · rote × Taiga-rote = Spätburgunder (fein, fruchtig) · rote × Savannen-rote = Dornfelder (dunkel, kräftig) · Muskateller × Riesling = Traminer (würzig-blumig) · Spätburgunder × Dschungel-rote = Mitternachtsrebe (sehr dunkel, Beerenaroma).
- **Lese mit Jahreszeiten** (Ecliptic Seasons): Im Herbst geerntete Trauben tragen mehr Zucker (Spätlese). Trauben, die im Winter am Stock gefroren sind, geben Eiswein-Trauben: wenig Most, sehr süß. Ohne Ecliptic Seasons gibt es nur die normale Lese.
- Gilt nur für die eigenen Rebsorten, die Trauben von Vinery bleiben, wie sie sind.

## Stufe 2d: Sekt und Perlage (gebaut)

**Abweichungen vom Plan:** Gerüttelt wird viermal, höchstens einmal am Tag. Jede Hefe ist erlaubt, die den Alkohol verträgt, Sekthefe passt am besten. Als Zucker gehen auch Sirup und Honig. Das Pult rechnet jede Flasche einzeln, darum darf es gemischt gefüllt sein. Geplatzt wird nicht zufällig, sondern genau über 8 bar. Das Menü degorgiert alle Flaschen auf einmal. Neu ist eine Grenze: Stufe III gibt es nur, wenn schon der Grundwein Güte 85 hatte, sonst hätte einfacher Met sie als Sekt erreicht. Aus fünf Stilen wurden 17. Rüttelpult und Pumpe sind vor Carry On geschützt, weil es dieselbe Geste benutzt.

Flaschengärung für jeden fertigen Wein, Obstwein oder Met. Aus Apfelwein wird Cidre mit Perlage, aus Met Perlmet.

1. **Tirage:** Flaschen aus dem Reifefass in das neue **Rüttelpult** stellen (12 Plätze), dazu Zucker und Sekthefe. Die Zuckermenge stellst du ein.
2. **Zweite Gärung:** dauert 2 bis 4 Spieltage. Kühl ist besser. Jede Flasche bekommt etwa 1,2 % Alkohol mehr und Kohlensäure.
3. **Rütteln:** einmal je Spieltag mit Rechtsklick, oder das Pult dreht sich von selbst, wenn eine Welle es antreibt (Wasserrad oder Stirlingmotor aus Welle 1). Nicht gerüttelte Flaschen bleiben trüb (Güteabzug).
4. **Hefelager:** Je länger die Flaschen danach im Pult liegen, desto mehr Brioche-Aroma (malzig, süß) und Güte, bis zu einem Höhepunkt nach etwa 10 Tagen.
5. **Degorgieren:** Flasche mit leerer Hand geduckt herausnehmen. Fertig ist der Sekt.

- **Zu viel Zucker:** Die Flasche platzt mit einem Knall und ist verloren. Kein Schaden für Spieler, nur für den Stolz. Die Grenze zeigt das Pult an.
- **Wirkung:** Schaumweine bekommen zur normalen Wirkung ihrer Art eine kurze Partystarter-Wirkung (Brewery). Keine höhere Stufe.
- **Stile:** Sekt, Crémant (lange auf der Hefe), Pét-Nat (ohne Rütteln, gewollt trüb, kein Abzug), Cidre, Perlmet.
- **Rüttelpult (Vorschlag):** 6 Bretter, 2 Stöcke, 1 Welle.

## Später (nicht in Welle 2)

- Sortenhonig nach den Blumen um den Bienenstock.
- **Welle 3, Schnaps:** Brennblase für Bier, Wein und Met. Das Feld `art` im Sud ist dafür schon offen.

## Technik

| Baustein | Änderung |
|---|---|
| `Sud` | neues Feld `art` (Vorgabe `bier`, alte Spielstände bleiben lesbar), Codec mit `optionalFieldOf` |
| `Rezept` | neuer Abschnitt `kelter` (Obst, Standzeit, Druck) |
| `gebraeu/Kelterrechner` | Most aus Obst, ohne Welt. Tests in `RechnerTests` |
| `Braurechner` | `art()` aus dem Zucker je Quelle; Regeln je Art: Körperabzug nur Bier, kein Abzug für ungekochten Most, Met-Nahrung, Höhepunkt je Art, Holzfaktor |
| `GeraetArt` | `KELTER` mit 6 Obstplätzen, Reglern Standzeit und Druck |
| `geraet/Kelter` | neues Gerät, große Form über `Grossbau` |
| `Gebraeu`, `Etikett` | Felder Jahrgang und Süße, Etikett je Art |
| `getraenk` | Flaschen-Item und abstellbarer Flaschenblock, Zapfen je Art in `Reifefass.zapfe` |
| `Wirkung` | Einträge `wein/…`, `obstwein/…` (verweisen auf `wein`), `met/…` |
| `daten.py` | Rebsorten, Hefen, Stile, Wirkungen, Rezept der Kelter, Vinery-Säfte als Zutaten |
| `bilder.py`, `modelle.py`, `anlage.py` | Kelter (einfach und groß, mit bewegter Spindel), Flasche, Rebe |
| `geraet/Ruettelpult` | 12 Flaschen, Zuckerregler, Rütteln per Hand oder über `Triebwerk` |
| `braubuch` | Kapitel Wein, Met und Sekt, Weinhefen, Stile |
| Kompat | JEI-Seiten und Jade für die Kelter, Vinery als Pflicht in `neoforge.mods.toml` |
| Tests | Kelter- und Met-Rechnung in `RechnerTests`, Arten-Grenzen, Ablauf Kelter → Gärbottich → Reifefass → Flasche in `BrauTests`, große Kelter und angetriebenes Rüttelpult in `AnlageTests`, Flaschengärung und Platzen in `RechnerTests`, `balance.sh` mit Verteilung der Arten |

**Rezept der Kelter (Vorschlag):** 4 Bretter, 2 Holzstufen, 1 Kolben, 2 Eisenbarren.

## Reihenfolge

1. Spieltest von Welle 1 auswerten, Fehler beheben.
2. 2a Wein und Obstwein, mit Tests und Balance. Danach ein eigener Testplan.
3. 2b Met, mit Tests und Balance.
4. 2c Rebsorten und Lese.
5. 2d Sekt und Rüttelpult.
6. README, Braubuch, Testplan Welle 2, Version 0.3.0.

## Entscheidungen (User, 22.12.2026)

1. Die Art ergibt sich aus der Mischung, nicht aus dem Gerät.
2. Vinery wird Pflicht, die Weinflasche von Vinery ist das Gefäß für Wein, Obstwein und Met.
3. Umfang: 2a bis 2c und dazu Sekt (2d).
4. Eigene Wirkungen je Art, nicht stärker als beim Bier.
