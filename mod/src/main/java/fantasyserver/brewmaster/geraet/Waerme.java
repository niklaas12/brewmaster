package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Waermequelle unter Maischbottich, Sudkessel und Brennblase: Lagerfeuer, Feuer, Lava, Magma oder ein brennender Ofen oder Herd. */
public final class Waerme
{
    private Waerme()
    {
    }

    /** Unter dem Geraet, beim Grossgeraet unter irgendeinem seiner neun unteren Bloecke. */
    public static boolean unter(final GeraetBlockEntity g)
    {
        final BlockPos p = g.getBlockPos();
        return unter(g.getLevel(), p) || g.gross() && BlockPos.betweenClosedStream(p.offset(-1, 0, -1), p.offset(1, 0, 1)).anyMatch(q -> unter(g.getLevel(), q));
    }

    public static boolean unter(final Level level, final BlockPos pos)
    {
        final BlockState s = level.getBlockState(pos.below());
        return s.is(Inhalt.WAERMEQUELLEN) && (!s.hasProperty(BlockStateProperties.LIT) || s.getValue(BlockStateProperties.LIT));
    }
}
