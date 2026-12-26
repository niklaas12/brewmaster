# Braumeister

Eigener Mod des Fantasy Servers (NeoForge 1.21.1, ID `brewmaster`). Du züchtest Getreide, Hopfen, Kräuter, Beeren und Reben, mälzt, maischst, kochst, vergärst und reifst Bier. Trauben, Beeren und Obst kelterst du zu Wein und Obstwein, aus Honig wird Met, und im Rüttelpult entsteht aus allen dreien Sekt. Die Brennblase macht aus jedem vergorenen Sud Schnaps. Fast jede Zutat ist erlaubt, jede Temperatur und Zeit stellst du selbst ein. Die Mischung bestimmt Geschmack, Farbe, Stärke, Güte und Wirkung.

**Stand:** Version 0.5.1 mit Mälzen, Bier, großen Geräten, Pumpen und Antrieb, dazu Wein, Obstwein, Met, Sekt, eigene Rebsorten, Schnaps und Likör.

![Geräte](bilder/geraete.png)

## Voraussetzungen

Pflicht sind Botanik (Pflanzen, Zucht und Sorten, seit 0.5.0 ein eigener Mod), Let's Do Foundation, Farm & Charm, Brewery und Vinery ab 1.5 (mit Architectury). Alle anderen Mods sind freiwillig: Ihre Pflanzen und Lebensmittel werden erkannt, wenn sie da sind. Die Rezepte und Geräte der Let's-Do-Mods bleiben unverändert.

## Der Weg zum Bier

1. **Malztenne:** Wassereimer aufgießen, Getreide einlegen, Keimdauer wählen. Ergebnis: Grünmalz.
2. **Darre:** Grünmalz und Brennstoff einlegen, Temperatur (50 bis 230 °C) und Dauer (1 bis 20 Minuten) frei einstellen. Ergebnis: Malz.
3. **Maischbottich:** Feuer darunter, Wasser und Malz hinein. Ergebnis: Würze.
4. **Sudkessel:** Feuer darunter, Würze mit der Sudkanne einfüllen, bis zu acht Gaben mit eigener Temperatur und Zeit planen. Striche auf der Temperaturkurve zeigen, wann welche Gabe hineinkommt. Was schon im Kessel ist, hat ein grünes Feld.
5. **Gärbottich:** gekochte Würze einfüllen, bis zu drei Hefen dazugeben.
6. **Reifefass:** Jungbier einfüllen, benennen, reifen lassen und mit einem leeren Bierkrug der Brewery zapfen. Kreidestriche auf der Tafel zeigen, dass etwas im Fass ist. Beim Nachfüllen mischt sich das Alter nach Menge.

Ein Sud ergibt 8 Krüge. Die **Sudkanne** trägt den Sud von Gerät zu Gerät. Ein Fass, das schon reift, leert sie nur geduckt, denn Alter, Holz und Zugaben gehen dabei verloren. Lagerfeuer, Feuer, Magma und die Wärmequellen aus den Let's-Do-Mods zählen als Feuer. Alles läuft weiter, wenn niemand in der Nähe ist. Nur Pumpen und Antrieb brauchen einen Spieler in der Nähe oder ein dauerhaft geladenes Gebiet.

Ein **Komparator** am Gerät zeigt den Fortschritt: Während der Arbeit steigt das Signal von 1 bis 14, bei 15 steht ein Sud bereit. Am großen Gerät geht das an jeder Stelle. Am Rüttelpult heißt 14, dass der Sekt noch auf der Hefe liegt, und 15, dass er fertig gerüttelt und auf dem Höhepunkt ist.

## Der Weg zum Wein

![Flaschen, Kelter und Reifefass](bilder/wein.png)

1. **Kelter:** Trauben, Beeren, Obst oder süßes Gemüse einlegen, Standzeit und Pressdruck wählen. Ergebnis: Most. Sie braucht weder Wasser noch Feuer.
2. **Gärbottich:** Most mit der Sudkanne direkt einfüllen, Weinhefe dazu. Most nicht kochen, das kostet Güte.
3. **Reifefass:** Jungwein einfüllen, benennen, reifen lassen und mit einer leeren Weinflasche von Vinery zapfen.

Etwa 24 Trauben ergeben 8 Flaschen Wein mit 12 % Alkohol. Traubensaft und Apfelsaft von Vinery kannst du auch direkt in den Gärbottich gießen. Aus eigener guter Ernte wird der Wein aber besser.

| Einstellung | Wirkung |
|---|---|
| Standzeit | bringt Farbe, Fruchtaroma und Gerbstoff. Rote Trauben ergeben ohne Standzeit Weißwein, nach 2 Minuten Rosé, ab 4 Minuten Rotwein |
| Pressdruck | mehr Druck gibt mehr Saft, ab Stufe 4 wird der Most herb |
| Restsüße | bleibt mehr Zucker, als die Hefe schafft, wird der Wein lieblich oder süß |
| Reife | dauert länger als beim Bier, dafür hält sich Wein auch länger. Holz schmeckt stärker durch, braucht aber etwa eine Woche |

**Die Mischung entscheidet, was entsteht:** Viel Stärke aus Korn ergibt Bier. Sonst zählt, woher der meiste Zucker kommt: Trauben ergeben Wein, anderes Obst Obstwein, Honig Met. Zucker zählt nicht mit, macht aber stärker. Ein Fruchtbier bleibt also ein Bier.

Flaschen lassen sich wie Krüge abstellen und in die kleinen Weinregale von Vinery legen.

### Eigene Reben und die Lese

Die acht Reben von Vinery sind die Eltern von sechs eigenen Rebsorten (Kreuzungen unter [Pflanzen züchten](#pflanzen-züchten)). Sie zählen als wilder Busch, am Rebstock und am Rankgitter.

| Rebsorte | Geschmack | Wein |
|---|---|---|
| Muskateller | sehr blumig | weiß |
| Riesling | sauer, frisch | weiß |
| Traminer | würzig, blumig | weiß |
| Spätburgunder | fein, fruchtig | rot |
| Dornfelder | dunkel, viel Gerbstoff | rot |
| Mitternachtsrebe | sehr dunkel, Beeren und Röstaroma | rot |

Eigene Reben wachsen auf Acker und Erde. An einem Seil (Farm & Charm) oder einem Zaun direkt daneben klettern sie bis zu drei Blöcke hoch, jeder Block trägt für sich.

Mit Ecliptic Seasons entscheidet die Jahreszeit bei der Ernte mit. Das gilt nur für eigene Reben:

| Ernte | Trauben |
|---|---|
| Herbst | **Spätlese:** ein Viertel mehr Zucker, milder |
| Winter, wo es nachts friert | **Eiswein:** halb so viele, aber doppelt so süß |
| sonst | normal |

Nachts ist es 7 °C kälter als am Tag. In Ebenen und Wäldern reicht das im Winter für Frost, in Wüste, Savanne und Dschungel nicht.

## Der Weg zum Met

1. **Maischbottich:** Feuer darunter, Wasser und Honig hinein. 16 Honigflaschen oder 4 Honigblöcke ergeben 8 Flaschen Met mit etwa 12 % Alkohol.
2. **Sudkessel, freiwillig:** Kochen klärt den Met und gleicht kleine Fehler aus, kostet aber Blütenduft. Gewürze ergeben hier Gewürzmet.
3. **Gärbottich:** am besten mit Methefe. Honig allein macht die Hefe nicht satt: Sie gärt dann doppelt so lang, und der Met wird schlechter. Drei Stück Obst, Malz oder Honigwabe genügen, auch kalt im Gärbottich.
4. **Reifefass:** Met reift am längsten, je nach Stärke und Hefe 4 bis 24 Tage. Gezapft wird in leere Weinflaschen.

| Einstellung | Wirkung |
|---|---|
| Kühl maischen (um 55 bis 60 °C) | der Blütenduft bleibt, der Honig braucht aber 8 bis 10 Minuten, bis er gelöst ist |
| Heiß maischen (ab 70 °C) | der Honig löst sich in wenigen Minuten, dafür verfliegt der Duft |

Mehr Obst, Trauben, Äpfel, Malz oder Gewürze ergeben eigene Sorten wie Fruchtmet, Traubenmet, Apfelmet, Braggot und Gewürzmet. Der Honig muss aber überwiegen.

## Der Weg zum Sekt

![Rüttelpulte und das Etikett eines Rieslingsekts](bilder/sekt.png)

Im **Rüttelpult** gärt fertiger Wein, Obstwein oder Met ein zweites Mal in der Flasche.

1. **Füllen:** bis zu 12 Flaschen, dazu Zucker (auch Sirup oder Honig) und Hefe. Am besten ist Sekthefe in einem kühlen Keller.
2. **Verkorken:** Zuckermenge einstellen. Die Gärung dauert 2 bis 4 Spieltage und bringt gut 1 % Alkohol dazu.
3. **Rütteln:** viermal, höchstens einmal am Tag, mit Rechtsklick. Eine Welle an der linken oder rechten Seite nimmt dir das ab und treibt gleich die ganze Reihe an.
4. **Liegen lassen:** Auf der Hefe wird der Sekt bis zum 10. Tag besser und bekommt einen Hauch Brioche.
5. **Degorgieren:** geduckt mit leerer Hand eine Flasche öffnen oder im Menü alle auf einmal.

| Zu beachten | Wirkung |
|---|---|
| Zucker | 24 g je Liter geben etwa 6 bar. Süßer Wein bringt eigenen Zucker mit |
| Mehr als 8 bar | Die Flasche platzt. Das Pult warnt vorher, verletzt wird niemand |
| Nicht gerüttelt | Der Sekt bleibt trüb und verliert Güte |
| **Pét-Nat** | höchstens 4 bar, nicht rütteln, in den ersten 3 Tagen öffnen: Hier gehört die Trübung dazu |
| Güte | steigt um höchstens 6. Stufe III erreicht nur, wer schon einen Wein ab Güte 85 einlegt |

Sekt wirkt wie sein Grundwein. Dazu sprüht eine kurze Zeit lang jeder deiner Treffer bunte Funken (Party-Starter der Brewery, ohne Schaden). Es gibt 17 Sorten, etwa Rieslingsekt, Crémant, Eissekt, Cidre bouché und Perlmet.

## Der Weg zum Schnaps

![Schnapsflaschen und das Etikett eines Gins](bilder/schnaps.png)

1. **Brennblase:** Feuer darunter, einen Eimer Kühlwasser aufgießen, vergorenen Sud mit der Sudkanne aus dem Gärbottich einfüllen. Er braucht mindestens 2 % Alkohol.
2. **Aromakorb, freiwillig:** bis zu vier Kräuter, Beeren, Hopfen oder Gewürze. Wacholder ergibt Gin.
3. **Brennen:** Aus 8 Portionen werden 4 Flaschen. Das Menü zeigt vorher, was herauskommt.
4. **Reifefass:** Schnaps einfüllen und mit einer leeren **Schnapsflasche** zapfen, klar sofort oder nach der Reife.

| Einstellung | Wirkung |
|---|---|
| Durchgänge (1 bis 3) | mehr = stärker und reiner, aber weniger Eigengeschmack. Ein Bier mit 5 % kommt auf etwa 25, 59 und 74 % |
| Feuer (1 bis 5) | sanft bewahrt den Duft und dauert länger. Ab Stufe 4 brennt der Schnaps an |
| Vorlauf (0 bis 10 %) | was zuerst kommt, wird weggegossen. Unter 3 % wird dir nach dem Trinken übel, über 4 % geht Duft verloren |
| Nachlauf (0 bis 30 %) | mehr = malziger und rauchiger. Über 15 % kostet er Güte |

- **Fassreife:** Holz im Reifefass färbt den Schnaps und macht aus Kornbrand Whisky, aus Traubenbrand Weinbrand. Der Höhepunkt liegt je nach Stärke bei 5 bis 30 Tagen, danach verliert er kaum noch.
- **Likör:** Zucker, Honig oder süßes Obst als kalte Gabe im Reifefass. Der Schnaps wird süß und verliert etwas Alkohol.
- **Magenbitter:** Bitterstoffe gehen beim Brennen kaum mit über. Bittere Kräuter wie Enzian deshalb erst im Reifefass zugeben.
- Schnaps lässt sich nicht noch einmal brennen. Fertig abgefüllte Flaschen nimmt die Brennblase nicht an.

Es gibt 38 Sorten, etwa Korn, Whisky, Rauchwhisky, Weinbrand, Kirschwasser, Rum, Wodka, Gin, Kräutergeist, Bärenfang und Enderbrand.

## Große Geräte

Die einfachen Geräte sind für den Anfang da. Für größere Mengen gibt es Maischbottich, Kelter, Sudkessel, Gärbottich, Brennblase und Reifefass auch groß. Die große Brennblase macht aus 64 Portionen 32 Schnäpse.

![Brauanlage](bilder/brauanlage.png)

1. Einen vollen Würfel aus 27 **Kesselblechen** bauen, 3 × 3 × 3.
2. Ihn mit einem leeren einfachen Gerät anklicken. Die angeklickte Seite wird vorn.

| | Einfach | Groß |
|---|---|---|
| Krüge oder Flaschen je Sud | 8 | 64 |
| Zutaten für denselben Geschmack | einfach | achtfach |
| Hefe je Sorte | 1 | 8, mit weniger dauert es bis zu dreimal so lang |
| Wasser je Sud | 1 Eimer | 1 Eimer |
| Feuer | darunter | unter einem der neun unteren Blöcke |
| Pumpen und Rohre | nein | ja |

Trichter dürfen an jede Stelle. Brichst du einen Block heraus, bekommst du Bleche und Gerät zurück, vom Sud bleiben höchstens 8 Krüge.

## Pumpen und Antrieb

![Anlage im Spiel](bilder/anlage_im_spiel.png)

- **Rohre** setzen am Stutzen an, unten in der Mitte jeder Seite. Ein **Ventil** sperrt die Leitung von Hand oder mit Redstone.
- Die **Pumpe** fördert in Richtung der Pfeile auf den vier roten Pfosten, sobald ein Gerät seinen Schritt beendet hat: Würze in den Sudkessel, gekochte Würze und Most in den Gärbottich, Jungbier und Jungwein in das Reifefass oder die Brennblase, Schnaps in das Reifefass. Wohin der Gärbottich abgibt, bestimmt das Rohr. Geduckt mit leerer Hand angeklickt, dreht sie die Richtung um. Ein Redstonesignal hält sie an. Das Laufrad hinter dem Glas dreht sich nur, wenn sie wirklich fördert.
- Liegt direkt hinter der Pumpe eine **Wasserquelle**, füllt sie Wasser in den Maischbottich oder Kühlwasser in die Brennblase.
- **Wasserrad:** dreht sich, wenn Wasser daran vorbeifließt. Je zwei fließende Felder rundum geben eine Kraft, höchstens 4. Stehendes Wasser zählt nicht, Blöcke im Weg halten es an.
- **Stirlingmotor:** Kraft 3, braucht nur eine Wärmequelle darunter.
- **Wellen** tragen die Drehung geradeaus, **Getriebe** um die Ecke. Im offenen Rahmen siehst du die Zahnräder laufen. Mehrere Antriebe addieren sich, mehrere Pumpen teilen sich die Kraft.
- **Tempo:** ein Krug je Sekunde und Kraft, höchstens 8.

Jade zeigt an der Pumpe, was sie gerade tut oder was ihr fehlt.

### Was die Einstellungen bewirken

| Einstellung | Wirkung |
|---|---|
| Keimdauer | länger = mehr Enzyme, weniger Korn. 4 Minuten sind ein guter Mittelweg |
| Darren | heißer und länger = dunkler, 15 °C mehr wirken wie die doppelte Zeit. Bis etwa 100 °C malzig, um 135 °C süß, ab 170 °C röstig. Ab 85 °C leiden die Enzyme |
| Brennstoff | Holz gibt Rauch, Kohle nicht |
| Maischen | um 62 °C stark und trocken, um 72 °C süß und vollmundig |
| Hopfengabe | 100 °C löst alle Bitterstoffe, 90 °C etwa die Hälfte, 80 °C ein Fünftel, unter 60 °C fast nichts. Umgekehrt bleibt kühl das Aroma erhalten |
| Kalte Gaben | im Gärbottich und Reifefass, volles Aroma. Hopfen schmeckt nach mehr als drei Tagen grasig |
| Gärtemperatur | kommt aus Klima, Jahreszeit und Lage. Kühl- und Heizaufsatz verschieben sie um bis zu 30 °C, das Menü zeigt die Umgebung und die Wirkung des Aufsatzes |
| Reife | Güte steigt bis zu einem Höhepunkt und fällt danach langsam |

## Hefen

Ein **Fangglas** mit Würze aufstellen und warten. Klima und Umgebung bestimmen, was sich ansiedelt. Jede Gärung gibt frische Hefe zurück, bis zur fünften Generation wird sie besser.

| Hefe | Temperatur | Charakter | Fundort |
|---|---|---|---|
| Backhefe | 20 bis 30 °C | einfach, bis 5,5 % | Hefe aus Farm & Charm |
| Obergärige Hefe | 15 bis 22 °C | fruchtig, rund | unter freiem Himmel, gemäßigtes Klima |
| Untergärige Hefe | 7 bis 13 °C | klar, malzig, langsam | kühle Höhlen und tiefe Keller |
| Weizenhefe | 18 bis 24 °C | fruchtig und würzig | neben Weizen, eigenem Getreide, Strohballen |
| Klosterhefe | 20 bis 28 °C | würzig, bis 13 % | neben Lesepult, Glocke, Bücherregal mit Schnitzwerk |
| Kveik | 30 bis 40 °C | fruchtig, sehr schnell | heiße Gegenden |
| Wildhefe | 15 bis 25 °C | herb, reift lange | an Beeren, Obstbäumen, Reben, Bienenstöcken |
| Milchsäurekultur | 30 bis 40 °C | sauer, braucht eine Hefe dazu | warm, neben Komposter und Kessel |
| Weinhefe | 12 bis 24 °C | sauber, fruchtig, bis 14 % | neben Weinreben und Weinregalen |
| Sekthefe | 10 bis 18 °C | neutral, sehr trocken, bis 17 % | kühle Keller mit Calcit oder Tropfstein |
| Methefe | 16 bis 24 °C | blumig, langsam, bis 15 % | neben Bienennestern und Bienenstöcken |

## Pflanzen züchten

Dieser Teil gehört seit 0.5.0 zum Mod Botanik und spielt sich wie vorher. Neu: Die Ernte ist normale Ware und taugt auch für Küche, Vinery und Tiere.

Ein **Zuchtrahmen** zwischen zwei reifen Pflanzen lässt einen Setzling wachsen. Auch Pflanzen anderer Mods zählen als Eltern. Saatgut hat vier Werte von 1 bis 10: Ertrag, Wuchs, Aroma, Stärke. Der Setzling bekommt die Mitte der Eltern, je Wert mit 20 % Chance einen Punkt mehr.

Neue Sorten entstehen mit 15 % Chance je Setzling:

| Gruppe | Kreuzungen |
|---|---|
| Getreide | Weizen × Gerste = Roggen · Weizen × Emmer = Dinkel · Gerste × Hafer = Nackthafer · Gerste × Roggen = Braugerste · Weizen × Roggen = Triticale · Braugerste × Roggen = Schwarzgerste · Braugerste × Triticale = Goldähre |
| Hopfen | Landhopfen × Berghopfen = Hallertauer · Landhopfen × Sonnenhopfen = Cascade · Berghopfen × Hallertauer = Saazer · Landhopfen × Hallertauer = Golding · Golding × Berghopfen = Fuggle |
| Beeren | Süßbeere × Erdbeere = Himbeere · Himbeere × Violette Bärentraube = Brombeere · Himbeere × Brombeere = Loganbeere · Dawnberry × Gloomberry = Dämmerbeere |
| Trauben | Rote × Weiße = Muskateller · Weiße × Weiße Taigatraube = Riesling · Rote × Rote Taigatraube = Spätburgunder · Rote × Rote Savannentraube = Dornfelder · Muskateller × Riesling = Traminer · Spätburgunder × Rote Dschungeltraube = Mitternachtsrebe |

Sehr ungleiche Paare geben mit 5 % Chance einen **Einschlag** weiter, zum Beispiel „Hopfen mit Chorus-Einschlag“. Er verschiebt ein Fünftel des Aromas.

**Saatgut finden:** Der wilde Hopfen der Brewery gibt je nach Klima Land-, Berg- oder Sonnenhopfen. Traubenbüsche von Vinery geben beim Abbauen manchmal Saatgut ihrer Sorte. Neue Wildpflanzen (Hirse, Buchweizen, Koriander, Wacholder, Gagel, Schafgarbe, Waldmeister, Ingwer, Holunder) wachsen nur in neu erzeugten Gebieten. In schon erkundeten Gebieten fällt ihr Saatgut selten aus Gras, wenn das Klima passt.

Passt nur Temperatur oder Feuchte, wachsen die Pflanzen mit 60 % Tempo, in der falschen Jahreszeit oder wenn beides nicht passt, mit 25 %. Sie gehen aber nicht ein.

![Pflanzen](bilder/pflanzen.png)

## Geschmack und Wirkung

Das stärkste Aroma bestimmt die Wirkung. Ab Güte 70 wirkt auch das zweitstärkste schwach mit.

**Bier:**

| Aroma | Wirkung | Aroma | Wirkung |
|---|---|---|---|
| malzig | Genährt | fruchtig | Pint-Charisma |
| süß | Gesättigt | blumig | Schneewittchen |
| bitter | Standhaft | würzig | Abstoßung |
| röstig | Schnelle Ausgrabungen | sauer | Ausgeruht |
| rauchig | Feuerschutz | | |

**Wein und Obstwein:**

| Aroma | Wirkung | Aroma | Wirkung |
|---|---|---|---|
| malzig | Genährt | fruchtig | Glück |
| süß | mehr Herzen | blumig | mehr Erfahrung |
| bitter | Rüstung | würzig | Klettern |
| röstig | Standfestigkeit | sauer | Wasserlaufen |
| rauchig | Nachtsicht | | |

**Met**, der Trunk für unterwegs:

| Aroma | Wirkung | Aroma | Wirkung |
|---|---|---|---|
| malzig | Gesättigt | fruchtig | höher springen |
| süß | schneller laufen | blumig | Bienenfreund |
| bitter | Unterwasseratmung | würzig | Endermen bleiben friedlich |
| röstig | Feuerschutz | sauer | schneller schwimmen |
| rauchig | Feuerschutz | | |

Mit **Bienenfreund** greifen dich Bienen nicht an, und ab und zu wächst eine Pflanze in deiner Nähe eine Stufe weiter.

**Schnaps**, der Mutmacher:

| Aroma | Wirkung | Aroma | Wirkung |
|---|---|---|---|
| malzig | Stärke | fruchtig | Held des Dorfes (Dorfbewohner geben Rabatt) |
| süß | Absorption | blumig | sanfter Fall |
| bitter | Magenputzer | würzig | Eile |
| röstig | Resistenz | sauer | Regeneration, nur ein Viertel so lang |
| rauchig | Unsichtbarkeit | | |

**Magenputzer** entfernt Gift. Absorption und Eile gehen bis Stufe II, alles andere bleibt bei Stufe I.

- **Güte** (0 bis 100) entsteht aus guter Ware, passenden Einstellungen, klarem Leitaroma und Reife. Sie bestimmt Dauer (höchstens 10 Minuten) und Stufe: ab 50 Stufe II, ab 85 Stufe III.
- **Ein Getränk löst das vorige ab**, Wirkungen stapeln sich nicht.
- **Alkohol** verlängert die Wirkung (gezählt werden höchstens 15 %) und macht betrunken (Effekt der Brewery). Ein Schnaps ab 40 % bringt gleich drei Stufen Rausch.
- **Wilde Zutaten** bringen eine Eigenheit mit Kehrseite, etwa Chorusfrucht, Leuchtsteinstaub oder Netherpfeffer.
- **Zutaten aus „Wesen der Fremde“** sind ebenfalls wild. Ihre Eigenheit hält halb so lang wie das Getränk:

| Zutat | Eigenheit | Kehrseite |
|---|---|---|
| Glutschleim | Kälteschutz | kurz Hunger |
| Frostessenz | Hitzeschutz | kurz langsamer |
| Wolkenflaum | sanfter Fall | schwächere Schläge |
| Bernsteinsplitter | schneller abbauen | langsamer laufen |
| Mondsplitter | Mondsegen: Wesen der Fremde greifen nicht von sich aus an | du leuchtest |
| Glimmsporen, Sternstaub | Nachtsicht | du leuchtest |
| Tatzelwurmschuppe | Giftfest | kurz Schwindel |
| Gelbes Tuch | Gelber Rausch: Aberrationen und Jenseitige lassen dich in Ruhe | Entrückung |

- **Wahlloses Mischen** ergibt immer ein trinkbares, aber schwaches Getränk.

## Etikett, Rezeptkarte, Braubuch

![Menüs der Geräte](bilder/menues.png)

- **Name:** im Reifefass eintragen. Er steht mit Braumeister, Stil, Alkohol, Güte und Aromen auf jedem Krug. Auf der Flasche stehen dazu Süße, Farbe und Jahrgang.
- **Rezeptkarte:** Rechtsklick auf ein gefülltes Reifefass schreibt das Rezept auf. Rechtsklick auf Malztenne, Darre, Maischbottich, Kelter, Sudkessel oder Brennblase stellt das Gerät danach ein. Braucht ein Rezept mehrere Malze, bringt jeder weitere Klick auf Malztenne oder Darre die Werte des nächsten.
- **Braubuch:** Anleitung, Geschmack entdeckter Sorten (Klima, Kreuzung und Saatgut stehen im Herbarium), Hefen, probierte Zutaten, gebraute Stile und eigene Rezepte. Jeder Spieler hat sein eigenes Wissen. Zum Suchen einfach lostippen: Gefunden werden bekannte Namen und alles, was auf der rechten Seite steht. Sorten und Stile lassen sich über die Bilder nach Gruppe oder Getränkeart filtern, unten steht, wie viele du schon entdeckt hast.

![Braubuch](bilder/braubuch.png)

## Rezepte der Geräte

| Gegenstand | Zutaten |
|---|---|
| Zuchtrahmen (2) | 6 Stöcke, 1 Seil (Farm & Charm) |
| Malztenne | 3 Bretter, 2 Holzstufen, 1 Wolle |
| Darre | 7 Ziegelsteinblöcke, 1 Eisengitter, 1 Ofen |
| Maischbottich | 5 Bretter, 1 Kupferbarren, 2 Eisenbarren, 1 Wassereimer |
| Kelter | 4 Bretter, 2 Holzstufen, 1 Kolben, 2 Eisenbarren |
| Sudkessel | 7 Kupferbarren, 1 Kessel |
| Gärbottich | 5 Bretter, 1 Holzstufe, 2 Eisenbarren, 1 Hefe (Farm & Charm) |
| Reifefass | 6 Bretter, 2 Eisenbarren, 1 Fass |
| Rüttelpult | 6 Bretter, 2 Stöcke, 1 Welle |
| Brennblase | 5 Kupferbarren, 2 Kupferblöcke, 1 Kessel, 1 Glasflasche |
| Schnapsflasche (4) | 3 Glasscheiben, 1 Brett |
| Fangglas (2) | 1 Glasflasche, 1 Papier, 1 Faden |
| Sudkanne | 5 Kupferbarren, 1 Eisenbarren, 1 Eimer |
| Kühlaufsatz | 4 Kupferbarren, 4 Eis |
| Heizaufsatz | 4 Kupferbarren, 4 Magmablöcke |
| Kesselblech (9) | 8 Kupferbarren, 1 Eisenbarren |
| Rohr (12) | 6 Kupferbarren, 2 Glasscheiben |
| Ventil (2) | 2 Rohre, 1 Eisenbarren, 1 roter Farbstoff |
| Pumpe | 4 Kupferbarren, 2 Rohre, 1 Kolben, 1 Redstone, 1 Welle |
| Welle (6) | 2 Holzstämme, 1 Eisenklumpen |
| Getriebe (2) | 4 Bretter, 4 Wellen, 1 Eisenbarren |
| Wasserrad | 4 Bretter, 4 Holzstufen, 1 Welle |
| Stirlingmotor | 5 Eisenbarren, 2 Kupferbarren, 1 Welle, 1 Kolben |
| Rezeptkarte (2) | 2 Papier, 1 schwarzer Farbstoff |
| Braubuch | 1 Buch, 1 leerer Bierkrug |

## Für Serverbetreiber

- **Wesen der Fremde:** Gnome ernten auch die Pflanzen von Botanik und legen Ernte und Saatgut in die Truhe. Aschkrähen fressen sie an, eine Vogelscheuche schützt davor. Sorte, Wuchsform und Seil bleiben dabei erhalten.
- **Zivilisation der Fremde:** Kleine Braugeräte zählen wie eine Werkbank (Gewicht 3, höchstens 8 je Chunk), große wie ein Amboss (Gewicht 6, höchstens 3 Blöcke je Chunk). Ändern lässt sich das in `data/brewmaster/fremde/zivilisation/`.
- **Einstellungen:** `zeitfaktor` (Dauer aller Vorgänge, 1 = normal) und `rausch` (Alkohol macht betrunken).
- **Werte ändern:** Brauprofile, Zutaten, Hefen, Stile und Wirkungen sind Datendateien unter `data/brewmaster/brewmaster/…`. Sie lassen sich über `kubejs/data` überschreiben und ergänzen, ohne den Mod neu zu bauen.
- **Befehle** (nur mit OP-Rechten): `/botanik saat <sorte> <wert>`, `/brewmaster hefe <stamm> <generation>`, `bier|wein|obstwein|met|schnaps <aroma> <guete> [eigenheit]`, `fertig <ort>` (Vorgang sofort beenden), `reife <ort> <tage>`, `wissen alles|nichts`.
