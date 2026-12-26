package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.StringRepresentable;

/**
 * Was auf dem Etikett eines Schnapses zusaetzlich steht.
 *
 * @param basis       woraus er gebrannt ist
 * @param durchgaenge 0 = kein Schnaps
 * @param kater       der Vorlauf blieb drin
 */
public record Brennwerte(Getraenkeart basis, int durchgaenge, boolean kater)
{
    public static final Brennwerte KEINE = new Brennwerte(Getraenkeart.BIER, 0, false);
    public static final Codec<Brennwerte> CODEC = RecordCodecBuilder.create(i -> i.group(
            StringRepresentable.fromEnum(Getraenkeart::values).fieldOf("basis").forGetter(Brennwerte::basis),
            Codec.INT.fieldOf("durchgaenge").forGetter(Brennwerte::durchgaenge),
            Codec.BOOL.optionalFieldOf("kater", false).forGetter(Brennwerte::kater)
    ).apply(i, Brennwerte::new));

    /** Farbe im Glas: klar, mit dem Holz golden bis braun, mit Beeren rot. */
    public static int rgb(final double ebc, final double rot)
    {
        final int holz = ebc <= 10 ? Darrrechner.misch(0xE6EEF0, 0xEBCB7A, Math.max(0, ebc - 2) / 8)
                : Darrrechner.misch(0xEBCB7A, 0x8A4416, Math.min(1, (ebc - 10) / 28));
        return Darrrechner.misch(holz, 0xA8203A, Math.min(1, rot / 45));
    }

    /** Schluessel der Farbe. */
    public static String farbe(final double ebc, final double rot)
    {
        return rot >= 12 ? "rot" : ebc < 4 ? "klar" : ebc < 14 ? "gold" : "bernstein";
    }
}
