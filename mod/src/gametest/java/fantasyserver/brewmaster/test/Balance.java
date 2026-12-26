package fantasyserver.brewmaster.test;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Sektrechner;
import fantasyserver.brewmaster.gebraeu.Stil;
import fantasyserver.brewmaster.hefe.Hefestamm;
import fantasyserver.brewmaster.zutat.Profil;
import fantasyserver.brewmaster.zutat.Zutat;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Balance-Pruefung: wuerfelt viele Mischungen und sucht fuer jedes Aroma die besten. Laeuft als GameTest und als eigenes Programm
 * ({@code gradlew balance}), das zusaetzlich die Zahlen ausgibt.
 */
final class Balance
{
    private static final int ZUFALL = 20000;
    private static final int SUCHEN = 24;
    private static final int SCHRITTE = 900;

    final List<String> bericht = new ArrayList<>();
    final List<String> fehler = new ArrayList<>();

    private void pruefe(final boolean gut, final String text)
    {
        if (!gut)
        {
            fehler.add(text);
        }
    }

    static Balance pruefe(final Mischung.Daten d)
    {
        final Balance b = new Balance();
        final Random z = new Random(4711);
        final Map<Aroma, Integer> leit = new EnumMap<>(Aroma.class);
        final Map<String, Integer> stile = new TreeMap<>();
        final int[] stufen = new int[3];
        double summe = 0;
        for (int i = 0; i < ZUFALL; i++)
        {
            final Gebraeu g = Mischung.zufall(d, z, 2).braue(d);
            b.gueltig(g);
            summe += g.guete();
            stufen[g.stufe()]++;
            leit.merge(g.aromen().leit(), 1, Integer::sum);
            stile.merge(g.stil().map(ResourceLocation::getPath).orElse("-"), 1, Integer::sum);
        }
        final double mittel = summe / ZUFALL;
        b.bericht.add(String.format(Locale.ROOT, "Zufall (gute Ware): Guete im Mittel %.1f, Stufe I/II/III %d/%d/%d", mittel, stufen[0], stufen[1], stufen[2]));
        b.bericht.add("Leitaroma: " + leit);
        b.bericht.add("Stile: " + stile);
        b.pruefe(mittel < 45, "Zufallsmischungen sind zu gut: " + mittel);
        b.pruefe(stufen[2] < ZUFALL / 500, "Zufall trifft zu oft Stufe III: " + stufen[2]);

        b.arten(d, new Random(815));
        b.spitze(d, Getraenkeart.BIER);
        b.spitze(d, Getraenkeart.WEIN);
        b.spitze(d, Getraenkeart.MET);
        b.braende(d, new Random(1234));
        b.spitze(d, Getraenkeart.SCHNAPS);
        return b;
    }

    /** Die Art folgt aus der Mischung: Aus dem Maischbottich soll fast immer Bier kommen, aus der Kelter nie. */
    private void arten(final Mischung.Daten d, final Random z)
    {
        final Map<String, Integer> gemaischt = new TreeMap<>();
        final Map<String, Integer> gekeltert = new TreeMap<>();
        final Map<String, Integer> stile = new TreeMap<>();
        final int n = ZUFALL / 4;
        double summe = 0;
        int spitze = 0;
        double metsumme = 0;
        int perlend = 0;
        int perlspitze = 0;
        double perlplus = 0;
        final Map<String, Integer> sekte = new TreeMap<>();
        int metspitze = 0;
        final Map<String, Integer> mete = new TreeMap<>();
        for (int i = 0; i < n; i++)
        {
            gemaischt.merge(Mischung.zufall(d, z, 2).braue(d).art(), 1, Integer::sum);
            final Gebraeu g = Mischung.zufallswein(d, z, 2).braue(d);
            gueltig(g);
            gekeltert.merge(g.art(), 1, Integer::sum);
            stile.merge(g.stil().map(ResourceLocation::getPath).orElse("-"), 1, Integer::sum);
            summe += g.guete();
            spitze += g.stufe() == 2 ? 1 : 0;
            final Gebraeu m = Mischung.zufallsmet(d, z, 2).braue(d);
            gueltig(m);
            mete.merge(m.typ() == Getraenkeart.MET ? m.stil().map(ResourceLocation::getPath).orElse("-") : "kein Met", 1, Integer::sum);
            for (final Gebraeu w : List.of(g, m))
            {
                final Gebraeu s = sekt(d, w);
                if (s != null)
                {
                    gueltig(s);
                    perlend++;
                    perlspitze += s.stufe() == 2 ? 1 : 0;
                    perlplus += s.guete() - w.guete();
                    sekte.merge(s.stil().map(ResourceLocation::getPath).orElse("-"), 1, Integer::sum);
                }
            }
            metsumme += m.guete();
            metspitze += m.stufe() == 2 ? 1 : 0;
        }
        bericht.add("Arten gemaischt " + gemaischt + ", gekeltert " + gekeltert);
        bericht.add(String.format(Locale.ROOT, "Zufall Kelter: Guete im Mittel %.1f, Stufe III %d von %d", summe / n, spitze, n));
        bericht.add("Stile Kelter: " + stile);
        bericht.add(String.format(Locale.ROOT, "Zufall Met: Guete im Mittel %.1f, Stufe III %d von %d, ", metsumme / n, metspitze, n) + mete);
        bericht.add(String.format(Locale.ROOT, "Zufall Sekt: %d von %d moeglich, Guete im Mittel %+.1f, Stufe III %d, ", perlend, 2 * n, perlplus / perlend, perlspitze) + sekte);
        pruefe(perlspitze < n / 100, "Zufallssekte treffen zu oft Stufe III: " + perlspitze);
        pruefe(!sekte.containsKey("-"), "Sekt ohne Stil: " + sekte);
        pruefe(metsumme / n < 50, "Zufallsmete sind zu gut: " + metsumme / n);
        pruefe(metspitze < n / 300, "Zufallsmete treffen zu oft Stufe III: " + metspitze);
        pruefe(gemaischt.getOrDefault("bier", 0) > n * 0.8, "Aus dem Maischbottich kommt zu selten Bier: " + gemaischt);
        pruefe(gekeltert.getOrDefault("bier", 0) == 0, "Aus der Kelter kommt Bier: " + gekeltert);
        pruefe(summe / n < 50, "Zufallsweine sind zu gut: " + summe / n);
        pruefe(spitze < n / 300, "Zufallsweine treffen zu oft Stufe III: " + spitze);
    }

    /** Irgendein Getraenk, irgendwie gebrannt. */
    private void braende(final Mischung.Daten d, final Random z)
    {
        final int n = ZUFALL / 4;
        final Map<String, Integer> stile = new TreeMap<>();
        double summe = 0;
        int spitze = 0;
        for (int i = 0; i < n; i++)
        {
            final Mischung m = switch (i % 3)
            {
                case 0 -> Mischung.zufall(d, z, 2);
                case 1 -> Mischung.zufallswein(d, z, 2);
                default -> Mischung.zufallsmet(d, z, 2);
            };
            m.brand = Mischung.zufallsbrand(d, z, 2);
            m.reifetage = z.nextInt(31);
            final Gebraeu g = m.braue(d);
            gueltig(g);
            summe += g.guete();
            spitze += g.stufe() == 2 ? 1 : 0;
            stile.merge(g.stil().map(ResourceLocation::getPath).orElse("-"), 1, Integer::sum);
        }
        bericht.add(String.format(Locale.ROOT, "Zufall Schnaps: Guete im Mittel %.1f, Stufe III %d von %d, ", summe / n, spitze, n) + stile);
        pruefe(summe / n < 50, "Zufallsschnaepse sind zu gut: " + summe / n);
        pruefe(spitze < n / 300, "Zufallsschnaepse treffen zu oft Stufe III: " + spitze);
        pruefe(!stile.containsKey("-"), "Schnaps ohne Stil: " + stile);
    }

    /** Mit der besten Behandlung im Ruettelpult: passender Zucker, kuehl, geruettelt, zehn Tage. Null, wenn die Hefe es nicht schafft. */
    private static Gebraeu sekt(final Mischung.Daten d, final Gebraeu g)
    {
        final Hefestamm h = d.hefen().get(Mischung.id("sekthefe"));
        for (int zucker = 24; zucker >= 0; zucker -= 2)
        {
            if (Sektrechner.geeignet(g) && !Sektrechner.platzt(g, zucker) && !Sektrechner.still(g, zucker) && Sektrechner.schafft(h, g, zucker))
            {
                return Sektrechner.fertig(g, zucker, h, 1, Sektrechner.RUETTELN, Sektrechner.HOEHEPUNKT, d.stile());
            }
        }
        return null;
    }

    private void spitze(final Mischung.Daten d, final Getraenkeart art)
    {
        final Balance b = this;
        final String was = switch (art)
        {
            case BIER -> "Bier ";
            case MET -> "Met ";
            case SCHNAPS -> "Schnaps ";
            default -> "Wein ";
        };
        final Map<String, Integer> zutaten = new TreeMap<>();
        int sieger = 0;
        // Je Aroma ein eigener Zufall mit festem Startwert: So bleibt das Ergebnis gleich, obwohl die Suchen nebeneinander laufen
        final List<Suche> suchen = Arrays.stream(Aroma.values()).parallel().map(a -> suche(d, art, a, new Random(4711 + a.ordinal()))).toList();
        for (final Suche s : suchen)
        {
            s.gueltig.forEach(b::gueltig);
            sieger += s.sieger;
            s.zutaten.forEach((k, v) -> zutaten.merge(k, v, Integer::sum));
            b.bericht.add(was + s.aroma + ": beste Ware " + s.best + ", einfache Ware " + s.einfach + (art == Getraenkeart.BIER ? "" : ", als Sekt " + s.einfacherSekt) + "   " + s.text);
            b.pruefe(s.einfacherSekt < 85, was + s.aroma + " erreicht als Sekt schon mit einfacher Ware Stufe III: " + s.einfacherSekt);
            b.pruefe(s.best >= 88, was + s.aroma + " erreicht mit bester Ware nur " + s.best);
            b.pruefe(s.einfach >= 50, was + s.aroma + " erreicht mit einfacher Ware nur " + s.einfach);
            b.pruefe(s.einfach < 85, was + s.aroma + " erreicht schon mit einfacher Ware Stufe III: " + s.einfach);
        }
        final int n = sieger;
        b.bericht.add("Zutaten in " + sieger + " Spitzen, " + was + ": " + zutaten);
        // Honig gehoert in jeden Met
        zutaten.entrySet().removeIf(x -> art == Getraenkeart.MET && x.getKey().startsWith("zutat/honig"));
        zutaten.forEach((k, v) -> b.pruefe(v < n * 0.45, k + " steckt in " + v + " von " + n + " Spitzen, " + was));
    }

    private static final class Suche
    {
        private final Aroma aroma;
        private final List<Gebraeu> gueltig = new ArrayList<>();
        private final Map<String, Integer> zutaten = new TreeMap<>();
        private int sieger;
        private int best;
        private int einfach;
        private int einfacherSekt;
        private String text = "";

        private Suche(final Aroma aroma)
        {
            this.aroma = aroma;
        }
    }

    private static Suche suche(final Mischung.Daten d, final Getraenkeart art, final Aroma a, final Random z)
    {
        final Suche s = new Suche(a);
        for (int i = 0; i < SUCHEN; i++)
        {
            final Gebraeu schlicht = Mischung.beste(d, art, a, 1, SCHRITTE / 2, z).getValue();
            s.einfach = Math.max(s.einfach, schlicht.aromen().leit() == a ? schlicht.guete() : 0);
            final Gebraeu perlt = sekt(d, schlicht);
            s.einfacherSekt = Math.max(s.einfacherSekt, perlt == null ? 0 : perlt.guete());
            final Map.Entry<Mischung, Gebraeu> e = Mischung.beste(d, art, a, 3, SCHRITTE, z);
            final Gebraeu g = e.getValue();
            s.gueltig.add(g);
            if (g.aromen().leit() != a || art == Getraenkeart.MET && g.typ() != art)
            {
                continue;
            }
            if (g.guete() >= 85)
            {
                s.sieger++;
                final Set<String> drin = new HashSet<>();
                e.getKey().schuettung.forEach(x -> drin.add(x.ware().quelle().getPath()));
                e.getKey().gaben.forEach(x -> drin.add(x.posten().ware().quelle().getPath()));
                e.getKey().kalt.forEach(x -> drin.add(x.ware().quelle().getPath()));
                e.getKey().likoer.forEach(x -> drin.add(x.ware().quelle().getPath()));
                if (e.getKey().brand != null)
                {
                    e.getKey().brand.korb().forEach(x -> drin.add(x.ware().quelle().getPath()));
                }
                drin.forEach(x -> s.zutaten.merge(x, 1, Integer::sum));
            }
            if (g.guete() > s.best)
            {
                s.best = g.guete();
                s.text = e.getKey().toString();
            }
        }
        return s;
    }

    private void gueltig(final Gebraeu g)
    {
        float s = 0;
        for (final Aroma a : Aroma.values())
        {
            s += g.aromen().wert(a);
        }
        pruefe(Math.abs(s - 100) < 1, "Aromen ergeben " + s);
        pruefe(g.guete() >= 0 && g.guete() <= 100 && g.stufe() <= Gebraeu.HOECHSTE_STUFE && g.dauer() <= Gebraeu.HOECHSTDAUER && g.dauer() >= 2 * 60 * 20, "Ausserhalb der Grenzen: " + g);
        pruefe(g.alkohol() >= 0 && g.alkohol() <= (g.typ() == Getraenkeart.SCHNAPS ? 90 : 17), "Alkohol " + g.alkohol());
    }

    // ---------------------------------------------------------------------------------------------------- Als Programm

    /** @param raum Namensraum der Eintraege */
    private static <T> Map<ResourceLocation, T> lies(final Path ordner, final String raum, final Codec<T> codec) throws IOException
    {
        final Map<ResourceLocation, T> m = new TreeMap<>();
        try (Stream<Path> s = Files.walk(ordner))
        {
            for (final Path p : s.filter(x -> x.toString().endsWith(".json")).toList())
            {
                final String name = ordner.relativize(p).toString().replace('\\', '/').replace(".json", "");
                m.put(ResourceLocation.fromNamespaceAndPath(raum, name), codec.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(p))).getOrThrow());
            }
        }
        return m;
    }

    public static void main(final String[] args) throws IOException
    {
        final Path p = Path.of(args[0]).resolve("brewmaster/brewmaster");
        final Mischung.Daten d = Mischung.Daten.aus(lies(Path.of(args[0]).resolve("botanik/brewmaster/brauprofil"), "botanik", Profil.CODEC), lies(p.resolve("zutat"), "brewmaster", Zutat.CODEC),
                lies(p.resolve("hefe"), "brewmaster", Hefestamm.CODEC), lies(p.resolve("stil"), "brewmaster", Stil.CODEC));
        final Map<String, Mischung> meister = new java.util.LinkedHashMap<>(Meisterbiere.alle());
        meister.putAll(Meisterbiere.weine());
        meister.putAll(Meisterbiere.mete());
        meister.putAll(Meisterbiere.braende());
        for (final Map.Entry<String, Mischung> e : meister.entrySet())
        {
            final Gebraeu g = e.getValue().braue(d);
            System.out.printf(Locale.ROOT, "%-16s %s Guete %d, %.1f %%, %d IBU, %d EBC, Leit %s, %s %s%n", e.getKey(), g.stil().map(ResourceLocation::getPath).orElse("-"), g.guete(), g.alkohol(), g.bitter(), g.ebc(),
                    g.aromen().leit(), Arrays.stream(Aroma.values()).filter(a -> g.aromen().wert(a) >= 5).map(a -> a.getSerializedName() + " " + Math.round(g.aromen().wert(a))).toList(), g.typ().flasche() ? g.wein() : "");
        }
        final long t = System.nanoTime();
        final Balance b = pruefe(d);
        b.bericht.forEach(System.out::println);
        System.out.println("Dauer " + (System.nanoTime() - t) / 1000000 + " ms");
        b.fehler.stream().distinct().forEach(f -> System.out.println("FEHLER " + f));
    }
}
