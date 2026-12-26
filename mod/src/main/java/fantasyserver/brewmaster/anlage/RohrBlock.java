package fantasyserver.brewmaster.anlage;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;
import java.util.Map;

/** Rohr mit Schauglas. Verbindet sich mit Rohren, Ventilen, Pumpen und den Stutzen der Grossgeraete. */
public class RohrBlock extends Block
{
    public static final Map<Direction, BooleanProperty> ARME = PipeBlock.PROPERTY_BY_DIRECTION;
    private static final VoxelShape[] FORMEN = new VoxelShape[64];

    static
    {
        for (int i = 0; i < 64; i++)
        {
            VoxelShape f = box(5, 5, 5, 11, 11, 11);
            for (final Direction d : Direction.values())
            {
                if ((i >> d.ordinal() & 1) == 1)
                {
                    f = Shapes.or(f, box(d == Direction.WEST ? 0 : 5, d == Direction.DOWN ? 0 : 5, d == Direction.NORTH ? 0 : 5, d == Direction.EAST ? 16 : 11,
                            d == Direction.UP ? 16 : 11, d == Direction.SOUTH ? 16 : 11));
                }
            }
            FORMEN[i] = f;
        }
    }

    public RohrBlock(final Properties p)
    {
        super(p);
        BlockState s = defaultBlockState().setValue(Leitung.FLUSS, Leitung.Fluss.LEER);
        for (final BooleanProperty a : ARME.values())
        {
            s = s.setValue(a, false);
        }
        registerDefaultState(s);
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> b)
    {
        ARME.values().forEach(b::add);
        b.add(Leitung.FLUSS);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext ctx)
    {
        BlockState s = defaultBlockState();
        for (final Direction d : Direction.values())
        {
            s = s.setValue(ARME.get(d), Leitung.verbunden(ctx.getLevel(), ctx.getClickedPos(), d));
        }
        return s;
    }

    @Override
    protected BlockState updateShape(final BlockState state, final Direction d, final BlockState nachbar, final LevelAccessor level, final BlockPos pos, final BlockPos dort)
    {
        return state.setValue(ARME.get(d), Leitung.anschluss(nachbar, d.getOpposite()));
    }

    @Override
    protected BlockState rotate(final BlockState s, final Rotation r)
    {
        BlockState neu = s;
        for (final Direction d : Direction.Plane.HORIZONTAL)
        {
            neu = neu.setValue(ARME.get(r.rotate(d)), s.getValue(ARME.get(d)));
        }
        return neu;
    }

    @Override
    protected BlockState mirror(final BlockState s, final Mirror m)
    {
        BlockState neu = s;
        for (final Direction d : Direction.Plane.HORIZONTAL)
        {
            neu = neu.setValue(ARME.get(m.mirror(d)), s.getValue(ARME.get(d)));
        }
        return neu;
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        int i = 0;
        for (final Direction d : Direction.values())
        {
            i |= state.getValue(ARME.get(d)) ? 1 << d.ordinal() : 0;
        }
        return FORMEN[i];
    }

    @Override
    protected void onRemove(final BlockState state, final Level level, final BlockPos pos, final BlockState neu, final boolean bewegt)
    {
        super.onRemove(state, level, pos, neu, bewegt);
        if (!state.is(neu.getBlock()) && state.getValue(Leitung.FLUSS) != Leitung.Fluss.LEER)
        {
            Leitung.beruhige(level, pos);
        }
    }

    @Override
    public void appendHoverText(final ItemStack stack, final Item.TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("tooltip.brewmaster.rohr").withStyle(ChatFormatting.GRAY));
    }
}
