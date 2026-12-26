package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Eine Zugabe in den Sudkessel: was, bei welcher Temperatur der Wuerze und wie lange. */
public record Gabe(Posten posten, int temperatur, int sekunden)
{
    public static final Codec<Gabe> CODEC = RecordCodecBuilder.create(i -> i.group(
            Posten.CODEC.fieldOf("posten").forGetter(Gabe::posten),
            Codec.INT.fieldOf("temperatur").forGetter(Gabe::temperatur),
            Codec.INT.fieldOf("sekunden").forGetter(Gabe::sekunden)
    ).apply(i, Gabe::new));
    public static final StreamCodec<ByteBuf, Gabe> STREAM_CODEC = StreamCodec.composite(
            Posten.STREAM_CODEC, Gabe::posten, ByteBufCodecs.VAR_INT, Gabe::temperatur, ByteBufCodecs.VAR_INT, Gabe::sekunden, Gabe::new);
}
