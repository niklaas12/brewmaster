package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * Was auf dem Etikett einer Flasche zusaetzlich steht. Bier braucht es nicht.
 *
 * @param rot      Farbe aus Schalen, siehe {@link Herkunft}
 * @param rest     Zucker, den die Hefe uebrig liess, in Grad Plato
 * @param jahrgang Spieljahr der Abfuellung, 0 ohne Jahreszeiten
 * @param perlage  aus der Flaschengaerung
 */
public record Weinwerte(float rot, float rest, int jahrgang, Perlage perlage)
{
    public static final Weinwerte LEER = new Weinwerte(0, 0, 0);
    private static final float ROSE = 8;
    private static final float ROT = 40;

    public static final Codec<Weinwerte> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.optionalFieldOf("rot", 0F).forGetter(Weinwerte::rot),
            Codec.FLOAT.optionalFieldOf("rest", 0F).forGetter(Weinwerte::rest),
            Codec.INT.optionalFieldOf("jahrgang", 0).forGetter(Weinwerte::jahrgang),
            Perlage.CODEC.optionalFieldOf("perlage", Perlage.KEINE).forGetter(Weinwerte::perlage)
    ).apply(i, Weinwerte::new));

    /** Ein stiller Wein. */
    public Weinwerte(final float rot, final float rest, final int jahrgang)
    {
        this(rot, rest, jahrgang, Perlage.KEINE);
    }

    /** Schluessel der Suesse: trocken bis suess, die Grenzen folgen etwa dem Weinrecht. */
    public String suesse()
    {
        return rest < 0.9 ? "trocken" : rest < 1.8 ? "halbtrocken" : rest < 4 ? "lieblich" : "suess";
    }

    /** Schluessel der Farbe. Helles heisst nur beim Wein weiss. */
    public static String farbe(final Getraenkeart art, final float rot)
    {
        return rot >= ROT ? "rot" : rot >= ROSE ? "rose" : art == Getraenkeart.WEIN ? "weiss" : "golden";
    }

    /** Farbe im Glas: von blassem Gold ueber Rosa bis Tiefrot. */
    public static int rgb(final double ebc, final double rot)
    {
        final int hell = ebc <= 12 ? Darrrechner.misch(0xF3EBB4, 0xE3B94A, Math.max(0, ebc - 2) / 10) : Darrrechner.misch(0xE3B94A, 0x8A4A1C, Math.min(1, (ebc - 12) / 50));
        if (rot <= 25)
        {
            return Darrrechner.misch(hell, 0xEC8C8C, rot / 25);
        }
        return rot <= 60 ? Darrrechner.misch(0xEC8C8C, 0xA31C34, (rot - 25) / 35) : Darrrechner.misch(0xA31C34, 0x5A0F26, Math.min(1, (rot - 60) / 40));
    }
}
