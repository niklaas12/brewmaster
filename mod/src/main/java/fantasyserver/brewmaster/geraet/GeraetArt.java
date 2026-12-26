package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.gebraeu.Brennrechner;
import fantasyserver.brewmaster.gebraeu.Darrrechner;
import fantasyserver.brewmaster.gebraeu.Kelterrechner;
import fantasyserver.brewmaster.gebraeu.Sektrechner;
import net.minecraft.util.StringRepresentable;

import java.util.ArrayList;
import java.util.List;

/** Die Geraete mit ihren Plaetzen und Reglern. Menue und Bild richten sich danach. */
public enum GeraetArt implements StringRepresentable
{
    MALZTENNE(List.of(new Platz(26, 40, Rolle.KORN), new Platz(206, 40, Rolle.AUSGABE)),
            List.of(new Regler("keimdauer", 60, 360, 30, 240, true))),
    DARRE(List.of(new Platz(12, 24, Rolle.ROESTGUT), new Platz(12, 68, Rolle.BRENNSTOFF), new Platz(208, 46, Rolle.AUSGABE)),
            List.of(new Regler("temperatur", Darrrechner.MIN_TEMPERATUR, Darrrechner.MAX_TEMPERATUR, 1, 80, false),
                    new Regler("dauer", Darrrechner.MIN_SEKUNDEN, Darrrechner.MAX_SEKUNDEN, Darrrechner.SCHRITT_SEKUNDEN, 300, true))),
    MAISCHBOTTICH(List.of(new Platz(10, 24, Rolle.ZUTAT), new Platz(28, 24, Rolle.ZUTAT), new Platz(46, 24, Rolle.ZUTAT),
            new Platz(10, 42, Rolle.ZUTAT), new Platz(28, 42, Rolle.ZUTAT), new Platz(46, 42, Rolle.ZUTAT)),
            List.of(new Regler("temperatur", 55, 78, 1, 66, false), new Regler("dauer", 60, 600, 30, 240, true))),
    SUDKESSEL(reihe(8, 16, 19, 27, Rolle.ZUTAT), gaben()),
    GAERBOTTICH(List.of(new Platz(10, 28, Rolle.HEFE), new Platz(28, 28, Rolle.HEFE), new Platz(46, 28, Rolle.HEFE),
            new Platz(10, 72, Rolle.AUSGABE), new Platz(28, 72, Rolle.AUSGABE), new Platz(46, 72, Rolle.AUSGABE),
            new Platz(100, 28, Rolle.ZUTAT), new Platz(118, 28, Rolle.ZUTAT), new Platz(204, 28, Rolle.AUFSATZ)),
            List.of(new Regler("aufsatz", 0, 30, 1, 10, false))),
    REIFEFASS(List.of(new Platz(10, 28, Rolle.HOLZ), new Platz(40, 28, Rolle.ZUTAT), new Platz(58, 28, Rolle.ZUTAT)), List.of()),
    KELTER(List.of(new Platz(10, 24, Rolle.OBST), new Platz(28, 24, Rolle.OBST), new Platz(46, 24, Rolle.OBST),
            new Platz(10, 42, Rolle.OBST), new Platz(28, 42, Rolle.OBST), new Platz(46, 42, Rolle.OBST)),
            List.of(new Regler("standzeit", 0, Kelterrechner.HOECHSTE_STANDZEIT, 30, 480, true), new Regler("druck", 1, Kelterrechner.HOECHSTER_DRUCK, 1, 2, false))),
    RUETTELPULT(pult(), List.of(new Regler("zucker", 0, Sektrechner.HOECHSTER_ZUCKER, 2, 24, false))),
    BRENNBLASE(List.of(new Platz(10, 28, Rolle.ZUTAT), new Platz(28, 28, Rolle.ZUTAT), new Platz(10, 46, Rolle.ZUTAT), new Platz(28, 46, Rolle.ZUTAT)),
            List.of(new Regler("durchgaenge", 1, Brennrechner.HOECHSTE_DURCHGAENGE, 1, 2, false), new Regler("feuer", 1, Brennrechner.HOECHSTES_FEUER, 1, 2, false),
                    new Regler("vorlauf", 0, Brennrechner.HOECHSTER_VORLAUF, 1, 4, false), new Regler("nachlauf", 0, Brennrechner.HOECHSTER_NACHLAUF, 1, 10, false)));

    /** So viele Gaben fasst der Plan des Sudkessels. */
    public static final int GABEN = 8;

    /** Was in einen Platz passt. */
    public enum Rolle
    {
        KORN, ROESTGUT, BRENNSTOFF, ZUTAT, OBST, HEFE, AUFSATZ, HOLZ, FLASCHE, ZUCKER, AUSGABE
    }

    public record Platz(int x, int y, Rolle rolle)
    {
    }

    /** @param zeit der Wert sind Sekunden, sonst Grad oder eine Stufe */
    public record Regler(String name, int min, int max, int schritt, int start, boolean zeit)
    {
        public int gueltig(final int wert)
        {
            return min + Math.round((Math.max(min, Math.min(max, wert)) - min) / (float) schritt) * schritt;
        }
    }

    private final List<Platz> plaetze;
    private final List<Regler> regler;

    GeraetArt(final List<Platz> plaetze, final List<Regler> regler)
    {
        this.plaetze = plaetze;
        this.regler = regler;
    }

    private static List<Platz> reihe(final int zahl, final int x, final int y, final int abstand, final Rolle rolle)
    {
        final List<Platz> l = new ArrayList<>();
        for (int i = 0; i < zahl; i++)
        {
            l.add(new Platz(x + i * abstand, y, rolle));
        }
        return List.copyOf(l);
    }

    /** Zwei Reihen zu sechs Flaschen, daneben Zucker und Hefe. */
    private static List<Platz> pult()
    {
        final List<Platz> l = new ArrayList<>(reihe(6, 10, 28, 18, Rolle.FLASCHE));
        l.addAll(reihe(6, 10, 46, 18, Rolle.FLASCHE));
        l.add(new Platz(140, 28, Rolle.ZUCKER));
        l.add(new Platz(190, 28, Rolle.HEFE));
        return List.copyOf(l);
    }

    private static List<Regler> gaben()
    {
        final List<Regler> l = new ArrayList<>();
        for (int i = 0; i < 8; i++)
        {
            l.add(new Regler("temperatur", 20, 100, 1, i == 0 ? 100 : 80, false));
            l.add(new Regler("dauer", 30, 600, 30, 180, true));
        }
        return List.copyOf(l);
    }

    public List<Platz> plaetze()
    {
        return plaetze;
    }

    public List<Regler> regler()
    {
        return regler;
    }

    /** Braucht eine Waermequelle direkt darunter. */
    public boolean brauchtWaerme()
    {
        return this == MAISCHBOTTICH || this == SUDKESSEL || this == BRENNBLASE;
    }

    public boolean brauchtWasser()
    {
        return this == MALZTENNE || this == MAISCHBOTTICH || this == BRENNBLASE;
    }

    @Override
    public String getSerializedName()
    {
        return name().toLowerCase(java.util.Locale.ROOT);
    }
}
