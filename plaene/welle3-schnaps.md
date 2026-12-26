# Plan – Braumeister Welle 3: Schnaps

**Stand:** 23.12.2026, fertig gebaut in Version 0.4.0. Spieltests stehen aus. Abweichungen am Ende.
**Voraussetzung:** Version 0.3.0. Die Spieltests der Wellen 1 und 2 stehen aus. Was sie finden, hat Vorrang.

## Ziel

Aus jedem vergorenen Sud lässt sich Schnaps brennen: aus Bier wird Whisky oder Korn, aus Wein Weinbrand, aus Obstwein Obstbrand, aus Met Honigbrand. Wie bisher ist fast alles erlaubt, du triffst Einstellungen statt ein Minispiel zu spielen, und die Mischung bestimmt Geschmack, Güte und Wirkung.

Neu sind die **Brennblase**, ein eigenes Gefäß und eigene Wirkungen. Gärbottich, Reifefass, Sudkanne und Pumpen bleiben dieselben. Die Getränke der LetsDo-Mods bleiben unverändert.

## Leitideen

1. **Gebrannt wird der Sud, nicht die Flasche.** Die Brennblase nimmt Jungbier und Jungwein aus dem Gärbottich. Abgefüllte Flaschen und gereifter Fassinhalt gehen nicht hinein, sonst zählte die Reife doppelt.
2. **Die Herkunft bleibt.** Ob Whisky oder Weinbrand entsteht, folgt weiter aus `Herkunft.art()`. Neu ist nur die Angabe „gebrannt“.
3. **Brennen verdichtet, es zaubert nicht.** Aromen werden deutlicher, die Güte der Rohstoffe bleibt. Einfache Zutaten erreichen auch gebrannt nie Stufe III.
4. **Stärke kommt nur aus der Güte.** Es bleibt bei Stufe III, 10 Minuten und einem Getränk zur Zeit. Alkohol verlängert die Wirkung heute um 1,5 % je Prozent. Bei 40 % wäre das zu viel, deshalb zählen beim Schnaps höchstens 15 %.

## Stufe 3a: Brennblase und klare Brände

Wärmequelle darunter, 1 Eimer Kühlwasser, Sud einfüllen, einstellen, brennen.

| Regler | Bereich | Wirkung |
|---|---|---|
| Durchgänge | 1 bis 3 | Mehr Durchgänge: stärker und reiner, aber weniger Eigengeschmack und längere Brennzeit. Richtwert 30, 50 und 70 % Alkohol |
| Feuer | 1 bis 5 | Sanft: feines Aroma, dauert lange. Stark: schnell, aber röstig und mit Güteabzug |
| Vorlauf | 0 bis 10 % | Was zuerst kommt, wird weggegossen. Zu wenig: scharf, Güteabzug und Kater. Zu viel: Aroma geht verloren |
| Nachlauf | 0 bis 30 % | Wie viel vom Ende dazukommt. Wenig: klar und leicht. Viel: kräftig, malzig und rauchig, ab etwa 20 % dumpf |

- Vorlauf und Nachlauf ändern Geschmack und Güte, nicht die Zahl der Flaschen. So bleiben Rohre, Pumpen und Fässer bei festen Mengen.
- **Kater:** Schnaps mit zu wenig abgetrenntem Vorlauf macht nach dem Trinken kurz übel. Kein Schaden, und das Etikett warnt davor.
- Restzucker, Bitterstoffe und Farbe bleiben in der Blase. Frisch gebrannter Schnaps ist klar und trocken.
- **Stile:** Korn, Obstbrand (Apfel, Kirsche, Beere), Grappa-Art, Honigbrand, Kartoffelbrand, Wodka (drei Durchgänge, wenig Aroma), dazu wilde Brände aus Chorusfrucht oder Netherzutaten.
- **Rezept (Vorschlag):** 5 Kupferbarren, 1 Kessel, 1 Glasflasche, 2 Kupferblöcke.

## Stufe 3b: Fassreife

- Klarer Schnaps darf sofort abgefüllt werden. Im Reifefass nimmt er Farbe und Aroma vom Holz an, stärker als Wein.
- Höhepunkt nach 5 bis 30 Spieltagen, danach sinkt die Güte sehr langsam. Klare Brände verlieren ohne Fass nichts.
- **Stile:** Whisky, Rauchwhisky (Rauchmalz), Weinbrand, Apfelbrand aus dem Fass, gereifter Honigbrand.
- Das Etikett nennt das Alter in Spieltagen, bei Ecliptic Seasons auch das Brennjahr.

## Stufe 3c: Geist, Gin und Likör

- **Aromakorb:** Die Brennblase bekommt 4 Plätze für Kräuter, Beeren, Hopfen oder Obst. Sie geben Aroma, aber keinen Alkohol.
- **Likör:** Zucker, Honig oder Obst als kalte Gabe im Reifefass. Ab einer deutlichen Süße wird daraus ein Likör mit weniger Alkohol.
- **Stile:** Gin, Hopfengeist, Kräutergeist, Kräuterlikör, Fruchtlikör, Honiglikör, Magenbitter.

## Stufe 3d: Große Brennblase

- Aus 27 Kesselblechen und einer einfachen Brennblase, wie die anderen großen Geräte, mit bewegter Anzeige und Dampf.
- Pumpen fördern Jungbier und Jungwein hinein und Schnaps in das Reifefass. Weil der Gärbottich dann zwei mögliche Ziele hat, entscheidet allein, wohin das Rohr führt.
- Kühlwasser kommt aus einer Pumpe an einer Wasserquelle, wie beim Maischbottich.

## Wirkungen (Vorschlag, wird vor dem Bau im Code der Mods geprüft)

| Aroma | Wirkung | Aroma | Wirkung |
|---|---|---|---|
| malzig | Stärke (höchstens I) | fruchtig | Erfrischt (Candlelight) |
| süß | Absorption (höchstens II) | blumig | Heilende Berührung (Brewery) |
| bitter | Gut bedient (Candlelight) | würzig | Eile (höchstens II) |
| röstig | Verbrennung (Brewery) | sauer | Sanfter Fall |
| rauchig | Unsichtbarkeit (höchstens I) | | |

- **Rausch:** ein Glas unter 40 % bringt 2 Stufen, darüber 3. Ab Stufe III schwankt der Spieler, zwei Gläser hintereinander sind also spürbar.
- Nicht vorgesehen: Fliegen, Blitzschlag, Explosionen, Bauernsegen (nähme den Rausch gleich wieder weg).

## Technik

| Baustein | Änderung |
|---|---|
| `Sud` | Phase 3 `GEBRANNT`. Der Codec erlaubt heute nur 0 bis 2, alte Spielstände bleiben lesbar |
| `gebraeu/Brennrechner` | Durchgänge, Feuer, Vorlauf, Nachlauf und Aromakorb, ohne Welt |
| `Rezept` | Abschnitt `brand` mit `optionalFieldOf`, damit Rezeptkarten Brände kennen |
| `Gebraeu` | Brennwerte (Durchgänge, Alter, Kater), Dauer mit gedeckeltem Alkohol |
| `Getraenkeart` | eigene Reife, Holz und Gefäß für Gebranntes |
| `Stil` | Stile mit `gebrannt` gelten nur für Schnaps, alle anderen nie (wie `perlt` beim Sekt) |
| `geraet/Brennblase` | neue `GeraetArt`, Wärme und Kühlwasser |
| `Reifefass` | nimmt auch Phase 3, zapft in das neue Gefäß |
| `anlage` | `Grossbau`, `Formen`, `PumpeBlockEntity`, `anlage.py` |
| `Trunk`, `Wirkung` | Einträge `schnaps/…`, Rausch, Kater |
| Oberfläche, Kompat | Bildschirm, Braubuch, JEI, Jade, Schutz vor Carry On nur bei Bedarf |
| Tests | Rechnung in `RechnerTests`, Ablauf Gärbottich → Brennblase → Reifefass, alte Spielstände, große Blase mit Pumpe, `balance.sh` mit Verteilung der Brände |

## Reihenfolge

1. 3a Brennblase, Gefäß und Wirkungen, mit Tests, Balance und Testplan.
2. 3b Fassreife.
3. 3c Geist, Gin und Likör.
4. 3d Große Brennblase.
5. README, Braubuch, Version 0.4.0.

## Entscheidungen (User, 23.12.2026)

1. **Ausbeute:** 4 Schnäpse aus 8 Portionen Sud, groß 32 aus 64.
2. **Gefäß:** eine eigene kleine Schnapsflasche aus Glas.
3. **Umfang:** alle vier Stufen, 3a zuerst.
4. **Wirkungen:** eigene, nicht stärker als bei Bier und Wein.

## Abweichungen vom Plan

- **Wirkungen:** Nach Prüfung im Code der Mods geändert. „Verbrennung“ zündet zufällig Lebewesen in der Nähe an, „Heilende Berührung“ lässt Schläge heilen statt schaden, und Candlelight ist keine Pflichtmod. Es gilt: röstig Resistenz, fruchtig Held des Dorfes, blumig sanfter Fall, bitter Magenputzer (eigener Effekt, entfernt Gift), sauer Regeneration mit einem Viertel der Dauer.
- **Alkohol:** 5 % Grundstärke ergeben 25, 59 und 74 % statt 30, 50 und 70 %.
- **Rezept der Brennblase:** wie vorgeschlagen, das Kesselrezept nutzt den Minecraft-Kessel.
- **Reife:** Auch klare Brände haben einen Höhepunkt und verlieren danach 0,1 Güte je Tag, statt gar nichts.
- **Bitter:** Beim Brennen geht kaum Bitterkeit über. Magenbitter entsteht deshalb durch Kräuter im Reifefass.
- **Rechnung beim Start:** Der Korb ist sofort verbraucht und das Ergebnis steht fest. Herausnehmen lässt es sich erst am Ende.
- **Ungerade Mengen:** Beim Halbieren wird abgerundet, aus 7 Portionen werden 3 Flaschen.
