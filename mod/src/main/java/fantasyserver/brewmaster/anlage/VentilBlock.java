package fantasyserver.brewmaster.anlage;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** Sperrt eine Leitung: von Hand oder durch ein Redstonesignal. */
public class VentilBlock extends Block
{
    public static final EnumProperty<Direction.Axis> ACHSE = BlockStateProperties.AXIS;
    public static final BooleanProperty OFFEN = BlockStateProperties.OPEN;
    private static final BooleanProperty SIGNAL = BlockStateProperties.POWERED;
    private static final VoxelShape X = box(0, 4, 4, 16, 15, 12);
    private static final VoxelShape Y = box(4, 0, 1, 12, 16, 12);
    private static final VoxelShape Z = box(4, 4, 0, 12, 15, 16);

    public VentilBlock(final Properties p)
    {
        super(p);
        registerDefaultState(defaultBlockState().setValue(ACHSE, Direction.Axis.X).setValue(OFFEN, true).setValue(SIGNAL, false).setValue(Leitung.FLUSS, Leitung.Fluss.LEER));
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> b)
    {
        b.add(ACHSE, OFFEN, SIGNAL, Leitung.FLUSS);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext ctx)
    {
        final boolean s = ctx.getLevel().hasNeighborSignal(ctx.getClickedPos());
        return defaultBlockState().setValue(ACHSE, ctx.getClickedFace().getAxis()).setValue(SIGNAL, s).setValue(OFFEN, !s);
    }

    @Override
    protected BlockState rotate(final BlockState s, final Rotation r)
    {
        return RotatedPillarBlock.rotatePillar(s, r);
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return switch (state.getValue(ACHSE))
        {
            case X -> X;
            case Y -> Y;
            case Z -> Z;
        };
    }

    private static void stelle(final Level level, final BlockPos pos, final BlockState neu)
    {
        level.setBlock(pos, neu.setValue(Leitung.FLUSS, Leitung.Fluss.LEER), UPDATE_ALL);
        if (!neu.getValue(OFFEN))
        {
            Leitung.beruhige(level, pos);
        }
        level.playSound(null, pos, SoundEvents.COPPER_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.6F, neu.getValue(OFFEN) ? 1.2F : 0.9F);
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult treffer)
    {
        if (!level.isClientSide())
        {
            stelle(level, pos, state.cycle(OFFEN));
            player.displayClientMessage(Component.translatable("meldung.brewmaster.ventil." + (state.getValue(OFFEN) ? "zu" : "auf")), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected void neighborChanged(final BlockState state, final Level level, final BlockPos pos, final Block block, final BlockPos von, final boolean bewegt)
    {
        final boolean s = level.hasNeighborSignal(pos);
        if (!level.isClientSide() && s != state.getValue(SIGNAL))
        {
            stelle(level, pos, state.setValue(SIGNAL, s).setValue(OFFEN, !s));
        }
    }

    @Override
    protected void onRemove(final BlockState state, final Level level, final BlockPos pos, final BlockState neu, final boolean bewegt)
    {
        super.onRemove(state, level, pos, neu, bewegt);
        if (!state.is(neu.getBlock()))
        {
            Leitung.beruhige(level, pos);
        }
    }

    @Override
    public void appendHoverText(final ItemStack stack, final Item.TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("tooltip.brewmaster.ventil").withStyle(ChatFormatting.GRAY));
    }
}
