package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Brand;
import fantasyserver.brewmaster.gebraeu.Braurechner;
import fantasyserver.brewmaster.gebraeu.Brennrechner;
import fantasyserver.brewmaster.gebraeu.Darrrechner;
import fantasyserver.brewmaster.gebraeu.Gabe;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Kelterrechner;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Stil;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.hefe.Hefestamm;
import fantasyserver.botanik.sorte.Lese;
import fantasyserver.brewmaster.zutat.Profil;
import fantasyserver.brewmaster.zutat.Roestung;
import fantasyserver.brewmaster.zutat.Ware;
import fantasyserver.brewmaster.zutat.Zutat;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/** Ein ganzer Brauvorgang ohne Welt: alle Entscheidungen eines Spielers in einem Objekt. Grundlage der Balance-Pruefung. */
final class Mischung
{
    /** Die Daten des Mods, aus der Registry oder direkt aus den Dateien. */
    record Daten(Map<ResourceLocation, Profil> profile, List<ResourceLocation> getreide, List<ResourceLocation> rest, Map<ResourceLocation, Hefestamm> hefen, Map<ResourceLocation, Stil> stile,
                 List<ResourceLocation> obst, Map<ResourceLocation, Profil> hoelzer, Map<ResourceLocation, Integer> klassen)
    {
        static Daten aus(final Map<ResourceLocation, Profil> sorten, final Map<ResourceLocation, Zutat> zutaten, final Map<ResourceLocation, Hefestamm> hefen, final Map<ResourceLocation, Stil> stile)
        {
            final Map<ResourceLocation, Profil> p = new java.util.TreeMap<>();
            final Map<ResourceLocation, Profil> holz = new java.util.TreeMap<>();
            sorten.forEach((k, s) -> p.put(k.withPrefix("sorte/"), s));
            final Map<ResourceLocation, Integer> klassen = new java.util.TreeMap<>();
            zutaten.forEach((k, z) -> {
                klassen.put(k.withPrefix("zutat/"), z.klasse());
                (z.profil().gruppe().equals("holz") ? holz : p).put(k.withPrefix("zutat/"), z.profil());
            });
            return new Daten(p, p.keySet().stream().filter(k -> p.get(k).gruppe().equals("getreide")).toList(), p.keySet().stream().filter(k -> !p.get(k).gruppe().equals("getreide")).toList(),
                    hefen, stile, p.keySet().stream().filter(k -> Kelterrechner.pressbar(p.get(k))).toList(), holz, klassen);
        }
    }

    /** Honig kann man nicht zuechten: Er hat immer seine eigene Klasse. */
    private static int klasse(final Daten d, final ResourceLocation q, final int gewuenscht)
    {
        return d.profile().get(q).gruppe().equals("honig") ? d.klassen().get(q) : gewuenscht;
    }

    record Zugabe(Ware ware, int menge)
    {
    }

    List<Zugabe> schuettung = new ArrayList<>();
    int maischTemperatur = 66;
    int maischSekunden = 240;
    List<Gabe> gaben = new ArrayList<>();
    List<ResourceLocation> hefen = new ArrayList<>();
    int generation = 1;
    int gaerTemperatur = 18;
    List<Zugabe> kalt = new ArrayList<>();
    double reifetage = 4;
    /** Pressdruck, 0 = gemaischt statt gekeltert. */
    int druck;
    int standzeit;
    /** Met: ohne Korn, Kochen ist freiwillig. */
    boolean met;
    boolean ungekocht;
    Optional<ResourceLocation> holz = Optional.empty();
    /** Danach gebrannt, sonst null. */
    Brand brand;
    /** Was nach dem Brennen ins Fass kam. */
    List<Zugabe> likoer = new ArrayList<>();

    Mischung kopie()
    {
        final Mischung m = new Mischung();
        m.schuettung = new ArrayList<>(schuettung);
        m.maischTemperatur = maischTemperatur;
        m.maischSekunden = maischSekunden;
        m.gaben = new ArrayList<>(gaben);
        m.hefen = new ArrayList<>(hefen);
        m.generation = generation;
        m.gaerTemperatur = gaerTemperatur;
        m.kalt = new ArrayList<>(kalt);
        m.reifetage = reifetage;
        m.druck = druck;
        m.standzeit = standzeit;
        m.holz = holz;
        m.met = met;
        m.brand = brand;
        m.likoer = new ArrayList<>(likoer);
        m.ungekocht = ungekocht;
        return m;
    }

    static ResourceLocation id(final String pfad)
    {
        return ResourceLocation.fromNamespaceAndPath(pfad.startsWith("sorte/") ? "botanik" : "brewmaster", pfad);
    }

    static Ware roh(final String key, final int klasse)
    {
        return new Ware(id(key), klasse, Optional.empty(), 0, Optional.empty());
    }

    static Ware malz(final String sorte, final int klasse, final int temperatur, final int sekunden)
    {
        return new Ware(id("sorte/" + sorte), klasse, Optional.empty(), 240, Optional.of(new Roestung(temperatur, sekunden, false)));
    }

    static Ware rauchmalz(final String sorte, final int klasse, final int temperatur, final int sekunden)
    {
        return new Ware(id("sorte/" + sorte), klasse, Optional.empty(), 240, Optional.of(new Roestung(temperatur, sekunden, true)));
    }

    Mischung mit(final Ware w, final int menge)
    {
        schuettung.add(new Zugabe(w, menge));
        return this;
    }

    Mischung maische(final int temperatur)
    {
        maischTemperatur = temperatur;
        return this;
    }

    Mischung kelter(final int minuten, final int druckstufe)
    {
        standzeit = minuten * 60;
        druck = druckstufe;
        return this;
    }

    /** Ein sauber gemachter Wein aus einer einzigen Traubensorte. */
    static Mischung sortenwein(final String sorte, final Lese lese, final int menge)
    {
        final boolean rot = List.of("spaetburgunder", "dornfelder", "mitternachtsrebe", "rote_traube").contains(sorte);
        return new Mischung().mit(new Ware(id("sorte/" + sorte), 2, Optional.empty(), 0, Optional.empty(), lese), menge).kelter(rot ? 6 : 1, 2).hefe(16, 7, "weinhefe");
    }

    /** Honig in Wasser, nicht gekocht. */
    Mischung honigwasser(final int temperatur, final int minuten)
    {
        met = true;
        ungekocht = true;
        maischTemperatur = temperatur;
        maischSekunden = minuten * 60;
        return this;
    }

    Mischung gekocht()
    {
        ungekocht = false;
        return this;
    }

    Mischung brenne(final int durchgaenge, final int feuer, final int vorlauf, final int nachlauf, final Posten... korb)
    {
        brand = new Brand(durchgaenge, feuer, vorlauf, nachlauf, List.of(korb));
        return this;
    }

    Mischung likoer(final Ware w, final int menge)
    {
        likoer.add(new Zugabe(w, menge));
        return this;
    }

    Sud gebrannt(final Daten d)
    {
        return Brennrechner.brenne(vergoren(d), brand, brand.korb().stream().map(p -> new Brennrechner.Korbgabe(verarbeitet(d, p.ware()).profil(), p.ware().klasse(), p.menge())).toList());
    }

    /** Vergoren und, wenn gewollt, gebrannt und gesuesst: so kommt der Sud ins Reifefass. */
    private Sud fuersFass(final Daten d)
    {
        if (brand == null)
        {
            return vergoren(d);
        }
        Sud s = gebrannt(d);
        for (final Zugabe z : likoer)
        {
            s = Braurechner.kalteGabe(s, verarbeitet(d, z.ware()).profil(), z.ware().klasse(), z.menge(), reifetage);
        }
        return s;
    }

    /** Irgendein Brand, meist ordentlich eingestellt. */
    static Brand zufallsbrand(final Daten d, final Random z, final int klasse)
    {
        final List<Posten> korb = new ArrayList<>();
        for (int i = z.nextInt(6) - 2; i > 0; i--)
        {
            korb.add(new Posten(zutat(d, z, klasse), 1 + z.nextInt(12)));
        }
        return new Brand(1 + z.nextInt(3), 1 + z.nextInt(5), z.nextInt(11), z.nextInt(31), List.copyOf(korb));
    }

    private Mischung brandVeraendert(final Daten d, final Random z, final int klasse)
    {
        final Mischung m = kopie();
        final Brand b = brand;
        switch (z.nextInt(7))
        {
            case 0 -> m.brand = new Brand(1 + z.nextInt(3), b.feuer(), b.vorlauf(), b.nachlauf(), b.korb());
            case 1 -> m.brand = new Brand(b.durchgaenge(), 1 + z.nextInt(5), b.vorlauf(), b.nachlauf(), b.korb());
            case 2 -> m.brand = new Brand(b.durchgaenge(), b.feuer(), z.nextInt(11), z.nextInt(31), b.korb());
            case 3 -> {
                final List<Posten> korb = new ArrayList<>(b.korb());
                if (!korb.isEmpty() && z.nextBoolean())
                {
                    korb.remove(z.nextInt(korb.size()));
                }
                else if (korb.size() < 4)
                {
                    korb.add(new Posten(zutat(d, z, klasse), 1 + z.nextInt(16)));
                }
                m.brand = new Brand(b.durchgaenge(), b.feuer(), b.vorlauf(), b.nachlauf(), List.copyOf(korb));
            }
            case 4 -> m.holz = holz(d, z);
            case 5 -> {
                if (!m.likoer.isEmpty() && z.nextBoolean())
                {
                    m.likoer.removeLast();
                }
                else if (m.likoer.size() < 2)
                {
                    m.likoer.add(new Zugabe(zutat(d, z, klasse), 1 + z.nextInt(16)));
                }
            }
            default -> m.reifetage = z.nextInt(31);
        }
        return m;
    }

    Mischung holz(final String name)
    {
        holz = Optional.of(id("zutat/holz_" + name));
        return this;
    }

    Mischung gabe(final Ware w, final int menge, final int temperatur, final int sekunden)
    {
        gaben.add(new Gabe(new Posten(w, menge), temperatur, sekunden));
        return this;
    }

    Mischung kalt(final Ware w, final int menge)
    {
        kalt.add(new Zugabe(w, menge));
        return this;
    }

    Mischung hefe(final int temperatur, final double tage, final String... staemme)
    {
        for (final String s : staemme)
        {
            hefen.add(id(s));
        }
        gaerTemperatur = temperatur;
        reifetage = tage;
        return this;
    }

    /** Wie {@code Zutaten.verarbeitet}. */
    static Darrrechner.Ergebnis verarbeitet(final Daten d, final Ware w)
    {
        final Profil p = d.profile().get(w.quelle()).mitKlasse(w.klasse()).mitLese(w.lese());
        return w.roestung().isPresent() ? Darrrechner.roeste(p, w.keim(), w.roestung().get()) : w.keim() > 0 ? Darrrechner.gruen(p, w.keim()) : new Darrrechner.Ergebnis(p, 0, 0, 0);
    }

    Sud vergoren(final Daten d)
    {
        final List<Braurechner.Schuettung> waren = schuettung.stream().map(z -> new Braurechner.Schuettung(verarbeitet(d, z.ware()), z.ware().klasse(), z.menge())).toList();
        Sud s = druck > 0 ? Kelterrechner.presse(waren, standzeit, druck) : Braurechner.maische(waren, maischTemperatur, maischSekunden);
        if (druck == 0 && !ungekocht || !gaben.isEmpty())
        {
            s = Braurechner.gekocht(s);
        }
        for (final Gabe g : gaben)
        {
            s = Braurechner.gabe(s, verarbeitet(d, g.posten().ware()).profil(), g.posten().ware().klasse(), g.posten().menge(), g.temperatur(), g.sekunden());
        }
        final List<Braurechner.Hefegabe> h = hefen.stream().map(x -> new Braurechner.Hefegabe(x, d.hefen().get(x), generation)).toList();
        final double tage = Braurechner.gaertage(h, gaerTemperatur);
        for (final Zugabe z : kalt)
        {
            s = Braurechner.kalteGabe(s, verarbeitet(d, z.ware()).profil(), z.ware().klasse(), z.menge(), tage);
        }
        s = Braurechner.gaere(s.mitAbzug(Braurechner.kochfehler(s)), h, gaerTemperatur).sud();
        final List<Posten> posten = schuettung.stream().map(z -> new Posten(z.ware(), z.menge())).toList();
        final Rezept r = (druck > 0 ? Rezept.LEER.mitKelter(posten, standzeit, druck) : Rezept.LEER.mitMaische(posten, maischTemperatur, maischSekunden)).mitGaben(gaben)
                .mitGaerung(hefen, gaerTemperatur, kalt.stream().map(z -> new Posten(z.ware(), z.menge())).toList());
        return s.mitRezept(r);
    }

    Gebraeu braue(final Daten d)
    {
        final Sud jung = fuersFass(d);
        final Sud s = holz.map(x -> Braurechner.holz(jung, d.hoelzer().get(x), reifetage)).orElse(jung).mitRezept(jung.rezept().mitReife(holz, (int) reifetage, likoer.stream().map(z -> new Posten(z.ware(), z.menge())).toList()));
        final Collection<Hefestamm> staemme = hefen.stream().map(d.hefen()::get).toList();
        final Map<ResourceLocation, Profil> profile = new HashMap<>();
        likoer.forEach(z -> profile.put(z.ware().quelle(), d.profile().get(z.ware().quelle())));
        s.rezept().zutaten().forEach(p -> profile.put(p.ware().quelle(), d.profile().get(p.ware().quelle())));
        return Braurechner.fertig(s, Braurechner.reifebonus(reifetage, Braurechner.hoehepunkt(s, staemme), s.art()), (int) reifetage, 1, 1, profile, d.stile());
    }

    // ---------------------------------------------------------------------------------------------------- Wuerfeln

    private static <T> T aus(final List<T> l, final Random z)
    {
        return l.get(z.nextInt(l.size()));
    }

    private static Ware korn(final Daten d, final Random z, final int klasse)
    {
        final ResourceLocation q = aus(d.getreide(), z);
        final int keim = z.nextInt(10) < 7 ? 60 + 30 * z.nextInt(11) : 0;
        final Optional<Roestung> r = keim > 0 || z.nextInt(3) == 0 ? Optional.of(new Roestung(50 + z.nextInt(181), 60 + 30 * z.nextInt(39), z.nextInt(5) == 0)) : Optional.empty();
        return new Ware(q, klasse, Optional.empty(), keim, r);
    }

    private static Ware zutat(final Daten d, final Random z, final int klasse)
    {
        final Optional<Roestung> r = z.nextInt(6) == 0 ? Optional.of(new Roestung(50 + z.nextInt(181), 60 + 30 * z.nextInt(39), z.nextInt(4) == 0)) : Optional.empty();
        final ResourceLocation q = aus(d.rest(), z);
        return new Ware(q, klasse(d, q, klasse), Optional.empty(), 0, r);
    }

    static Mischung zufall(final Daten d, final Random z, final int klasse)
    {
        final Mischung m = new Mischung();
        for (int i = 1 + z.nextInt(5); i > 0; i--)
        {
            m.schuettung.add(new Zugabe(z.nextInt(5) == 0 ? zutat(d, z, klasse) : korn(d, z, klasse), 1 + z.nextInt(20)));
        }
        m.maischTemperatur = 55 + z.nextInt(24);
        m.maischSekunden = 60 + 30 * z.nextInt(19);
        for (int i = z.nextInt(6); i > 0; i--)
        {
            m.gaben.add(gabe(d, z, klasse));
        }
        for (int i = 1 + z.nextInt(2); i > 0; i--)
        {
            m.hefen.add(aus(List.copyOf(d.hefen().keySet()), z));
        }
        m.gaerTemperatur = 5 + z.nextInt(32);
        for (int i = z.nextInt(3); i > 0; i--)
        {
            m.kalt.add(new Zugabe(zutat(d, z, klasse), 1 + z.nextInt(12)));
        }
        m.reifetage = z.nextInt(11);
        return m;
    }

    /** Dasselbe mit der Kelter. Gekocht wird nie: Dafuer gibt es keinen Grund. */
    static Mischung zufallswein(final Daten d, final Random z, final int klasse)
    {
        final Mischung m = new Mischung().kelter(z.nextInt(21), 1 + z.nextInt(5));
        for (int i = 1 + z.nextInt(3); i > 0; i--)
        {
            m.schuettung.add(obst(d, z, klasse));
        }
        m.hefen.add(aus(List.copyOf(d.hefen().keySet()), z));
        m.gaerTemperatur = 5 + z.nextInt(32);
        for (int i = z.nextInt(3); i > 0; i--)
        {
            m.kalt.add(new Zugabe(zutat(d, z, klasse), 1 + z.nextInt(12)));
        }
        m.holz = holz(d, z);
        m.reifetage = z.nextInt(21);
        return m;
    }

    /** Honig ist die Grundlage, dazu Obst, Korn und Gewuerze nach Belieben. */
    static Mischung zufallsmet(final Daten d, final Random z, final int klasse)
    {
        final Mischung m = new Mischung().honigwasser(55 + z.nextInt(24), 1 + z.nextInt(10));
        m.ungekocht = z.nextBoolean();
        m.schuettung.add(honig(d, z));
        for (int i = z.nextInt(3); i > 0; i--)
        {
            m.schuettung.add(beigabe(d, z, klasse));
        }
        for (int i = m.ungekocht ? 0 : z.nextInt(4); i > 0; i--)
        {
            m.gaben.add(gabe(d, z, klasse));
        }
        m.hefen.add(aus(List.copyOf(d.hefen().keySet()), z));
        m.gaerTemperatur = 5 + z.nextInt(32);
        for (int i = z.nextInt(3); i > 0; i--)
        {
            m.kalt.add(new Zugabe(zutat(d, z, klasse), 1 + z.nextInt(12)));
        }
        m.holz = holz(d, z);
        m.reifetage = z.nextInt(25);
        return m;
    }

    private static Zugabe honig(final Daten d, final Random z)
    {
        // Fremdhonig gibt es nur mit einem anderen Mod, er soll die Grenzen nicht verschieben
        final ResourceLocation q = id("zutat/" + (z.nextInt(4) == 0 ? "honigwabe" : "honig"));
        return new Zugabe(new Ware(q, klasse(d, q, 2), Optional.empty(), 0, Optional.empty()), 4 + z.nextInt(29));
    }

    private static Zugabe beigabe(final Daten d, final Random z, final int klasse)
    {
        return switch (z.nextInt(4))
        {
            case 0 -> honig(d, z);
            case 1 -> new Zugabe(korn(d, z, klasse), 1 + z.nextInt(10));
            case 2 -> obst(d, z, klasse);
            default -> new Zugabe(zutat(d, z, klasse), 1 + z.nextInt(12));
        };
    }

    private Mischung metVeraendert(final Daten d, final Random z, final int klasse)
    {
        final Mischung m = kopie();
        final int i = z.nextInt(m.schuettung.size());
        switch (z.nextInt(9))
        {
            case 0 -> m.maischTemperatur = 55 + z.nextInt(24);
            case 1 -> m.maischSekunden = 60 + 30 * z.nextInt(19);
            case 2 -> {
                if (m.schuettung.size() > 1 && z.nextBoolean())
                {
                    m.schuettung.remove(i);
                }
                else if (m.schuettung.size() < 6)
                {
                    m.schuettung.add(beigabe(d, z, klasse));
                }
            }
            case 3 -> m.schuettung.set(i, z.nextInt(3) == 0 ? beigabe(d, z, klasse) : new Zugabe(m.schuettung.get(i).ware(), 1 + z.nextInt(32)));
            case 4 -> {
                m.ungekocht = z.nextBoolean();
                if (m.ungekocht)
                {
                    m.gaben.clear();
                }
                else if (m.gaben.size() < 8)
                {
                    m.gaben.add(gabe(d, z, klasse));
                }
            }
            case 5 -> {
                if (!m.kalt.isEmpty() && z.nextInt(3) > 0)
                {
                    m.kalt.remove(z.nextInt(m.kalt.size()));
                }
                else if (m.kalt.size() < 4)
                {
                    m.kalt.add(new Zugabe(z.nextInt(4) == 0 ? korn(d, z, klasse) : zutat(d, z, klasse), 1 + z.nextInt(16)));
                }
            }
            case 6 -> m.holz = holz(d, z);
            case 7 -> {
                m.hefen = new ArrayList<>(List.of(aus(List.copyOf(d.hefen().keySet()), z)));
                m.gaerTemperatur = d.hefen().get(m.hefen.getFirst()).minTemperatur() + 2;
            }
            default -> m.reifetage = z.nextInt(25);
        }
        return m;
    }

    private static Zugabe obst(final Daten d, final Random z, final int klasse)
    {
        final ResourceLocation q = aus(d.obst(), z);
        final Lese lese = d.profile().get(q).gruppe().equals("traube") ? Lese.values()[z.nextInt(Lese.values().length)] : Lese.NORMAL;
        return new Zugabe(new Ware(q, klasse, Optional.empty(), 0, Optional.empty(), lese), 1 + z.nextInt(40));
    }

    private static Optional<ResourceLocation> holz(final Daten d, final Random z)
    {
        return z.nextInt(3) == 0 ? Optional.of(aus(List.copyOf(d.hoelzer().keySet()), z)) : Optional.empty();
    }

    private Mischung weinVeraendert(final Daten d, final Random z, final int klasse)
    {
        final Mischung m = kopie();
        final int i = z.nextInt(m.schuettung.size());
        switch (z.nextInt(9))
        {
            case 0 -> m.standzeit = 30 * z.nextInt(41);
            case 1 -> m.druck = 1 + z.nextInt(5);
            case 2 -> {
                if (m.schuettung.size() > 1 && z.nextBoolean())
                {
                    m.schuettung.remove(i);
                }
                else if (m.schuettung.size() < 6)
                {
                    m.schuettung.add(obst(d, z, klasse));
                }
            }
            case 3 -> m.schuettung.set(i, z.nextBoolean() ? obst(d, z, klasse) : new Zugabe(m.schuettung.get(i).ware(), 1 + z.nextInt(48)));
            case 4, 5 -> {
                if (!m.kalt.isEmpty() && z.nextInt(3) > 0)
                {
                    m.kalt.remove(z.nextInt(m.kalt.size()));
                }
                else if (m.kalt.size() < 4)
                {
                    m.kalt.add(new Zugabe(z.nextInt(4) == 0 ? korn(d, z, klasse) : zutat(d, z, klasse), 1 + z.nextInt(16)));
                }
            }
            case 6 -> m.holz = holz(d, z);
            case 7 -> {
                m.hefen = new ArrayList<>(List.of(aus(List.copyOf(d.hefen().keySet()), z)));
                m.gaerTemperatur = d.hefen().get(m.hefen.getFirst()).minTemperatur() + 2;
            }
            default -> m.reifetage = z.nextInt(21);
        }
        return m;
    }

    private static Gabe gabe(final Daten d, final Random z, final int klasse)
    {
        return new Gabe(new Posten(zutat(d, z, klasse), 1 + z.nextInt(16)), 20 + z.nextInt(81), 30 * (1 + z.nextInt(20)));
    }

    /** Aendert eine Entscheidung, fuer die Suche nach dem besten Bier. */
    Mischung veraendert(final Daten d, final Random z, final int klasse)
    {
        if (brand != null && z.nextInt(5) < 2)
        {
            return brandVeraendert(d, z, klasse);
        }
        if (druck > 0)
        {
            return weinVeraendert(d, z, klasse);
        }
        if (met)
        {
            return metVeraendert(d, z, klasse);
        }
        final Mischung m = kopie();
        switch (z.nextInt(9))
        {
            case 0 -> m.maischTemperatur = 55 + z.nextInt(24);
            case 1 -> m.maischSekunden = 60 + 30 * z.nextInt(19);
            case 2 -> {
                if (m.schuettung.size() > 1 && z.nextBoolean())
                {
                    m.schuettung.remove(z.nextInt(m.schuettung.size()));
                }
                else if (m.schuettung.size() < 6)
                {
                    m.schuettung.add(new Zugabe(z.nextInt(6) == 0 ? zutat(d, z, klasse) : korn(d, z, klasse), 1 + z.nextInt(20)));
                }
            }
            case 3 -> {
                final int i = z.nextInt(m.schuettung.size());
                m.schuettung.set(i, z.nextBoolean() ? new Zugabe(korn(d, z, klasse), m.schuettung.get(i).menge()) : new Zugabe(m.schuettung.get(i).ware(), 1 + z.nextInt(24)));
            }
            case 4, 5 -> {
                if (!m.gaben.isEmpty() && z.nextInt(3) > 0)
                {
                    final int i = z.nextInt(m.gaben.size());
                    if (z.nextInt(3) == 0)
                    {
                        m.gaben.remove(i);
                    }
                    else
                    {
                        m.gaben.set(i, new Gabe(new Posten(m.gaben.get(i).posten().ware(), 1 + z.nextInt(16)), 20 + z.nextInt(81), 30 * (1 + z.nextInt(20))));
                    }
                }
                else if (m.gaben.size() < 8)
                {
                    m.gaben.add(gabe(d, z, klasse));
                }
            }
            case 6 -> m.gaerTemperatur = 5 + z.nextInt(32);
            case 7 -> {
                m.hefen = new ArrayList<>(List.of(aus(List.copyOf(d.hefen().keySet()), z)));
                m.gaerTemperatur = d.hefen().get(m.hefen.getFirst()).minTemperatur() + 2;
            }
            default -> m.reifetage = z.nextInt(11);
        }
        return m;
    }

    /** Bestes Getraenk mit diesem Leitaroma, das eine einfache Suche findet. */
    static Map.Entry<Mischung, Gebraeu> beste(final Daten d, final Getraenkeart art, final Aroma ziel, final int klasse, final int schritte, final Random z)
    {
        Mischung m = switch (art)
        {
            case BIER -> zufall(d, z, klasse);
            case MET -> zufallsmet(d, z, klasse);
            case SCHNAPS -> switch (z.nextInt(3))
            {
                case 0 -> zufall(d, z, klasse);
                case 1 -> zufallsmet(d, z, klasse);
                default -> zufallswein(d, z, klasse);
            };
            default -> zufallswein(d, z, klasse);
        };
        if (art == Getraenkeart.SCHNAPS)
        {
            m.brand = zufallsbrand(d, z, klasse);
            if (z.nextBoolean())
            {
                m.likoer.add(new Zugabe(zutat(d, z, klasse), 1 + z.nextInt(8)));
            }
        }
        Gebraeu g = m.braue(d);
        double wert = bewerte(g, art, ziel);
        for (int i = 0; i < schritte; i++)
        {
            final Mischung n = m.veraendert(d, z, klasse);
            final Gebraeu x = n.braue(d);
            final double w = bewerte(x, art, ziel);
            if (w >= wert)
            {
                m = n;
                g = x;
                wert = w;
            }
        }
        return Map.entry(m, g);
    }

    private static double bewerte(final Gebraeu g, final Getraenkeart art, final Aroma ziel)
    {
        // Beim Met muss der Honig ueberwiegen, sonst sucht das Programm ein anderes Getraenk
        final int falsch = art == Getraenkeart.MET && g.typ() != art ? 100 : 0;
        final float abstand = g.aromen().wert(g.aromen().leit()) - g.aromen().wert(ziel);
        return g.guete() - abstand * 3 - falsch;
    }

    @Override
    public String toString()
    {
        final StringBuilder b = new StringBuilder();
        schuettung.forEach(z -> b.append(z.menge()).append("x ").append(kurz(z.ware())).append(", "));
        b.append(druck > 0 ? "| Druck " + druck + " " + standzeit + "s | " : "| " + maischTemperatur + "C " + maischSekunden + "s" + (ungekocht ? " roh" : "") + " | ");
        gaben.forEach(g -> b.append(g.posten().menge()).append("x ").append(kurz(g.posten().ware())).append('@').append(g.temperatur()).append('/').append(g.sekunden()).append(", "));
        b.append("| ");
        hefen.forEach(h -> b.append(h.getPath()).append(' '));
        b.append(gaerTemperatur).append("C | ");
        kalt.forEach(z -> b.append(z.menge()).append("x ").append(kurz(z.ware())).append(", "));
        holz.ifPresent(x -> b.append("| ").append(x.getPath()).append(' '));
        if (brand != null)
        {
            b.append("| ").append(brand.durchgaenge()).append("x F").append(brand.feuer()).append(" V").append(brand.vorlauf()).append(" N").append(brand.nachlauf()).append(' ');
            brand.korb().forEach(p -> b.append(p.menge()).append("x ").append(kurz(p.ware())).append(' '));
            likoer.forEach(z -> b.append('+').append(z.menge()).append("x ").append(kurz(z.ware())).append(' '));
        }
        return b.append("| ").append(reifetage).append("d").toString();
    }

    private static String kurz(final Ware w)
    {
        return w.quelle().getPath().replaceAll(".*/", "") + (w.lese() == Lese.NORMAL ? "" : "-" + w.lese().getSerializedName()) + (w.keim() > 0 ? "-malz" : "") + w.roestung().map(r -> "(" + r.temperatur() + "C " + r.sekunden() + "s" + (r.rauch() ? " Rauch" : "") + ")").orElse("");
    }
}
