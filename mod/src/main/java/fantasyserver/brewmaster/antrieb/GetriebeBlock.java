package fantasyserver.brewmaster.antrieb;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Lenkt die Drehung in alle sechs Richtungen um. */
public class GetriebeBlock extends TriebBlock
{
    public GetriebeBlock(final Properties p)
    {
        super(p);
        registerDefaultState(defaultBlockState().setValue(Triebwerk.TEMPO, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return simpleCodec(GetriebeBlock::new);
    }

    @Override
    public boolean greift(final BlockState state, final Direction seite)
    {
        return true;
    }

    @Override
    public Component auskunft(final Level level, final BlockPos pos, final BlockState state)
    {
        return Component.translatable("meldung.brewmaster.trieb." + (state.getValue(Triebwerk.TEMPO) > 0 ? "dreht" : "steht"));
    }
}
