package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.brewmaster.zutat.Ware;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Eine Menge einer Ware in einem Rezept. */
public record Posten(Ware ware, int menge)
{
    public static final Codec<Posten> CODEC = RecordCodecBuilder.create(i -> i.group(
            Ware.CODEC.fieldOf("ware").forGetter(Posten::ware),
            Codec.INT.fieldOf("menge").forGetter(Posten::menge)
    ).apply(i, Posten::new));
    public static final StreamCodec<ByteBuf, Posten> STREAM_CODEC = StreamCodec.composite(
            Ware.STREAM_CODEC, Posten::ware, ByteBufCodecs.VAR_INT, Posten::menge, Posten::new);
}
