package fantasyserver.brewmaster.gebraeu;

import fantasyserver.brewmaster.hefe.Hefestamm;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.Optional;

/**
 * Zweite Gaerung in der Flasche. Kennt wie {@link Braurechner} keine Welt: Aus dem fertigen Wein, der Hefe und den Tagen im Pult wird der Sekt.
 */
public final class Sektrechner
{
    /** Mehr haelt eine Weinflasche nicht aus, in bar. */
    public static final float GRENZE = 8;
    /** So oft muss geruettelt werden, bis die ganze Hefe im Hals sitzt. */
    public static final int RUETTELN = 4;
    /** Nach so vielen Spieltagen auf der Hefe ist der Sekt am besten. */
    public static final double HOEHEPUNKT = 10;
    /** Hoechster Zuckerzusatz in Gramm je Liter. */
    public static final int HOECHSTER_ZUCKER = 40;
    /** Ein Stueck Zucker reicht fuer so viele Flaschen mal Gramm. */
    private static final int STUECK = 96;
    private static final double GRAMM_JE_BAR = 4;
    private static final double GRAMM_JE_PROZENT = 20;
    /** Vom Restzucker vergaert nur ein Teil, und bei sehr suessen Weinen hoechstens so viel. */
    private static final double REST_ANTEIL = 0.25;
    private static final double REST_HOECHSTENS = 20;
    private static final double GERINGSTER_DRUCK = 1;
    /** Jung und mit wenig Druck darf er trueb sein: Pet-Nat. */
    private static final double PETNAT_DRUCK = 4;
    private static final int PETNAT_TAGE = 3;
    private static final double TRUEB = 12;
    private static final double UNWOHL = 10;

    private Sektrechner()
    {
    }

    private static double ausRest(final Gebraeu g)
    {
        return Math.min(REST_HOECHSTENS, g.wein().rest() * 10 * REST_ANTEIL);
    }

    /** Wein, Obstwein oder Met, der noch nicht perlt. */
    public static boolean geeignet(final Gebraeu g)
    {
        return g.typ().flasche() && !g.wein().perlage().da();
    }

    /** Druck nach der Gaerung in bar. */
    public static float druck(final Gebraeu g, final int zucker)
    {
        return Braurechner.rund((zucker + ausRest(g)) / GRAMM_JE_BAR);
    }

    public static boolean platzt(final Gebraeu g, final int zucker)
    {
        return druck(g, zucker) > GRENZE;
    }

    /** Zu wenig Zucker: Da perlt nichts. */
    public static boolean still(final Gebraeu g, final int zucker)
    {
        return druck(g, zucker) < GERINGSTER_DRUCK;
    }

    public static float alkohol(final Gebraeu g, final int zucker)
    {
        return Braurechner.rund(g.alkohol() + (zucker + ausRest(g)) / GRAMM_JE_PROZENT);
    }

    /** Haelt die Hefe so viel Alkohol aus? */
    public static boolean schafft(final Hefestamm h, final Gebraeu g, final int zucker)
    {
        return alkohol(g, zucker) <= h.alkoholgrenze();
    }

    /** Stueck Zucker fuer so viele Flaschen. */
    public static int stueck(final int flaschen, final int zucker)
    {
        return (flaschen * zucker + STUECK - 1) / STUECK;
    }

    /** Zwei bis vier Spieltage, je nachdem wie wohl sich die Hefe fuehlt. */
    public static double gaertage(final Hefestamm h, final double temperatur)
    {
        return 2 / Math.max(0.5, Braurechner.passt(h, temperatur));
    }

    /** -4 gleich nach der Gaerung, +6 am Hoehepunkt, danach langsam zurueck. */
    public static double hefelager(final double tage)
    {
        final double f = Math.max(0, tage) / HOEHEPUNKT;
        return f <= 1 ? -4 + 10 * f * (2 - f) : Math.max(-4, 6 - (tage - HOEHEPUNKT) * 0.4);
    }

    /**
     * Der Sekt, wie er jetzt aus dem Pult kaeme.
     *
     * @param passt     wie wohl sich die Hefe fuehlte, 0 bis 1
     * @param geruettelt bis {@link #RUETTELN}
     * @param tage      Spieltage auf der Hefe seit dem Ende der Gaerung
     */
    public static Gebraeu fertig(final Gebraeu g, final int zucker, final Hefestamm hefe, final double passt, final int geruettelt, final double tage, final Map<ResourceLocation, Stil> stile)
    {
        final float druck = druck(g, zucker);
        final int klar = Math.min(100, geruettelt * 100 / RUETTELN);
        final boolean petnat = klar == 0 && druck <= PETNAT_DRUCK && tage < PETNAT_TAGE + 1;
        // Aus der Hefe kommt mit der Zeit ein Hauch Brioche
        final double brioche = Math.min(1, Math.max(0, tage) / HOEHEPUNKT);
        final Aromen aromen = g.aromen().plus(hefe.aromen(), 1.5).plus(Aroma.SAUER, 2).plus(Aroma.MALZIG, 10 * brioche).plus(Aroma.SUESS, 4 * brioche).prozent();
        final double guete = g.guete() - UNWOHL * (1 - passt) + (petnat ? 0 : hefelager(tage) - TRUEB * (100 - klar) / 100);
        // Hefelager verfeinert, aber einen grossen Sekt gibt es nur aus einem grossen Wein
        final int hoechstens = g.guete() >= Gebraeu.MEISTERLICH ? 100 : Gebraeu.MEISTERLICH - 1;
        final Weinwerte w = new Weinwerte(g.wein().rot(), Braurechner.rund(g.wein().rest() - ausRest(g) / 10), g.wein().jahrgang(), new Perlage(druck, klar, (int) Math.max(0, tage), g.stil()));
        final Gebraeu roh = new Gebraeu(g.art(), aromen, alkohol(g, zucker), g.ebc(), g.bitter(), (int) Math.round(Math.max(0, Math.min(hoechstens, guete))), g.eigenheit(), Optional.empty(), g.auffaellig(),
                g.name(), g.braumeister(), g.brautag(), g.reifetage(), w);
        return roh.mitStil(Stil.bester(stile, s -> s.trifftPerlend(roh)));
    }
}
