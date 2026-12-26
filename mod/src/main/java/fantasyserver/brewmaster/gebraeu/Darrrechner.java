package fantasyserver.brewmaster.gebraeu;

import fantasyserver.brewmaster.zutat.Profil;
import fantasyserver.brewmaster.zutat.Roestung;

/**
 * Was Temperatur und Zeit in der Darre bewirken. Alle Kurven sind stufenlos, es gibt keine festen Roestgrade.
 * Faustregel fuer die Farbe: 15 Grad mehr wirken wie die doppelte Zeit.
 */
public final class Darrrechner
{
    public static final int MIN_TEMPERATUR = 50;
    public static final int MAX_TEMPERATUR = 230;
    public static final int MIN_SEKUNDEN = 60;
    public static final int MAX_SEKUNDEN = 1200;
    public static final int SCHRITT_SEKUNDEN = 30;

    private Darrrechner()
    {
    }

    /**
     * @param profil    Aroma, Staerke und Farbe nach dem Roesten
     * @param enzym     Enzymkraft je Korn, 0 bis etwa 1,2
     * @param feuchte   Restfeuchte, 0 = trocken bis 1 = nass
     * @param verbrannt 0 = gar nicht bis 1 = Kohle
     */
    public record Ergebnis(Profil profil, float enzym, float feuchte, float verbrannt)
    {
    }

    /** Hitze ueber die Zeit: Minuten, umgerechnet auf 80 Grad. */
    public static double last(final int temperatur, final int sekunden)
    {
        return sekunden / 60.0 * Math.pow(2, (temperatur - 80) / 15.0);
    }

    public static double farbe(final int temperatur, final int sekunden)
    {
        return Math.min(1500, 2 + 0.45 * Math.pow(last(temperatur, sekunden), 0.926));
    }

    /** Enzymkraft durch das Keimen: nach 5 Minuten fast voll. */
    public static double keimkraft(final int keimSekunden)
    {
        return keimSekunden <= 0 ? 0 : 1.2 * (1 - Math.exp(-keimSekunden / 120.0));
    }

    /** Langes Keimen zehrt vom Korn. */
    public static double ausbeute(final int keimSekunden)
    {
        return 1 - 0.18 * Math.min(1, keimSekunden / 360.0);
    }

    /** Gekeimtes, aber noch nicht gedarrtes Korn. */
    public static Ergebnis gruen(final Profil p, final int keimSekunden)
    {
        final float a = (float) ausbeute(keimSekunden);
        return new Ergebnis(new Profil(p.gruppe(), p.aromen().mal(0.7), p.zucker(), p.staerke() * a, p.bitterkraft(), p.ebc(), p.fluechtig(), p.hitze(), p.belastung(),
                p.eigenheit(), p.rot(), p.nahrung()), (float) keimkraft(keimSekunden), 1, 0);
    }

    public static Ergebnis roeste(final Profil p, final int keimSekunden, final Roestung r)
    {
        final double t = r.temperatur();
        final double min = r.sekunden() / 60.0;
        final double last = last(r.temperatur(), r.sekunden());

        final double feuchte = Math.exp(-min * Math.pow(2, (t - 80) / 20) / 1.8);
        final double verbrannt = 1 / (1 + Math.exp(-(Math.log(last) - Math.log(9000)) / 0.35));
        final double enzym = keimkraft(keimSekunden) * Math.exp(-0.03 * min * Math.pow(2, (t - 85) / 8));

        // Wie weit die Hitze gewirkt hat, und was sie bei dieser Temperatur hervorbringt
        final double umsatz = 1 - Math.exp(-last / 60);
        final double mild = 1 / (1 + Math.exp((t - 118) / 9));
        final double karamell = Math.exp(-Math.pow((t - 136) / 27, 2));
        final double roest = 1 / (1 + Math.exp(-(t - 174) / 9));
        final double anfang = 1 - Math.exp(-last / 9);

        final Aromen eigene = p.aromen();
        // Der Eigengeschmack weicht dem Roestaroma, je heisser und laenger geroestet wird
        Aromen a = eigene.mal(1 - 0.75 * roest * umsatz - 0.2 * verbrannt);
        final double koerper = 0.5 + 0.5 * Math.min(1, p.staerke() + p.zucker());
        a = a.plus(Aroma.MALZIG, koerper * mild * anfang * 0.9);
        a = a.plus(Aroma.SUESS, koerper * karamell * umsatz * 3.2);
        a = a.plus(Aroma.ROESTIG, roest * umsatz * 6.5 * (1 - 0.5 * verbrannt));
        a = a.plus(Aroma.BITTER, verbrannt * 3);
        a = a.plus(Aroma.RAUCHIG, verbrannt * 2);
        if (r.rauch())
        {
            a = a.plus(Aroma.RAUCHIG, 3 * (1 - Math.exp(-min / 5)) * (1 - 0.4 * roest));
        }

        final double verlust = ausbeute(keimSekunden) * (1 - 0.35 * roest * umsatz) * (1 - 0.5 * verbrannt);
        final Profil neu = new Profil(p.gruppe(), a, (float) (p.zucker() * (1 - 0.4 * roest * umsatz)), (float) (p.staerke() * verlust),
                (float) (p.bitterkraft() * (1 - 0.5 * umsatz)), (float) (p.ebc() + farbe(r.temperatur(), r.sekunden())),
                (float) (p.fluechtig() * (1 - 0.6 * roest)), p.hitze() * 0.5F, p.belastung(), p.eigenheit(), p.rot(), p.nahrung());
        return new Ergebnis(neu, (float) enzym, (float) feuchte, (float) verbrannt);
    }

    /** Farbe eines Biers oder Malzes als RGB, stufenlos von Strohgelb bis Schwarz. */
    public static int rgb(final double ebc)
    {
        final double[] grenzen = {2, 8, 16, 30, 50, 90, 160};
        final int[] farben = {0xF6DE86, 0xEBB545, 0xD08A2A, 0xA85A1E, 0x74361A, 0x3E1F16, 0x1C1110};
        if (ebc <= grenzen[0])
        {
            return farben[0];
        }
        for (int i = 1; i < grenzen.length; i++)
        {
            if (ebc <= grenzen[i])
            {
                final double f = (ebc - grenzen[i - 1]) / (grenzen[i] - grenzen[i - 1]);
                return misch(farben[i - 1], farben[i], f);
            }
        }
        return farben[farben.length - 1];
    }

    public static int misch(final int a, final int b, final double f)
    {
        int c = 0;
        for (int s = 0; s <= 16; s += 8)
        {
            c |= (int) Math.round((a >> s & 255) * (1 - f) + (b >> s & 255) * f) << s;
        }
        return c;
    }
}
