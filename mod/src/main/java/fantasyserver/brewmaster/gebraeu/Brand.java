package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * Wie gebrannt wurde, fuer die Rezeptkarte.
 *
 * @param durchgaenge 1 bis 3, 0 = nicht gebrannt
 * @param feuer       1 sanft bis 5 stark
 * @param vorlauf     Prozent, die am Anfang weggegossen werden
 * @param nachlauf    Prozent, die am Ende noch dazukommen
 * @param korb        was im Aromakorb lag
 */
public record Brand(int durchgaenge, int feuer, int vorlauf, int nachlauf, List<Posten> korb)
{
    public static final Brand KEINER = new Brand(0, 0, 0, 0, List.of());
    public static final Codec<Brand> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("durchgaenge").forGetter(Brand::durchgaenge),
            Codec.INT.fieldOf("feuer").forGetter(Brand::feuer),
            Codec.INT.fieldOf("vorlauf").forGetter(Brand::vorlauf),
            Codec.INT.fieldOf("nachlauf").forGetter(Brand::nachlauf),
            Posten.CODEC.listOf().optionalFieldOf("korb", List.of()).forGetter(Brand::korb)
    ).apply(i, Brand::new));

    public boolean da()
    {
        return durchgaenge > 0;
    }

    /** Zu wenig Vorlauf abgetrennt: Davon wird einem schlecht. */
    public boolean kater()
    {
        return da() && vorlauf < Brennrechner.SICHERER_VORLAUF;
    }
}
