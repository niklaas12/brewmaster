package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.gebraeu.Brennrechner;
import fantasyserver.brewmaster.gebraeu.Brand;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Aromen;
import fantasyserver.brewmaster.gebraeu.Braurechner;
import fantasyserver.brewmaster.gebraeu.Darrrechner;
import fantasyserver.brewmaster.gebraeu.Gabe;
import fantasyserver.brewmaster.gebraeu.Gabenrechner;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Kelterrechner;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.gebraeu.Weinwerte;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.geraet.Kesselplan;
import fantasyserver.brewmaster.hefe.Hefestamm;
import fantasyserver.brewmaster.zutat.Profil;
import fantasyserver.brewmaster.zutat.Roestung;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;

import static fantasyserver.brewmaster.test.TestHilfe.daten;
import static fantasyserver.brewmaster.test.TestHilfe.gleich;
import static fantasyserver.brewmaster.test.TestHilfe.pruefe;

/** Die Rechenlogik ohne Geraete: Darre, Gaben, Hefe, Reife und die Balance. */
@GameTestHolder(Brewmaster.MOD_ID)
@PrefixGameTestTemplate(false)
public class RechnerTests
{
    private static final String TEMPLATE = "leer";

    private static Profil gerste(final GameTestHelper h)
    {
        return daten(h).profile().get(Mischung.id("sorte/gerste"));
    }

    private static Darrrechner.Ergebnis malz(final Profil p, final int temperatur, final int sekunden)
    {
        return Darrrechner.roeste(p, 240, new Roestung(temperatur, sekunden, false));
    }

    /** Mehr Grad oder mehr Zeit macht dunkler, ueber den ganzen Regelbereich ohne Spruenge. */
    @GameTest(template = TEMPLATE)
    public static void darreOhneStufen(final GameTestHelper h)
    {
        for (int t = Darrrechner.MIN_TEMPERATUR; t <= Darrrechner.MAX_TEMPERATUR; t++)
        {
            for (int s = Darrrechner.MIN_SEKUNDEN; s <= Darrrechner.MAX_SEKUNDEN; s += Darrrechner.SCHRITT_SEKUNDEN)
            {
                final double c = Darrrechner.farbe(t, s);
                if (t > Darrrechner.MIN_TEMPERATUR)
                {
                    final double vorher = Darrrechner.farbe(t - 1, s);
                    pruefe(c >= vorher && c <= vorher * 1.06 + 0.01, "Sprung bei " + t + " Grad, " + s + " s: " + vorher + " -> " + c);
                }
                if (s > Darrrechner.MIN_SEKUNDEN)
                {
                    pruefe(c >= Darrrechner.farbe(t, s - Darrrechner.SCHRITT_SEKUNDEN), "Laenger ist heller bei " + t + " Grad, " + s + " s");
                }
            }
        }
        // Jedes Grad und jede halbe Minute zaehlt: benachbarte Einstellungen geben nie genau dasselbe Malz
        final Profil g = gerste(h);
        for (int t = 70; t < 200; t++)
        {
            pruefe(!malz(g, t, 300).equals(malz(g, t + 1, 300)), "Kein Unterschied zwischen " + t + " und " + (t + 1) + " Grad");
        }
        h.succeed();
    }

    /** Lang und mild schmeckt anders als kurz und heiss, auch bei gleicher Farbe. */
    @GameTest(template = TEMPLATE)
    public static void gleicheFarbeAndererGeschmack(final GameTestHelper h)
    {
        final Darrrechner.Ergebnis mild = malz(gerste(h), 126, 1200);
        final Darrrechner.Ergebnis heiss = malz(gerste(h), 180, 90);
        pruefe(Math.abs(mild.profil().ebc() / heiss.profil().ebc() - 1) < 0.2, "Farben zu verschieden: " + mild.profil().ebc() + " und " + heiss.profil().ebc());
        gleich(Aroma.SUESS, mild.profil().aromen().leit(), "Mildes Malz");
        gleich(Aroma.ROESTIG, heiss.profil().aromen().leit(), "Heisses Malz");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void enzymeUndFehler(final GameTestHelper h)
    {
        final Profil g = gerste(h);
        float vorher = 9;
        for (int t = 60; t <= 230; t += 10)
        {
            final float e = malz(g, t, 300).enzym();
            pruefe(e <= vorher, "Enzymkraft steigt bei " + t);
            vorher = e;
        }
        pruefe(malz(g, 80, 300).enzym() > 0.8, "Helles Malz hat kaum Enzyme");
        pruefe(malz(g, 200, 300).enzym() < 0.02, "Roestmalz hat noch Enzyme");
        gleich(0F, Darrrechner.roeste(g, 0, new Roestung(80, 300, false)).enzym(), "Ungekeimtes Korn");
        pruefe(malz(g, 55, 60).feuchte() > 0.5, "Zu kurz gedarrt ist nicht feucht");
        pruefe(malz(g, 230, 1200).verbrannt() > 0.8, "230 Grad ueber 20 Minuten verbrennt nicht");
        pruefe(malz(g, 80, 300).verbrannt() < 0.01, "Helles Malz verbrennt");
        pruefe(Darrrechner.roeste(g, 240, new Roestung(85, 600, true)).profil().aromen().leit() == Aroma.RAUCHIG, "Holz macht keinen Rauch");
        h.succeed();
    }

    /** Die Temperatur der Wuerze entscheidet, wie viel Bittere geloest wird. */
    @GameTest(template = TEMPLATE)
    public static void hopfenNachTemperatur(final GameTestHelper h)
    {
        final Profil hopfen = daten(h).profile().get(Mischung.id("sorte/cascade"));
        final Gabenrechner.Ergebnis kochend = Gabenrechner.heiss(hopfen, 6, 100, 300, 12);
        final Gabenrechner.Ergebnis neunzig = Gabenrechner.heiss(hopfen, 6, 90, 300, 12);
        final Gabenrechner.Ergebnis achtzig = Gabenrechner.heiss(hopfen, 6, 80, 300, 12);
        final Gabenrechner.Ergebnis warm = Gabenrechner.heiss(hopfen, 6, 55, 300, 12);
        final Gabenrechner.Ergebnis kalt = Gabenrechner.kalt(hopfen, 6, 2);
        pruefe(Math.abs(neunzig.bitter() / kochend.bitter() - 0.5) < 0.07, "90 Grad loest nicht die Haelfte: " + neunzig.bitter() / kochend.bitter());
        pruefe(Math.abs(achtzig.bitter() / kochend.bitter() - 0.2) < 0.05, "80 Grad loest nicht ein Fuenftel: " + achtzig.bitter() / kochend.bitter());
        pruefe(warm.bitter() < kochend.bitter() * 0.05, "55 Grad loest noch viel");
        gleich(0F, kalt.bitter(), "Bittere beim Stopfen");
        pruefe(kochend.aromen().summe() < neunzig.aromen().summe() && neunzig.aromen().summe() < achtzig.aromen().summe() && achtzig.aromen().summe() < warm.aromen().summe()
                && warm.aromen().summe() <= kalt.aromen().summe() * 1.02, "Aroma steigt nicht mit sinkender Temperatur");
        pruefe(Gabenrechner.heiss(hopfen, 6, 100, 60, 12).bitter() < kochend.bitter(), "Kochzeit wirkt nicht auf die Bittere");
        pruefe(Gabenrechner.heiss(hopfen, 6, 100, 300, 24).bitter() < kochend.bitter(), "Starke Wuerze loest nicht weniger");
        pruefe(Gabenrechner.grasig(hopfen, 2) == 0 && Gabenrechner.grasig(hopfen, 7) > 5, "Zu lange gestopft wird nicht grasig");
        // Gewuerze brauchen Hitze, Honig verliert sie
        final Profil honig = daten(h).profile().get(Mischung.id("zutat/honig"));
        pruefe(Gabenrechner.heiss(honig, 4, 100, 300, 12).aromen().summe() < Gabenrechner.heiss(honig, 4, 60, 300, 12).aromen().summe() * 0.5, "Honig verliert gekocht keinen Duft");
        h.succeed();
    }

    /** Der Plan des Kessels heizt und kuehlt so, dass jede Gabe ihre Temperatur bekommt. */
    @GameTest(template = TEMPLATE)
    public static void kesselplan(final GameTestHelper h)
    {
        final Posten p = new Posten(Mischung.roh("sorte/cascade", 1), 4);
        final Kesselplan k = new Kesselplan(List.of(new Gabe(p, 100, 240), new Gabe(p, 80, 120)));
        pruefe(k.dauer() >= 360, "Plan zu kurz: " + k.dauer());
        double max = 0;
        for (int s = 0; s <= k.dauer(); s++)
        {
            max = Math.max(max, k.temperatur(s));
            pruefe(s == 0 || Math.abs(k.temperatur(s) - k.temperatur(s - 1)) <= 5, "Temperatursprung bei " + s + " s");
        }
        gleich(100L, Math.round(max), "Hoechste Temperatur");
        gleich(80L, Math.round(k.temperatur(k.dauer() - 1)), "Temperatur am Ende");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void maischtemperatur(final GameTestHelper h)
    {
        final Mischung.Daten d = daten(h);
        final Gebraeu kuehl = new Mischung().mit(Mischung.malz("gerste", 2, 80, 300), 16).maische(62).hefe(18, 3, "obergaerig").braue(d);
        final Gebraeu heiss = new Mischung().mit(Mischung.malz("gerste", 2, 80, 300), 16).maische(72).hefe(18, 3, "obergaerig").braue(d);
        pruefe(kuehl.alkohol() > heiss.alkohol() + 0.8, "62 Grad ist nicht staerker als 72: " + kuehl.alkohol() + " und " + heiss.alkohol());
        pruefe(heiss.aromen().wert(Aroma.SUESS) > kuehl.aromen().wert(Aroma.SUESS) + 3, "72 Grad ist nicht suesser");
        final Gebraeu roest = new Mischung().mit(Mischung.malz("gerste", 2, 210, 480), 16).maische(66).hefe(18, 3, "obergaerig").braue(d);
        pruefe(roest.alkohol() < 2.5 && roest.ebc() > 120 && roest.guete() < 40, "Reines Roestmalz ist nicht dunkel und schwach: " + roest);
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void hefestaemme(final GameTestHelper h)
    {
        final Mischung.Daten d = daten(h);
        for (final Map.Entry<ResourceLocation, Hefestamm> e : d.hefen().entrySet())
        {
            final Hefestamm s = e.getValue();
            final double mitte = (s.minTemperatur() + s.maxTemperatur()) / 2.0;
            gleich(1F, Braurechner.passt(s, mitte), e.getKey() + " im Fenster");
            pruefe(Braurechner.passt(s, s.maxTemperatur() + 5) < 0.5 && Braurechner.passt(s, s.minTemperatur() - 9) == 0, e.getKey() + " ausserhalb des Fensters");
            final Braurechner.Hefegabe g = new Braurechner.Hefegabe(e.getKey(), s, 1);
            pruefe(Braurechner.gaertage(List.of(g), s.minTemperatur() - 9) > Braurechner.gaertage(List.of(g), mitte), e.getKey() + " gaert ausserhalb nicht langsamer");
            // Ein sehr starker Sud: Die Grenze des Stamms gilt
            final Mischung stark = new Mischung().mit(Mischung.malz("braugerste", 3, 80, 300), 60).maische(62).hefe((int) mitte, 3, e.getKey().getPath());
            pruefe(stark.braue(d).alkohol() <= s.alkoholgrenze() + 0.05, e.getKey() + " ueberschreitet seine Alkoholgrenze");
            final Mischung daneben = stark.kopie();
            daneben.gaerTemperatur = s.maxTemperatur() + 8;
            pruefe(daneben.braue(d).guete() < stark.braue(d).guete(), e.getKey() + " leidet nicht unter falscher Temperatur");
        }
        pruefe(Braurechner.generationsbonus(5) > Braurechner.generationsbonus(1) && Braurechner.generationsbonus(9) < Braurechner.generationsbonus(5), "Generationen der Hefe");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void reife(final GameTestHelper h)
    {
        pruefe(bonus(0, Getraenkeart.BIER) < bonus(2, Getraenkeart.BIER) && bonus(2, Getraenkeart.BIER) < bonus(4, Getraenkeart.BIER), "Reife steigt nicht");
        pruefe(bonus(10, Getraenkeart.BIER) < bonus(4, Getraenkeart.BIER), "Ueberlagert ist nicht schlechter");
        pruefe(bonus(10, Getraenkeart.WEIN) > bonus(10, Getraenkeart.BIER) && bonus(10, Getraenkeart.WEIN) < bonus(4, Getraenkeart.WEIN), "Wein haelt sich nicht laenger als Bier");
        final Mischung.Daten d = daten(h);
        final Hefestamm wein = d.hefen().get(Mischung.id("weinhefe"));
        final Sud rot = Meisterbiere.weine().get("rotwein").vergoren(d);
        final Sud weiss = Meisterbiere.weine().get("weisswein").vergoren(d);
        final double a = Braurechner.hoehepunkt(rot, List.of(wein));
        final double b = Braurechner.hoehepunkt(weiss, List.of(wein));
        pruefe(a > b && b >= 3 && a <= 20, "Hoehepunkt: rot " + a + ", weiss " + b);
        h.succeed();
    }

    private static double bonus(final double tage, final Getraenkeart art)
    {
        return Braurechner.reifebonus(tage, 4, art);
    }

    /** Standzeit faerbt und bringt Gerbstoff, Druck bringt Saft und ab Stufe 4 Fehler. */
    @GameTest(template = TEMPLATE)
    public static void kelter(final GameTestHelper h)
    {
        final Mischung.Daten d = daten(h);
        final List<Braurechner.Schuettung> trauben = schuettung(d, "sorte/rote_traube", 24);
        gleich("weiss", farbe(Kelterrechner.presse(trauben, 0, 2)), "Rote Trauben ohne Standzeit");
        gleich("rose", farbe(Kelterrechner.presse(trauben, 120, 2)), "Zwei Minuten");
        gleich("rot", farbe(Kelterrechner.presse(trauben, 300, 2)), "Fuenf Minuten");
        gleich("weiss", farbe(Kelterrechner.presse(schuettung(d, "sorte/weisse_traube", 24), 1200, 2)), "Weisse Trauben");
        Sud vorher = Kelterrechner.presse(trauben, 0, 2);
        for (int s = 30; s <= Kelterrechner.HOECHSTE_STANDZEIT; s += 30)
        {
            final Sud x = Kelterrechner.presse(trauben, s, 2);
            pruefe(x.bitter() > vorher.bitter() && x.herkunft().rot() > vorher.herkunft().rot() && x.aromen().summe() > vorher.aromen().summe(), "Standzeit wirkt nicht bei " + s);
            vorher = x;
        }
        for (int p = 2; p <= Kelterrechner.HOECHSTER_DRUCK; p++)
        {
            pruefe(Kelterrechner.presse(trauben, 300, p).extrakt() > Kelterrechner.presse(trauben, 300, p - 1).extrakt(), "Druck " + p + " bringt nicht mehr Saft");
        }
        gleich(0F, Kelterrechner.presse(trauben, 300, 3).abzug(), "Druck 3 schadet");
        pruefe(Kelterrechner.presse(trauben, 300, 5).abzug() > Kelterrechner.presse(trauben, 300, 4).abzug() && Kelterrechner.presse(trauben, 300, 4).abzug() > 2, "Druck 4 und 5 schaden nicht");
        gleich(0F, Kelterrechner.presse(List.of(), 300, 3).extrakt(), "Leere Kelter");
        h.succeed();
    }

    private static List<Braurechner.Schuettung> schuettung(final Mischung.Daten d, final String zutat, final int menge)
    {
        return List.of(new Braurechner.Schuettung(Mischung.verarbeitet(d, Mischung.roh(zutat, 2)), 2, menge));
    }

    private static String farbe(final Sud s)
    {
        return Weinwerte.farbe(s.art(), s.herkunft().rot());
    }

    /** Die Mischung entscheidet ueber die Art. Zucker und Gewuerze aendern sie nicht. */
    @GameTest(template = TEMPLATE)
    public static void artDesGetraenks(final GameTestHelper h)
    {
        final Mischung.Daten d = daten(h);
        final Mischung bier = new Mischung().mit(Mischung.malz("gerste", 2, 80, 300), 14).hefe(18, 3, "obergaerig");
        gleich("bier", bier.kopie().mit(Mischung.roh("zutat/kirsche", 2), 8).braue(d).art(), "Bier mit Kirschen");
        gleich("bier", bier.kopie().mit(Mischung.roh("zutat/zucker", 2), 30).braue(d).art(), "Bier mit viel Zucker");
        final Mischung most = new Mischung().mit(Mischung.roh("sorte/rote_traube", 2), 24).kelter(10, 3).hefe(18, 5, "weinhefe");
        gleich("wein", most.braue(d).art(), "Trauben");
        gleich("wein", most.kopie().kalt(Mischung.roh("zutat/zucker", 2), 10).braue(d).art(), "Trauben mit Zucker");
        gleich("obstwein", most.kopie().mit(Mischung.roh("zutat/apfel", 2), 64).braue(d).art(), "Trauben mit mehr Aepfeln");
        gleich("met", new Mischung().mit(Mischung.roh("zutat/honig", 2), 12).hefe(20, 5, "methefe").braue(d).art(), "Honig");
        gleich("obstwein", new Mischung().mit(Mischung.roh("zutat/zucker", 2), 14).hefe(18, 5, "weinhefe").braue(d).art(), "Nur Zucker");
        pruefe(new Mischung().mit(Mischung.roh("zutat/zucker", 3), 20).hefe(18, 5, "weinhefe").braue(d).guete() < 45, "Zuckerwasser wird ein guter Wein");
        // Gekochter Most verliert, ungekochte Wuerze auch
        final Sud roh = Kelterrechner.presse(schuettung(d, "sorte/rote_traube", 24), 300, 2);
        pruefe(Braurechner.kochfehler(roh) == 0 && Braurechner.kochfehler(Braurechner.gekocht(roh)) > 5, "Kochen schadet dem Most nicht");
        final Sud wuerze = new Sud(Sud.WUERZE, 12, 0.7F, Aromen.von(Aroma.MALZIG, 10), 0, 8, 60, 0, 0, 0, Rezept.LEER);
        gleich(Getraenkeart.BIER, wuerze.art(), "Sud ohne Herkunft");
        pruefe(Braurechner.kochfehler(wuerze) > 5 && Braurechner.kochfehler(Braurechner.gekocht(wuerze)) == 0, "Ungekochte Wuerze schadet nicht");
        h.succeed();
    }

    /** Alte Speicherstaende kennen weder Herkunft noch Weinwerte. */
    @GameTest(template = TEMPLATE)
    public static void alteSude(final GameTestHelper h)
    {
        final Sud s = new Sud(Sud.GEKOCHT, 12, 0.7F, Aromen.von(Aroma.MALZIG, 10), 20, 8, 60, 0, 0, 0, Rezept.LEER);
        final com.google.gson.JsonObject alt = Sud.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, s).getOrThrow().getAsJsonObject();
        alt.remove("herkunft");
        gleich(s, Sud.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, alt).getOrThrow(), "Alter Sud");
        final Sud wein = Meisterbiere.weine().get("rotwein").vergoren(daten(h));
        gleich(wein, Sud.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, Sud.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, wein).getOrThrow()).getOrThrow(), "Neuer Sud");
        final Gebraeu g = Meisterbiere.weine().get("rotwein").braue(daten(h));
        gleich(g, Gebraeu.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, Gebraeu.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, g).getOrThrow()).getOrThrow(), "Flasche");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void klassischeWeine(final GameTestHelper h)
    {
        final Mischung.Daten d = daten(h);
        Meisterbiere.weine().forEach((stil, m) -> {
            final Gebraeu g = m.braue(d);
            gleich(stil, g.stil().map(ResourceLocation::getPath).orElse("-"), "Stil");
            pruefe(g.guete() >= 65 && g.guete() < 90, stil + " hat Guete " + g.guete());
            pruefe(g.alkohol() > 4 && g.alkohol() <= 14, stil + " hat " + g.alkohol() + " % Alkohol");
        });
        h.succeed();
    }

    /** Bekannte Rezepte ergeben den Stil, den ein Brauer erwartet, und ein gutes Bier. */
    @GameTest(template = TEMPLATE)
    public static void klassischeRezepte(final GameTestHelper h)
    {
        final Mischung.Daten d = daten(h);
        Meisterbiere.alle().forEach((stil, m) -> {
            final Gebraeu g = m.braue(d);
            gleich(stil, g.stil().map(ResourceLocation::getPath).orElse("-"), "Stil");
            if (stil.equals("hausbier"))
            {
                pruefe(g.guete() >= 50 && g.guete() < 72, "Einstiegsbier hat Guete " + g.guete());
            }
            else
            {
                pruefe(g.guete() >= 65 && g.guete() < 90, stil + " hat Guete " + g.guete());
                pruefe(g.alkohol() > 1.5 && g.alkohol() < 9, stil + " hat " + g.alkohol() + " % Alkohol");
            }
        });
        h.succeed();
    }

    /** Brennen verdichtet, rettet aber nichts. Jeder Regler hat einen Preis. */
    @GameTest(template = TEMPLATE)
    public static void brennenRechnet(final GameTestHelper h)
    {
        final Mischung.Daten d = daten(h);
        final Sud wein = Meisterbiere.weine().get("weisswein").vergoren(d);
        pruefe(Brennrechner.alkohol(5, 1) < Brennrechner.alkohol(5, 2) && Brennrechner.alkohol(5, 2) < Brennrechner.alkohol(5, 3) && Brennrechner.alkohol(17, 3) < 90, "Alkohol je Durchgang");
        final Sud gut = brand(wein, 2, 2, 4, 5);
        gleich(Sud.GEBRANNT, gut.phase(), "Phase");
        gleich(Getraenkeart.SCHNAPS, gut.art(), "Art");
        pruefe(gut.rohguete() <= wein.rohguete() && gut.abzug() >= wein.abzug(), "Brennen bessert den Wein: " + gut);
        pruefe(brand(wein, 2, 5, 4, 5).abzug() > gut.abzug() + 10, "Grosses Feuer schadet nicht");
        pruefe(brand(wein, 2, 2, 0, 5).abzug() > gut.abzug() + 10, "Vorlauf schadet nicht");
        pruefe(brand(wein, 2, 2, 10, 5).aromen().summe() < gut.aromen().summe(), "Zu viel Vorlauf kostet keinen Duft");
        pruefe(brand(wein, 2, 2, 4, 30).abzug() > gut.abzug() + 10, "Zu viel Nachlauf schadet nicht");
        pruefe(brand(wein, 3, 2, 4, 5).aromen().summe() < gut.aromen().summe(), "Dritter Durchgang nimmt kein Aroma");
        pruefe(!Brennrechner.geeignet(gut) && Brennrechner.geeignet(wein), "Schnaps laesst sich noch einmal brennen");
        pruefe(Brennrechner.sekunden(2, 1) > Brennrechner.sekunden(2, 5), "Sanftes Feuer ist nicht langsamer");
        // Hin und zurueck durch den Speicher
        final var nbt = Sud.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, gut).getOrThrow();
        gleich(gut, Sud.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, nbt).getOrThrow(), "Sud nach dem Laden");
        final Gebraeu g = Meisterbiere.braende().get("gin").braue(d);
        gleich(g, Gebraeu.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, Gebraeu.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, g).getOrThrow()).getOrThrow(), "Gebraeu nach dem Laden");
        // Was vor den Schnaepsen gespeichert wurde, kennt kein Feld brand
        final Gebraeu bier = Meisterbiere.alle().get("helles").braue(d);
        final var alt = (net.minecraft.nbt.CompoundTag) Gebraeu.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, bier).getOrThrow();
        pruefe(!alt.contains("brand"), "Bier speichert einen Brand");
        gleich(bier, Gebraeu.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, alt).getOrThrow(), "Altes Bier");
        h.succeed();
    }

    private static Sud brand(final Sud s, final int durchgaenge, final int feuer, final int vorlauf, final int nachlauf)
    {
        return Brennrechner.brenne(s, new Brand(durchgaenge, feuer, vorlauf, nachlauf, List.of()), List.of());
    }

    @GameTest(template = TEMPLATE)
    public static void klassischeBraende(final GameTestHelper h)
    {
        final Mischung.Daten d = daten(h);
        Meisterbiere.braende().forEach((stil, m) -> {
            final Gebraeu g = m.braue(d);
            gleich(stil, g.stil().map(ResourceLocation::getPath).orElse("-"), "Stil");
            pruefe(g.guete() >= 65 && g.guete() < 90, stil + " hat Guete " + g.guete());
            pruefe(g.alkohol() > 30 && g.alkohol() < 85, stil + " hat " + g.alkohol() + " % Alkohol");
            pruefe(g.dauer() <= Gebraeu.HOECHSTDAUER, stil + " wirkt zu lange");
        });
        h.succeed();
    }

    @GameTest(template = TEMPLATE, timeoutTicks = 200)
    public static void balance(final GameTestHelper h)
    {
        final Balance b = Balance.pruefe(daten(h));
        b.bericht.forEach(z -> Brewmaster.LOGGER.info("Balance: {}", z));
        pruefe(b.fehler.isEmpty(), String.join("; ", b.fehler.stream().distinct().limit(5).toList()));
        h.succeed();
    }

    /** Gleiche Einstellung gibt genau gleiches Malz, damit es stapelt. */
    @GameTest(template = TEMPLATE)
    public static void aromenRechnen(final GameTestHelper h)
    {
        final Aromen a = Aromen.von(Aroma.MALZIG, 2).plus(Aroma.BITTER, 1);
        gleich(Aroma.MALZIG, a.leit(), "Leitaroma");
        gleich(Aroma.BITTER, a.zweites(), "Zweites Aroma");
        pruefe(Math.abs(a.prozent().summe() - 100) < 0.01, "Prozent ergeben nicht 100");
        gleich(malz(gerste(h), 93, 390), malz(gerste(h), 93, 390), "Gleiche Einstellung");
        h.succeed();
    }
}
