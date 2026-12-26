package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.gebraeu.Gabe;

import java.util.List;
import java.util.TreeMap;

/**
 * Temperaturverlauf im Sudkessel. Er heizt auf, kocht mindestens eine Minute und kuehlt dann Stufe fuer Stufe auf die Temperaturen der
 * geplanten Gaben ab. Auf jeder Stufe bleibt er so lange wie die laengste Gabe dort.
 */
public final class Kesselplan
{
    public static final int AUFHEIZEN = 20;
    public static final int MINDESTKOCHZEIT = 60;
    private static final int KALT = 20;

    /** Haltezeit in Sekunden je Temperatur, heiss zuerst. */
    private final TreeMap<Integer, Integer> stufen = new TreeMap<>(java.util.Comparator.reverseOrder());

    public Kesselplan(final List<Gabe> gaben)
    {
        stufen.put(100, MINDESTKOCHZEIT);
        gaben.forEach(g -> stufen.merge(g.temperatur(), g.sekunden(), Math::max));
    }

    public int dauer()
    {
        return AUFHEIZEN + (100 - stufen.lastKey()) + stufen.values().stream().mapToInt(i -> i).sum();
    }

    /** Sekunde, in der eine geplante Gabe hineinkommt: so, dass sie bis zum Ende ihrer Stufe genau ihre Dauer hat. */
    public int zeitpunkt(final Gabe g)
    {
        int t = AUFHEIZEN;
        int jetzt = 100;
        for (final var s : stufen.entrySet())
        {
            t += jetzt - s.getKey();
            jetzt = s.getKey();
            if (jetzt == g.temperatur())
            {
                return t + Math.max(0, s.getValue() - g.sekunden());
            }
            t += s.getValue();
        }
        return 0;
    }

    /** Abkuehlen kostet eine Sekunde je Grad. */
    public double temperatur(final double sekunde)
    {
        if (sekunde <= 0)
        {
            return KALT;
        }
        if (sekunde < AUFHEIZEN)
        {
            return KALT + (100 - KALT) * sekunde / AUFHEIZEN;
        }
        double rest = sekunde - AUFHEIZEN;
        int jetzt = 100;
        for (final var s : stufen.entrySet())
        {
            final int weg = jetzt - s.getKey();
            if (rest < weg)
            {
                return jetzt - rest;
            }
            rest -= weg;
            jetzt = s.getKey();
            if (rest < s.getValue())
            {
                return jetzt;
            }
            rest -= s.getValue();
        }
        return jetzt;
    }
}
