package fantasyserver.brewmaster.zutat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Einstellung der Darre, mit der eine Ware geroestet wurde: x Minuten bei y Grad, ueber Holz oder neutral. */
public record Roestung(int temperatur, int sekunden, boolean rauch)
{
    public static final Codec<Roestung> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("temperatur").forGetter(Roestung::temperatur),
            Codec.INT.fieldOf("sekunden").forGetter(Roestung::sekunden),
            Codec.BOOL.optionalFieldOf("rauch", false).forGetter(Roestung::rauch)
    ).apply(i, Roestung::new));
    public static final StreamCodec<ByteBuf, Roestung> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, Roestung::temperatur, ByteBufCodecs.VAR_INT, Roestung::sekunden, ByteBufCodecs.BOOL, Roestung::rauch, Roestung::new);
}
