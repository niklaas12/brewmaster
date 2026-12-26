package fantasyserver.brewmaster.gebraeu;

import net.minecraft.util.StringRepresentable;

/** Was aus einem Sud wird. Das entscheidet allein die Mischung, siehe {@link Herkunft#art}. Gebrannt wird aus jedem davon Schnaps. */
public enum Getraenkeart implements StringRepresentable
{
    BIER(1, 14, 1.2, 5, 2.5),
    WEIN(3, 20, 0.5, 15, 6),
    OBSTWEIN(2, 16, 0.6, 15, 6),
    MET(4, 24, 0.4, 15, 6),
    SCHNAPS(5, 30, 0.1, 22, 8);

    private final String id = name().toLowerCase(java.util.Locale.ROOT);
    private final double frueh;
    private final double spaet;
    private final double verfall;
    private final double holz;
    private final double holztage;

    /**
     * @param frueh    fruehester Hoehepunkt der Reife in Spieltagen
     * @param spaet    spaetester
     * @param verfall  was jeder Tag nach dem Hoehepunkt an Guete kostet
     * @param holz     wie stark das Fass schmeckt, wenn es lange genug wirkt
     * @param holztage wie lange das dauert
     */
    Getraenkeart(final double frueh, final double spaet, final double verfall, final double holz, final double holztage)
    {
        this.frueh = frueh;
        this.spaet = spaet;
        this.verfall = verfall;
        this.holz = holz;
        this.holztage = holztage;
    }

    public static Getraenkeart von(final String id)
    {
        for (final Getraenkeart a : values())
        {
            if (a.id.equals(id))
            {
                return a;
            }
        }
        return BIER;
    }

    double reifezeit(final double tage)
    {
        return Math.max(frueh, Math.min(spaet, tage));
    }

    /** Was frisch ohne Reife an Guete fehlt. Schnaps darf man gleich trinken. */
    double frisch()
    {
        return this == SCHNAPS ? -4 : -10;
    }

    double verfall()
    {
        return verfall;
    }

    /** Wie viel Holzaroma nach dieser Zeit im Fass steckt. */
    double holz(final double tage)
    {
        return holz * (1 - Math.exp(-tage / holztage));
    }

    /** Aus der Kelter: Kochen schadet, dafuer muss nichts gekocht werden. */
    boolean most()
    {
        return this == WEIN || this == OBSTWEIN;
    }

    /** Kommt in die Weinflasche. Bier gehoert in den Krug, Schnaps in seine eigene kleine Flasche. */
    public boolean flasche()
    {
        return this != BIER && this != SCHNAPS;
    }

    @Override
    public String getSerializedName()
    {
        return id;
    }
}
