package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.brewmaster.zutat.Profil;

/**
 * Woher der Zucker eines Suds stammt. Daraus ergibt sich, was fuer ein Getraenk er wird.
 *
 * @param staerke Staerke aus Getreide und anderem, das gemaischt wurde
 * @param frucht  aus Obst, Beeren und Gemuese ausser Trauben
 * @param zucker  aus Zucker und Sirup, zaehlt bei der Art nicht mit
 * @param rot     Farbe aus Schalen: 0 = keine, ab etwa 40 ein Rotwein
 * @param nahrung was die Hefe ausser Zucker braucht, zaehlt nur beim Met: Honig enthaelt keine
 */
public record Herkunft(float staerke, float traube, float frucht, float honig, float zucker, float rot, float nahrung)
{
    public static final Herkunft LEER = new Herkunft(0, 0, 0, 0, 0, 0, 0);
    /** Sude aus der Zeit vor der Kelter: eine uebliche Schuettung Malz. */
    public static final Herkunft KORN = new Herkunft(14, 0, 0, 0, 0, 0, 0);
    /** Ab diesem Anteil Staerke ist es Bier, auch wenn viel Obst darin ist. */
    private static final float BIERANTEIL = 0.4F;

    public static final Codec<Herkunft> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.optionalFieldOf("staerke", 0F).forGetter(Herkunft::staerke),
            Codec.FLOAT.optionalFieldOf("traube", 0F).forGetter(Herkunft::traube),
            Codec.FLOAT.optionalFieldOf("frucht", 0F).forGetter(Herkunft::frucht),
            Codec.FLOAT.optionalFieldOf("honig", 0F).forGetter(Herkunft::honig),
            Codec.FLOAT.optionalFieldOf("zucker", 0F).forGetter(Herkunft::zucker),
            Codec.FLOAT.optionalFieldOf("rot", 0F).forGetter(Herkunft::rot),
            Codec.FLOAT.optionalFieldOf("nahrung", 0F).forGetter(Herkunft::nahrung)
    ).apply(i, Herkunft::new));

    /** Vergaerbarer Zucker und Hefenahrung einer Zutat, nach ihrer Gruppe verbucht. */
    public Herkunft mitZucker(final Profil p, final double menge)
    {
        final float n = (float) (p.zucker() * menge);
        final float satt = (float) (nahrung + p.naehrt() * menge);
        return switch (p.gruppe())
        {
            case "traube" -> new Herkunft(staerke, traube + n, frucht, honig, zucker, rot, satt);
            case "frucht", "beere", "gemuese", "wild" -> new Herkunft(staerke, traube, frucht + n, honig, zucker, rot, satt);
            case "honig" -> new Herkunft(staerke, traube, frucht, honig + n, zucker, rot, satt);
            case "getreide" -> new Herkunft(staerke + n, traube, frucht, honig, zucker, rot, satt);
            default -> new Herkunft(staerke, traube, frucht, honig, zucker + n, rot, satt);
        };
    }

    public Herkunft mitStaerke(final double menge)
    {
        return new Herkunft((float) (staerke + menge), traube, frucht, honig, zucker, rot, nahrung);
    }

    public Herkunft mitRot(final double mehr)
    {
        return new Herkunft(staerke, traube, frucht, honig, zucker, (float) Math.min(100, rot + mehr), nahrung);
    }

    /** Farbe steigt nicht mit dem Dampf auf. */
    public Herkunft ohneRot()
    {
        return new Herkunft(staerke, traube, frucht, honig, zucker, 0, nahrung);
    }

    /** Alles ausser reinem Zucker. */
    private float eigen()
    {
        return staerke + traube + frucht + honig;
    }

    public Getraenkeart art()
    {
        if (staerke > 0 && staerke >= BIERANTEIL * eigen())
        {
            return Getraenkeart.BIER;
        }
        if (honig > traube && honig >= frucht)
        {
            return Getraenkeart.MET;
        }
        return traube > 0 && traube >= frucht ? Getraenkeart.WEIN : Getraenkeart.OBSTWEIN;
    }

    /** Welcher Teil des Zuckers nicht aus der Tuete kommt. */
    public double gehalt()
    {
        final double alles = eigen() + zucker;
        return alles <= 0 ? 0 : eigen() / alles;
    }
}
