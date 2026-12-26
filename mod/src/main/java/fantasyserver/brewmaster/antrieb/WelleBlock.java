package fantasyserver.brewmaster.antrieb;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Gibt die Drehung geradeaus weiter. */
public class WelleBlock extends TriebBlock
{
    public static final EnumProperty<Direction.Axis> ACHSE = BlockStateProperties.AXIS;
    private static final VoxelShape X = box(0, 5, 5, 16, 11, 11);
    private static final VoxelShape Y = box(5, 0, 5, 11, 16, 11);
    private static final VoxelShape Z = box(5, 5, 0, 11, 11, 16);

    public WelleBlock(final Properties p)
    {
        super(p);
        registerDefaultState(defaultBlockState().setValue(ACHSE, Direction.Axis.X).setValue(Triebwerk.TEMPO, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return simpleCodec(WelleBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> b)
    {
        super.createBlockStateDefinition(b);
        b.add(ACHSE);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext ctx)
    {
        return defaultBlockState().setValue(ACHSE, ctx.getClickedFace().getAxis());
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

    @Override
    public boolean greift(final BlockState state, final Direction seite)
    {
        return seite.getAxis() == state.getValue(ACHSE);
    }

    @Override
    public Component auskunft(final Level level, final BlockPos pos, final BlockState state)
    {
        return Component.translatable("meldung.brewmaster.trieb." + (state.getValue(Triebwerk.TEMPO) > 0 ? "dreht" : "steht"));
    }
}
