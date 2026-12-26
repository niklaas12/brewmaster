package fantasyserver.brewmaster.gebraeu;

import fantasyserver.brewmaster.hefe.Hefestamm;
import fantasyserver.brewmaster.zutat.Profil;
import net.minecraft.resources.ResourceLocation;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Rechnet einen Sud Schritt fuer Schritt weiter. Kennt weder Welt noch Geraete: Alles, was hereinkommt, steht in den Parametern. So sind
 * die Ergebnisse in Tests, in der Vorschau und im Spiel gleich.
 */
public final class Braurechner
{
    /** Volumenprozent Alkohol je vergorenem Grad Plato. */
    public static final float ALKOHOL_JE_GRAD = 0.58F;
    /** So viel Schuettung ergibt einen Sud ueblicher Staerke. */
    public static final int UEBLICHE_SCHUETTUNG = 16;

    /** Obergrenze durch die Rohware: 64 bei einfacher, 78 bei guter und 92 bei bester Ware, dazu Hefefuehrung und Reife. */
    private static final double WARE_FEST = 52;
    private static final double WARE_KLASSE = 0.4;

    /** So viele Stuecke Obst, Malz oder Wabe machen die Hefe in einem Met satt. */
    public static final double HEFENAHRUNG = 3;
    /** Kochen klaert den Met: Das gleicht kleine Fehler aus, macht einen guten aber nicht noch besser. Dafuer geht Blumenduft verloren. */
    private static final double KLAR = 5;
    private static final double KOCHDUFT = 0.3;

    /** So viel EBC gibt das Fass einem klaren Schnaps hoechstens. */
    private static final double HOLZFARBE = 32;

    private Braurechner()
    {
    }

    /** Eine Zutat samt allem, was mit ihr geschehen ist. */
    public record Schuettung(Darrrechner.Ergebnis ware, int klasse, double menge)
    {
    }

    /** Hefe im Gaerbottich. */
    public record Hefegabe(ResourceLocation id, Hefestamm stamm, int generation)
    {
    }

    public record Gaerung(Sud sud, float passt)
    {
    }

    public static int rohguete(final int klasse)
    {
        return klasse >= 3 ? 100 : klasse == 2 ? 65 : 30;
    }

    // ---------------------------------------------------------------------------------------------------- Maischen

    public static Sud maische(final List<Schuettung> alle, final int temperatur, final int sekunden)
    {
        double menge = 0;
        double staerke = 0;
        double zucker = 0;
        double enzym = 0;
        double farbe = 0;
        double guete = 0;
        double abzug = 0;
        double rot = 0;
        Aromen aromen = Aromen.LEER;
        Herkunft herkunft = Herkunft.LEER;
        for (final Schuettung s : alle)
        {
            final Profil p = s.ware().profil();
            final double n = s.menge();
            menge += n;
            staerke += n * p.staerke();
            final boolean honig = p.gruppe().equals("honig");
            final double geloest = honig ? honigGeloest(temperatur, sekunden) : 1;
            zucker += n * p.zucker() * geloest;
            enzym += n * s.ware().enzym();
            farbe += n * p.ebc();
            guete += n * rohguete(s.klasse());
            abzug += n * (30 * s.ware().feuchte() + 45 * s.ware().verbrannt());
            aromen = aromen.plus(honig ? ohneDuft(p.aromen(), honigDuft(temperatur) * p.fluechtig()) : p.aromen(), n * geloest);
            herkunft = herkunft.mitZucker(p, n * geloest);
            rot += n * p.rot();
        }
        if (menge <= 0)
        {
            return new Sud(Sud.WUERZE, 0, 0, Aromen.LEER, 0, 2, 0, 30, 0, 0, Rezept.LEER, Herkunft.LEER);
        }
        abzug = abzug / menge;

        final double min = sekunden / 60.0;
        final double enzymkraft = staerke <= 0 ? 1 : enzym / staerke;
        final double waerme = Math.exp(-Math.pow((temperatur - 67) / 10.0, 2));
        final double umsatz = staerke <= 0 ? 1 : Math.max(0.08, (1 - Math.exp(-5 * enzymkraft)) * (1 - Math.exp(-min / 1.2)) * waerme);
        final double ausStaerke = staerke * umsatz;
        final double summe = ausStaerke + zucker;
        // Fuer die Art zaehlt alles Korn, auch wenn die Enzyme nicht reichten: Ein misslungenes Bier wird davon kein Obstwein
        herkunft = herkunft.mitStaerke(staerke).mitRot(rot * 2.5);
        final double extrakt = 32 * (1 - Math.exp(-summe / 28.3));
        // Kuehl gemaischt vergaert die Hefe fast alles, heiss bleibt Suesse und Koerper
        final double ausMalz = 0.5 + 0.44 / (1 + Math.exp((temperatur - 69) / 2.8));
        final double vergaerbar = summe <= 0 ? 0 : (ausStaerke * ausMalz + zucker * 0.97) / summe;
        if (staerke > 0)
        {
            abzug += 32 * (1 - umsatz) * staerke / (staerke + zucker);
        }

        // Ohne Korn oder andere staerkehaltige Zutaten fehlt dem Bier der Koerper
        if (herkunft.art() == Getraenkeart.BIER)
        {
            abzug += 15 * (1 - Math.min(1, staerke / (0.3 * menge)));
        }

        final double verteilt = 10 / UEBLICHE_SCHUETTUNG_D * Math.sqrt(UEBLICHE_SCHUETTUNG_D / Math.max(UEBLICHE_SCHUETTUNG_D, menge));
        final double bier = Math.min(200, 2.2 * Math.pow(farbe / UEBLICHE_SCHUETTUNG_D, 0.69));
        return new Sud(Sud.WUERZE, rund(extrakt), (float) vergaerbar, aromen.mal(verteilt), 0, (float) Math.max(3, bier), (float) (guete / menge), (float) abzug, 0, 0,
                Rezept.LEER, herkunft);
    }

    private static final double UEBLICHE_SCHUETTUNG_D = UEBLICHE_SCHUETTUNG;

    /** Welcher Teil des Honigs sich in dieser Zeit im Wasser loest: heiss schnell, kuehl braucht er Geduld. */
    public static double honigGeloest(final double temperatur, final int sekunden)
    {
        return 1 - Math.exp(-sekunden / 60.0 / (4 * Math.exp(-(temperatur - 55) / 12)));
    }

    /** Welcher Teil des fluechtigen Blumendufts dabei verfliegt: bei 55 Grad nichts, bei 78 Grad das meiste. */
    public static double honigDuft(final double temperatur)
    {
        return Math.max(0, Math.min(1, (temperatur - 55) / 28));
    }

    private static Aromen ohneDuft(final Aromen a, final double verlust)
    {
        return a.plus(Aroma.BLUMIG, -a.wert(Aroma.BLUMIG) * verlust);
    }

    // ---------------------------------------------------------------------------------------------------- Kochen

    /** @param profil Profil der Gabe, schon geroestet und nach Klasse */
    public static Sud gabe(final Sud s, final Profil profil, final int klasse, final double menge, final double temperatur, final double sekunden)
    {
        final Gabenrechner.Ergebnis e = Gabenrechner.heiss(profil, menge, temperatur, sekunden, s.extrakt());
        return zugabe(s, profil, klasse, menge, e, 0, Sud.GEKOCHT);
    }

    public static Sud kalteGabe(final Sud s, final Profil profil, final int klasse, final double menge, final double tage)
    {
        return zugabe(s, profil, klasse, menge, Gabenrechner.kalt(profil, menge, tage), Gabenrechner.grasig(profil, tage), s.phase());
    }

    private static Sud zugabe(final Sud s, final Profil profil, final int klasse, final double menge, final Gabenrechner.Ergebnis e, final double grasig, final int phase)
    {
        // Zucker aus Gaben vergaert nur, solange die Hefe noch arbeitet. Danach macht er suess
        final double mehr = profil.zucker() * menge * 32 / 28.3 * (1 - s.extrakt() / 32);
        final double extrakt = Math.min(32, s.extrakt() + mehr);
        final double vergaerbar = extrakt <= 0 ? 0 : (s.extrakt() * s.vergaerbar() + (extrakt - s.extrakt()) * 0.97) / extrakt;
        // Rohe Staerke macht nur trueb
        final double trueb = Math.min(8, profil.staerke() * menge * 0.8);
        final double anteil = Math.min(0.3, menge / 40.0);
        final double roh = s.rohguete() * (1 - anteil) + rohguete(klasse) * anteil;
        final double dazu = Math.min(200, profil.ebc()) * menge / 40.0;
        // Im Schnaps gaert nichts mehr: Zucker macht ihn zum Likoer und verduennt ihn, die Herkunft bleibt
        final boolean gebrannt = s.phase() == Sud.GEBRANNT;
        final float alkohol = gebrannt ? rund(s.alkohol() * (1 - (extrakt - s.extrakt()) / 60)) : s.alkohol();
        return new Sud(Math.max(s.phase(), phase), rund(extrakt), (float) vergaerbar, s.aromen().plus(e.aromen(), 1), s.bitter() + e.bitter(),
                (float) Math.min(200, s.ebc() + dazu * 0.6), (float) roh, (float) (s.abzug() + trueb + grasig), alkohol, s.bonus(), s.rezept(),
                (gebrannt ? s.herkunft() : s.herkunft().mitZucker(profil, menge)).mitRot(profil.rot() * menge * 2.5));
    }

    /** Nur aufgekocht, ohne Gabe. */
    public static Sud gekocht(final Sud s)
    {
        final Aromen a = s.phase() == Sud.WUERZE && s.art() == Getraenkeart.MET ? ohneDuft(s.aromen(), KOCHDUFT) : s.aromen();
        return new Sud(Math.max(s.phase(), Sud.GEKOCHT), s.extrakt(), s.vergaerbar(), a, s.bitter(), s.ebc(), s.rohguete(), s.abzug(), s.alkohol(), s.bonus(),
                s.rezept(), s.herkunft());
    }

    // ---------------------------------------------------------------------------------------------------- Gaeren

    /** Was es kostet, wenn vor der Gaerung falsch gekocht oder nicht gekocht wurde: Wuerze muss kochen, Most darf nicht. */
    public static double kochfehler(final Sud s)
    {
        return s.art() == Getraenkeart.BIER && s.phase() == Sud.WUERZE ? 8 : s.art().most() && s.phase() == Sud.GEKOCHT ? 10 : 0;
    }

    /** Wie wohl sich ein Stamm fuehlt: 1 im Fenster, 8 Grad daneben 0. */
    public static float passt(final Hefestamm h, final double temperatur)
    {
        final double daneben = Math.max(0, Math.max(h.minTemperatur() - temperatur, temperatur - h.maxTemperatur()));
        return (float) Math.max(0, 1 - daneben / 8);
    }

    /** Gaerdauer in Spieltagen: der langsamste Stamm zaehlt, ausserhalb des Fensters bis viermal so lang. */
    public static double gaertage(final List<Hefegabe> hefen, final double temperatur)
    {
        return hefen.stream().mapToDouble(h -> h.stamm().tage() / Math.max(0.25, passt(h.stamm(), temperatur))).max().orElse(1.5);
    }

    /** Wie sehr der Hefe im Met die Nahrung fehlt: 0 = satt, 1 = es gibt nur Honig. Andere Getraenke haben genug. */
    public static double hunger(final Sud s)
    {
        return s.art() == Getraenkeart.MET ? 1 - Math.min(1, s.herkunft().nahrung() / HEFENAHRUNG) : 0;
    }

    /** Wie {@link #gaertage(List, double)}, hungrige Hefe braucht bis zu doppelt so lang. */
    public static double gaertage(final Sud s, final List<Hefegabe> hefen, final double temperatur)
    {
        return gaertage(hefen, temperatur) * (1 + hunger(s));
    }

    /** Guete durch die Fuehrung der Hefe: steigt bis zur 5. Generation, danach laesst sie nach. */
    public static double generationsbonus(final int generation)
    {
        return generation <= 5 ? Math.max(0, generation - 1) * 1.25 : Math.max(-20, 5 - (generation - 5) * 4);
    }

    public static Gaerung gaere(final Sud s, final List<Hefegabe> hefen, final double temperatur)
    {
        double vergaerung = 0;
        double grenze = 0;
        double passtSumme = 0;
        double bonus = 0;
        Aromen aromen = s.aromen();
        for (final Hefegabe h : hefen)
        {
            final float p = passt(h.stamm(), temperatur);
            vergaerung = Math.max(vergaerung, h.stamm().vergaerung() * (0.35 + 0.65 * p));
            grenze = Math.max(grenze, h.stamm().alkoholgrenze());
            passtSumme += p;
            bonus += generationsbonus(h.generation());
            aromen = aromen.plus(h.stamm().aromen(), (0.4 + 0.6 * p) / Math.sqrt(hefen.size()));
            final double zuWarm = Math.max(0, Math.min(8, temperatur - h.stamm().maxTemperatur()));
            aromen = aromen.plus(Aroma.FRUCHTIG, zuWarm * 0.25).plus(Aroma.WUERZIG, zuWarm * 0.25);
        }
        final int n = Math.max(1, hefen.size());
        final double passt = passtSumme / n;
        final double alkohol = Math.min(grenze, s.extrakt() * s.vergaerbar() * vergaerung * ALKOHOL_JE_GRAD);
        final double duenn = s.art() == Getraenkeart.BIER ? Math.max(0, 6 - s.extrakt()) * 4 : Math.max(0, (s.art() == Getraenkeart.WEIN ? 14 : s.art() == Getraenkeart.MET ? 13 : 9) - s.extrakt()) * 3.5;
        final double abzug = s.abzug() + 40 * (1 - passt) + duenn + 14 * hunger(s) - (s.art() == Getraenkeart.MET && s.phase() == Sud.GEKOCHT ? KLAR : 0);
        return new Gaerung(new Sud(Sud.VERGOREN, s.extrakt(), s.vergaerbar(), aromen, s.bitter(), s.ebc(), s.rohguete(), (float) abzug, rund(alkohol),
                (float) (bonus / n), s.rezept(), s.herkunft()), (float) passt);
    }

    // ---------------------------------------------------------------------------------------------------- Reifen

    /** Spieltage bis zum Hoehepunkt: starke und dunkle Biere brauchen laenger, hopfige sind frueher so weit. */
    public static double hoehepunkt(final Sud s, final Collection<Hefestamm> hefen)
    {
        final double faktor = hefen.stream().mapToDouble(Hefestamm::reifung).max().orElse(1);
        if (s.phase() == Sud.GEBRANNT)
        {
            // Mit der Hefe hat das nichts mehr zu tun: Starkes und Kraeftiges braucht laenger
            return s.art().reifezeit(2 + s.alkohol() * 0.18 + s.rezept().brand().nachlauf() * 0.35);
        }
        if (s.art() != Getraenkeart.BIER)
        {
            // Gerbstoff und Suesse brauchen Zeit, bis sie rund sind
            final double tage = 1.5 + s.alkohol() * 0.35 + Math.min(4, s.bitter() / 10) + Math.min(3, s.restextrakt() * 0.35);
            return s.art().reifezeit(tage * faktor * (s.art() == Getraenkeart.OBSTWEIN ? 0.75 : s.art() == Getraenkeart.MET ? 1.3 : 1));
        }
        return s.art().reifezeit((1 + s.alkohol() * 0.45 + Math.min(1.5, s.ebc() / 60) - Math.min(1, s.bitter() / 60)) * faktor);
    }

    /** -10 frisch (Schnaps -4), +6 am Hoehepunkt, danach langsam zurueck. */
    public static double reifebonus(final double tage, final double hoehepunkt, final Getraenkeart art)
    {
        if (tage <= hoehepunkt)
        {
            final double f = tage / hoehepunkt;
            return art.frisch() + (6 - art.frisch()) * f * (2 - f);
        }
        return Math.max(art.frisch(), 6 - (tage - hoehepunkt) * art.verfall());
    }

    /** Was ein Holzstamm nach dieser Zeit im Fass abgegeben hat. */
    public static Sud holz(final Sud s, final Profil holz, final double tage)
    {
        final Sud neu = s.mitAromen(s.aromen().plus(holz.aromen(), s.art().holz(tage)));
        return s.phase() == Sud.GEBRANNT ? neu.dunkler(HOLZFARBE * (1 - Math.exp(-tage / 9))) : neu;
    }

    // ---------------------------------------------------------------------------------------------------- Ergebnis

    /** Wie gut das Leitaroma zu erkennen ist: verwaschen und eintoenig kosten beide. */
    public static double ausgewogenheit(final Aromen aromen)
    {
        return ausgewogenheit(aromen, 9);
    }

    /** @param bedarf so kraeftig muss das Aroma mindestens sein */
    private static double ausgewogenheit(final Aromen aromen, final double bedarf)
    {
        final double p = aromen.prozent().wert(aromen.leit()) / 100;
        final double klar = p < 0.38 ? Math.max(0, (p - 0.2) / 0.18) : p <= 0.62 ? 1 : 1 - (p - 0.62) * 1.2;
        final double kraft = aromen.summe();
        final double fuelle = kraft < bedarf ? kraft / bedarf : kraft > 60 ? Math.max(0.4, 1 - (kraft - 60) / 80) : 1;
        return 100 * klar * fuelle;
    }

    /**
     * @param profile Profile aller Zutaten im Rezept, fuer Belastung, Eigenheit und Namen
     * @param reife    Wert aus {@link #reifebonus}
     * @param jahrgang Spieljahr oder 0
     */
    public static Gebraeu fertig(final Sud s, final double reife, final int tage, final int brautag, final int jahrgang, final Map<ResourceLocation, Profil> profile,
                                 final Map<ResourceLocation, Stil> stile)
    {
        Aromen a = s.aromen().plus(Aroma.SUESS, s.restextrakt() * 0.4).plus(Aroma.BITTER, s.bitter() / 4);
        if (a.summe() <= 0)
        {
            a = Aromen.von(Aroma.MALZIG, 1);
        }

        final Set<ResourceLocation> arten = new HashSet<>();
        s.rezept().zutaten().forEach(p -> arten.add(p.ware().quelle()));
        double belastung = Math.max(0, arten.size() - 6) * 4;
        for (final ResourceLocation id : arten)
        {
            belastung += profile.containsKey(id) ? profile.get(id).belastung() : 0;
        }
        final Getraenkeart art = s.art();
        final Getraenkeart basis = s.herkunft().art();
        final Brand brand = s.rezept().brand();
        // Fast nur Zucker: Dem Wein fehlt der Koerper, so wie dem Bier ohne Korn. Im Met muss der Honig den Zucker ueberwiegen
        final double leer = basis == Getraenkeart.BIER ? 0 : 40 * (1 - Math.min(1, s.herkunft().gehalt() / (basis == Getraenkeart.MET ? 0.6 : 0.3)));
        final double prozess = Math.max(0, Math.min(100, 100 - s.abzug() - belastung - leer));
        // Die Rohware setzt die Obergrenze, Handwerk und Ausgewogenheit entscheiden, wie viel davon ankommt
        final double guete = (WARE_FEST + WARE_KLASSE * s.rohguete()) * Math.pow(prozess / 100, 1.3) * (0.45 + 0.55 * ausgewogenheit(a, art == Getraenkeart.SCHNAPS ? Brennrechner.kraft(brand.durchgaenge()) : 9) / 100) + s.bonus() + reife;
        final int g = (int) Math.round(Math.max(0, Math.min(100, guete)));

        final Aromen anteile = a.prozent();
        final Optional<Posten> eigen = s.rezept().zutaten().filter(p -> eigenheit(p, profile).isPresent()).max((x, y) -> x.menge() - y.menge());
        final Gebraeu roh = new Gebraeu(art.getSerializedName(), anteile, s.alkohol(), Math.round(s.ebc()), Math.round(s.bitter()), g, eigen.flatMap(p -> eigenheit(p, profile)), Optional.empty(),
                auffaellig(s.rezept(), basis, profile), s.rezept().name(), s.rezept().braumeister(), brautag, tage,
                art == Getraenkeart.BIER ? Weinwerte.LEER : new Weinwerte(rund(s.herkunft().rot()), rund(s.restextrakt()), jahrgang),
                art == Getraenkeart.SCHNAPS ? new Brennwerte(basis, brand.durchgaenge(), brand.kater()) : Brennwerte.KEINE);
        return roh.mitStil(Stil.bester(stile, x -> x.trifft(roh, s, profile)));
    }

    private static Optional<String> eigenheit(final Posten p, final Map<ResourceLocation, Profil> profile)
    {
        final Profil direkt = profile.get(p.ware().quelle());
        final Optional<String> e = direkt == null ? Optional.empty() : direkt.eigenheit();
        return e.or(() -> p.ware().einschlag().map(profile::get).flatMap(Profil::eigenheit));
    }

    /** Was nicht ohnehin hineingehoert, faellt auf: im Bier alles ausser Getreide und Hopfen, im Wein alles ausser Trauben. Davon die groesste Menge. */
    private static Optional<ResourceLocation> auffaellig(final Rezept r, final Getraenkeart art, final Map<ResourceLocation, Profil> profile)
    {
        return r.zutaten().filter(p -> {
            final Profil x = profile.get(p.ware().quelle());
            return x != null && switch (art)
            {
                case BIER -> !x.gruppe().equals("getreide") && !x.gruppe().equals("hopfen");
                case WEIN -> !x.gruppe().equals("traube");
                case MET -> !x.gruppe().equals("honig");
                case OBSTWEIN, SCHNAPS -> true;
            };
        }).max((x, y) -> x.menge() - y.menge()).map(p -> p.ware().quelle());
    }

    static float rund(final double x)
    {
        return Math.round(x * 10) / 10F;
    }
}
