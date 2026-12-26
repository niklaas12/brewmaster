package fantasyserver.brewmaster.zutat;

import fantasyserver.botanik.sorte.Lese;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * Was eine Zutat ist und was schon mit ihr geschah. Haengt als Datenkomponente an Erntegut, Gruenmalz, Malz und Geroestetem und steht
 * genauso in Rezepten. Gleiche Herkunft und gleiche Einstellungen ergeben gleiche Waren, sie stapeln also.
 *
 * @param quelle    Schluessel aus {@link Zutaten}: {@code sorte/...}, {@code zutat/...} oder {@code item/...}
 * @param klasse    Gueteklasse 1 bis 3
 * @param einschlag Schluessel des Einschlags aus einer wilden Kreuzung
 * @param keim      Keimdauer in Sekunden, 0 = nicht gemaelzt
 * @param roestung  Einstellung der Darre
 * @param lese      wann eine Traube vom Stock kam
 */
public record Ware(ResourceLocation quelle, int klasse, Optional<ResourceLocation> einschlag, int keim, Optional<Roestung> roestung, Lese lese)
{
    public static final Codec<Ware> CODEC = RecordCodecBuilder.create(i -> i.group(
            Zutaten.SCHLUESSEL.fieldOf("quelle").forGetter(Ware::quelle),
            Codec.intRange(1, 3).optionalFieldOf("klasse", 1).forGetter(Ware::klasse),
            Zutaten.SCHLUESSEL.optionalFieldOf("einschlag").forGetter(Ware::einschlag),
            Codec.INT.optionalFieldOf("keim", 0).forGetter(Ware::keim),
            Roestung.CODEC.optionalFieldOf("roestung").forGetter(Ware::roestung),
            Lese.CODEC.optionalFieldOf("lese", Lese.NORMAL).forGetter(Ware::lese)
    ).apply(i, Ware::new));
    public static final StreamCodec<ByteBuf, Ware> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, Ware::quelle,
            ByteBufCodecs.VAR_INT, Ware::klasse,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), Ware::einschlag,
            ByteBufCodecs.VAR_INT, Ware::keim,
            ByteBufCodecs.optional(Roestung.STREAM_CODEC), Ware::roestung,
            Lese.STREAM_CODEC, Ware::lese, Ware::new);

    /** Alles ausser spaet gelesenen Trauben. */
    public Ware(final ResourceLocation quelle, final int klasse, final Optional<ResourceLocation> einschlag, final int keim, final Optional<Roestung> roestung)
    {
        this(quelle, klasse, einschlag, keim, roestung, Lese.NORMAL);
    }

    public static Ware roh(final ResourceLocation quelle)
    {
        return new Ware(quelle, 1, Optional.empty(), 0, Optional.empty());
    }

    public Ware gekeimt(final int sekunden)
    {
        return new Ware(quelle, klasse, einschlag, sekunden, Optional.empty(), lese);
    }

    public Ware geroestet(final Roestung r)
    {
        return new Ware(quelle, klasse, einschlag, keim, Optional.of(r), lese);
    }
}
