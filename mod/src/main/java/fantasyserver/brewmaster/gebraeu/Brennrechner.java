package fantasyserver.brewmaster.gebraeu;

import fantasyserver.brewmaster.zutat.Profil;

import java.util.List;
import java.util.Map;

/**
 * Macht aus einem vergorenen Sud Schnaps. Kennt wie {@link Braurechner} keine Welt. Brennen verdichtet das Aroma, macht aus schlechter Ware aber
 * keine gute: Die Guete der Rohstoffe und alle frueheren Fehler bleiben.
 */
public final class Brennrechner
{
    public static final int HOECHSTE_DURCHGAENGE = 3;
    public static final int HOECHSTES_FEUER = 5;
    public static final int HOECHSTER_VORLAUF = 10;
    public static final int HOECHSTER_NACHLAUF = 30;
    /** Ab so viel weggegossenem Vorlauf ist der Schnaps bekoemmlich. */
    public static final int SICHERER_VORLAUF = 3;
    /** So viel Alkohol braucht der Sud, sonst lohnt das Feuer nicht. */
    public static final float MINDESTALKOHOL = 2;
    /** Aus zwei Portionen Sud wird ein Schnaps. */
    public static final int AUSBEUTE = 2;

    private static final int GUTER_VORLAUF = 4;
    private static final int GUTER_NACHLAUF = 12;
    /** Mehr Alkohol gibt eine Brennblase nicht her. */
    private static final double STAERKSTER = 90;
    private static final double DICHTE = 1.6;
    /** Wie viel Eigengeschmack nach einem, zwei und drei Durchgaengen bleibt. */
    private static final double[] BLEIBT = {1, 0.8, 0.45};
    private static final double[] FEUERFEHLER = {0, 0, 2, 8, 16};
    private static final double[] FEUERDUFT = {1.12, 1.05, 1, 0.85, 0.7};
    private static final double[] FEUERZEIT = {2, 1.4, 1, 0.75, 0.55};
    private static final int SEKUNDEN = 180;

    private Brennrechner()
    {
    }

    /** Was im Aromakorb liegt, je einfachem Sud. */
    public record Korbgabe(Profil profil, int klasse, double menge)
    {
    }

    public static boolean geeignet(final Sud s)
    {
        return s.phase() == Sud.VERGOREN && s.alkohol() >= MINDESTALKOHOL;
    }

    /** Volumenprozent nach so vielen Durchgaengen: aus 5 % werden 25, 59 und 74. */
    public static float alkohol(final double vorher, final int durchgaenge)
    {
        double a = vorher;
        for (int i = 0; i < durchgaenge; i++)
        {
            a = STAERKSTER * a / (a + 13);
        }
        return Braurechner.rund(a);
    }

    public static int sekunden(final int durchgaenge, final int feuer)
    {
        return (int) Math.round(SEKUNDEN * durchgaenge * FEUERZEIT[feuer - 1]);
    }

    /** Wie viel Aroma ein Schnaps mindestens braucht. Dreimal gebrannt darf er fast nach nichts schmecken. */
    static double kraft(final int durchgaenge)
    {
        return durchgaenge >= 3 ? 3 : durchgaenge == 2 ? 7 : 9;
    }

    /** Welcher Teil eines Aromas mit dem Dampf uebergeht. */
    private static double fluechtig(final Aroma a)
    {
        return switch (a)
        {
            case FRUCHTIG, BLUMIG -> 1.15;
            case WUERZIG -> 1;
            case MALZIG -> 0.85;
            case RAUCHIG -> 0.9;
            case ROESTIG -> 0.6;
            case SUESS -> 0.5;
            case SAUER -> 0.45;
            case BITTER -> 0.3;
        };
    }

    private static Aromen dampf(final Aromen a)
    {
        Aromen neu = Aromen.LEER;
        for (final Aroma x : Aroma.values())
        {
            neu = neu.plus(x, a.wert(x) * fluechtig(x));
        }
        return neu;
    }

    public static Sud brenne(final Sud s, final Brand b, final List<Korbgabe> korb)
    {
        final int feuer = b.feuer() - 1;
        // Mit dem Vorlauf geht zuerst der Duft verloren
        final double zuViel = Math.max(0, b.vorlauf() - GUTER_VORLAUF);
        final double duft = FEUERDUFT[feuer] * (1 - 0.08 * zuViel);
        final double nach = b.nachlauf() / (double) GUTER_NACHLAUF;
        Aromen a = Aromen.LEER;
        for (final Map.Entry<Aroma, Float> e : dampf(s.aromen()).karte().entrySet())
        {
            final double teil = switch (e.getKey())
            {
                case FRUCHTIG, BLUMIG -> duft;
                // Malz und Rauch kommen spaet
                case MALZIG, RAUCHIG, ROESTIG -> 0.7 + 0.3 * nach;
                default -> 1;
            };
            a = a.plus(e.getKey(), e.getValue() * teil);
        }
        a = a.mal(DICHTE * BLEIBT[b.durchgaenge() - 1]);
        double roh = s.rohguete();
        for (final Korbgabe k : korb)
        {
            a = a.plus(dampf(Gabenrechner.dampf(k.profil(), k.menge())), duft);
            final double anteil = Math.min(0.3, k.menge() / 40.0);
            roh = roh * (1 - anteil) + Braurechner.rohguete(k.klasse()) * anteil;
        }
        a = a.plus(Aroma.ROESTIG, Math.max(0, feuer - 2) * 3);
        final double abzug = s.abzug() + FEUERFEHLER[feuer] + Math.max(0, SICHERER_VORLAUF - b.vorlauf()) * 6 + zuViel * 0.8
                + Math.max(0, b.nachlauf() - GUTER_NACHLAUF - 3) * 1.2;
        return new Sud(Sud.GEBRANNT, 0, 0, a, 0, 2, (float) roh, (float) abzug, alkohol(s.alkohol(), b.durchgaenge()), s.bonus(), s.rezept().mitBrand(b),
                s.herkunft().ohneRot());
    }
}
