package fantasyserver.brewmaster.antrieb;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Rad von drei mal drei Bloecken um diese Nabe. Fliessendes Wasser in den acht Feldern ringsum treibt es an. */
public class WasserradBlock extends TriebBlock
{
    public static final EnumProperty<Direction.Axis> ACHSE = BlockStateProperties.HORIZONTAL_AXIS;
    public static final int VOLL = 4;
    private static final int BLOCKIERT = Integer.MAX_VALUE;
    private static final VoxelShape NABE = box(3, 3, 3, 13, 13, 13);

    public WasserradBlock(final Properties p)
    {
        super(p);
        registerDefaultState(defaultBlockState().setValue(ACHSE, Direction.Axis.X).setValue(Triebwerk.TEMPO, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return simpleCodec(WasserradBlock::new);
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
        final Direction.Axis a = ctx.getClickedFace().getAxis();
        return defaultBlockState().setValue(ACHSE, a.isHorizontal() ? a : ctx.getHorizontalDirection().getClockWise().getAxis());
    }

    @Override
    protected BlockState rotate(final BlockState s, final Rotation r)
    {
        return r == Rotation.CLOCKWISE_90 || r == Rotation.COUNTERCLOCKWISE_90
                ? s.setValue(ACHSE, s.getValue(ACHSE) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X) : s;
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return NABE;
    }

    @Override
    public boolean greift(final BlockState state, final Direction seite)
    {
        return seite.getAxis() == state.getValue(ACHSE);
    }

    @Override
    protected boolean erzeugt()
    {
        return true;
    }

    @Override
    protected int miss(final Level level, final BlockPos pos, final BlockState state)
    {
        final int k = lies(level, pos, state);
        return k == BLOCKIERT ? 0 : k;
    }

    /** Je zwei Felder mit fliessendem Wasser eine Kraft, hoechstens {@link #VOLL}. Stehendes Wasser zaehlt nicht, feste Bloecke halten das Rad an. */
    private static int lies(final Level level, final BlockPos pos, final BlockState state)
    {
        final Direction quer = state.getValue(ACHSE) == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        int fliesst = 0;
        double moment = 0;
        for (int a = -1; a <= 1; a++)
        {
            for (int h = -1; h <= 1; h++)
            {
                final BlockPos p = pos.relative(quer, a).above(h);
                if (a == 0 && h == 0 || !level.isLoaded(p))
                {
                    continue;
                }
                final BlockState s = level.getBlockState(p);
                if (!s.getCollisionShape(level, p).isEmpty())
                {
                    return BLOCKIERT;
                }
                final FluidState f = s.getFluidState();
                if (f.is(FluidTags.WATER) && !f.isSource())
                {
                    fliesst++;
                    final Vec3 v = f.getFlow(level, p);
                    final double seitlich = quer.getAxis() == Direction.Axis.X ? v.x : v.z;
                    final boolean faellt = f.hasProperty(net.minecraft.world.level.material.FlowingFluid.FALLING) && f.getValue(net.minecraft.world.level.material.FlowingFluid.FALLING);
                    moment += h * seitlich + (faellt ? a : 0);
                }
            }
        }
        final int kraft = Math.min(VOLL, (fliesst + 1) / 2);
        // Um die z-Achse zaehlt die Drehung andersherum
        return moment < 0 == (state.getValue(ACHSE) == Direction.Axis.X) ? -kraft : kraft;
    }

    @Override
    public Component auskunft(final Level level, final BlockPos pos, final BlockState state)
    {
        final int k = lies(level, pos, state);
        return k == BLOCKIERT ? Component.translatable("meldung.brewmaster.rad.platz") : k == 0 ? Component.translatable("meldung.brewmaster.rad.wasser")
                : Component.translatable("meldung.brewmaster.kraft", Math.abs(k));
    }

    @Override
    public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource zufall)
    {
        if (state.getValue(Triebwerk.TEMPO) == 0)
        {
            return;
        }
        final Direction quer = state.getValue(ACHSE) == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
        final BlockPos p = pos.relative(quer, zufall.nextInt(3) - 1).above(zufall.nextInt(3) - 1);
        if (!level.getFluidState(p).isEmpty())
        {
            level.addParticle(ParticleTypes.SPLASH, p.getX() + zufall.nextDouble(), p.getY() + 0.9, p.getZ() + zufall.nextDouble(), 0, 0.1, 0);
        }
        if (zufall.nextInt(8) == 0)
        {
            level.playLocalSound(pos, SoundEvents.WATER_AMBIENT, SoundSource.BLOCKS, 0.4F, 1, false);
        }
    }
}
