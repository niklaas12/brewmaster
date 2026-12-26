package fantasyserver.brewmaster.gebraeu;

import fantasyserver.brewmaster.zutat.Profil;

/**
 * Was eine Zugabe bei einer bestimmten Temperatur der Wuerze abgibt. Bitterstoffe loesen sich nur in der Hitze, Aroma verfliegt in ihr.
 */
public final class Gabenrechner
{
    public static final int KOCHEND = 100;
    /** Bitterstoffe je Stueck und Bitterkraft bei vollem Auskochen (ergibt etwa IBU). */
    private static final double BITTER = 1.5;
    /** Aroma je Stueck im Verhaeltnis zum Malz. */
    private static final double AROMA = 2;

    private Gabenrechner()
    {
    }

    /** @param bitter geloeste Bitterstoffe, @param aromen Aroma, das im Sud bleibt */
    public record Ergebnis(float bitter, Aromen aromen)
    {
    }

    /** Anteil der Bitterstoffe, der sich bei dieser Temperatur loest: 100 Grad voll, 90 etwa die Haelfte, 80 etwa ein Fuenftel, 60 fast nichts. */
    public static double loesung(final double temperatur)
    {
        return Math.pow(2, (Math.min(KOCHEND, temperatur) - KOCHEND) / 9.2);
    }

    /** Anteil des Aromas, der bleibt. */
    public static double bleibt(final double temperatur, final double sekunden, final double fluechtig)
    {
        return Math.exp(-fluechtig * sekunden / 60 * 0.5 * Math.pow(2, (Math.min(KOCHEND, temperatur) - KOCHEND) / 10));
    }

    /** Viel hilft nicht beliebig viel: ab etwa 12 Stueck gibt mehr kaum noch etwas ab. */
    public static double wirksam(final double menge)
    {
        return 14 * (1 - Math.exp(-menge / 14.0));
    }

    /**
     * @param extrakt Stammwuerze: starke Wuerze loest weniger Bitterstoffe
     */
    public static Ergebnis heiss(final Profil p, final double menge, final double temperatur, final double sekunden, final double extrakt)
    {
        final double min = sekunden / 60;
        final double n = wirksam(menge);
        final double dichte = Math.exp(-Math.max(0, extrakt - 12) * 0.03);
        final double bitter = BITTER * n * p.bitterkraft() * loesung(temperatur) * (1 - Math.exp(-min / 2.5)) * dichte;
        final double auszug = (1 - p.hitze() + p.hitze() * Math.max(0, Math.min(1, (temperatur - 20) / 75))) * (1 - Math.exp(-min / 0.6));
        return new Ergebnis((float) bitter, p.aromen().mal(AROMA * n * auszug * bleibt(temperatur, sekunden, p.fluechtig())));
    }

    /** Zugabe in Gaerbottich oder Reifefass: keine Bitterstoffe, das Aroma bleibt ganz. */
    public static Ergebnis kalt(final Profil p, final double menge, final double tage)
    {
        final double auszug = (1 - 0.9 * p.hitze()) * (1 - Math.exp(-tage / 0.4));
        return new Ergebnis(0, p.aromen().mal(AROMA * wirksam(menge) * auszug));
    }

    /** Aromakorb der Brennblase: Der heisse Dampf nimmt das ganze Aroma mit, Bitterstoffe bleiben zurueck. */
    static Aromen dampf(final Profil p, final double menge)
    {
        return p.aromen().mal(AROMA * wirksam(menge));
    }

    /** Zu lange gestopfter Hopfen (und jedes bittere Kraut) schmeckt grasig. */
    public static double grasig(final Profil p, final double tage)
    {
        return p.bitterkraft() <= 0 ? 0 : Math.min(18, Math.max(0, tage - 3) * 4);
    }
}
