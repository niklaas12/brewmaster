package fantasyserver.brewmaster.hefe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/** Hefe eines Stamms in einer Generation: 1 = frisch aus dem Fangglas, jede Gaerung zaehlt eins weiter. */
public record Hefeprobe(ResourceLocation stamm, int generation)
{
    public static final Codec<Hefeprobe> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("stamm").forGetter(Hefeprobe::stamm),
            Codec.INT.optionalFieldOf("generation", 1).forGetter(Hefeprobe::generation)
    ).apply(i, Hefeprobe::new));
    public static final StreamCodec<ByteBuf, Hefeprobe> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, Hefeprobe::stamm, ByteBufCodecs.VAR_INT, Hefeprobe::generation, Hefeprobe::new);
}
