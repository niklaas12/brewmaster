package fantasyserver.brewmaster.gebraeu;

import fantasyserver.brewmaster.zutat.Profil;

import java.util.List;
import java.util.Set;

/** Macht aus Obst Most. Kennt wie {@link Braurechner} keine Welt. */
public final class Kelterrechner
{
    public static final int HOECHSTE_STANDZEIT = 1200;
    public static final int HOECHSTER_DRUCK = 5;
    /** So viele Trauben ergeben einen Most fuer etwa 12 Prozent. */
    public static final int UEBLICHE_MENGE = 24;

    /** Beim Pressen kommt kein Wasser dazu, der Most ist deshalb dichter als eine Wuerze. */
    private static final double DICHTE = 2.4;
    private static final double[] SAFT = {0.8, 0.92, 1, 1.07, 1.13};
    private static final double[] HERB = {0, 0, 0, 4, 11};
    private static final Set<String> OBST = Set.of("traube", "frucht", "beere", "gemuese");

    private Kelterrechner()
    {
    }

    /** Nur Saftiges laesst sich pressen. */
    public static boolean pressbar(final Profil p)
    {
        return OBST.contains(p.gruppe()) && p.zucker() >= 0.1F;
    }

    /** Wie viel nach dieser Zeit aus den Schalen in den Saft uebergegangen ist. */
    public static double auszug(final int standzeit)
    {
        return 1 - Math.exp(-standzeit / 360.0);
    }

    /**
     * @param standzeit Sekunden, die das zerdrueckte Obst auf den Schalen steht: bringt Farbe, Gerbstoff und Aroma
     * @param druck     1 bis 5: mehr Saft, aber ab 4 herb
     */
    public static Sud presse(final List<Braurechner.Schuettung> alle, final int standzeit, final int druck)
    {
        final int stufe = Math.max(1, Math.min(HOECHSTER_DRUCK, druck)) - 1;
        final double auszug = auszug(standzeit);
        double menge = 0;
        double staerke = 0;
        double farbe = 0;
        double rot = 0;
        double gerbstoff = 0;
        double guete = 0;
        double abzug = 0;
        Aromen aromen = Aromen.LEER;
        Herkunft herkunft = Herkunft.LEER;
        for (final Braurechner.Schuettung s : alle)
        {
            final Profil p = s.ware().profil();
            final double n = s.menge();
            menge += n;
            staerke += n * p.staerke();
            farbe += n * p.ebc();
            rot += n * p.rot();
            gerbstoff += n * (10 + 32 * p.rot() + 8 * p.bitterkraft());
            guete += n * Braurechner.rohguete(s.klasse());
            abzug += n * 45 * s.ware().verbrannt();
            aromen = aromen.plus(p.aromen(), n);
            herkunft = herkunft.mitZucker(p, n * DICHTE * SAFT[stufe]);
        }
        if (menge <= 0)
        {
            return new Sud(Sud.WUERZE, 0, 0, Aromen.LEER, 0, 2, 0, 30, 0, 0, Rezept.LEER, Herkunft.LEER);
        }
        final double summe = herkunft.traube() + herkunft.frucht();
        final double extrakt = 32 * (1 - Math.exp(-summe / 28.3));
        final double fuelle = Math.min(1, menge / UEBLICHE_MENGE);
        final double verteilt = 14.0 / UEBLICHE_MENGE * Math.sqrt(UEBLICHE_MENGE / Math.max(UEBLICHE_MENGE, menge)) * (0.75 + 0.35 * auszug);
        final double bitter = (gerbstoff / menge * auszug + 6 * Math.max(0, stufe - 2)) * fuelle;
        // Wer lange stehen laesst und dann noch stark presst, bekommt Gerbstoff, der den Mund zusammenzieht. Rohe Staerke macht trueb
        final double fehler = abzug / menge + HERB[stufe] * (0.6 + 0.8 * auszug) + Math.min(8, staerke * 0.4);
        return new Sud(Sud.WUERZE, Braurechner.rund(extrakt), 0.99F, aromen.mal(verteilt), (float) bitter, (float) Math.max(2, farbe / menge * (0.3 + 0.7 * auszug)), (float) (guete / menge),
                (float) fehler, 0, 0, Rezept.LEER, herkunft.mitRot(100 * rot / menge * auszug * (0.5 + 0.5 * fuelle)));
    }
}
