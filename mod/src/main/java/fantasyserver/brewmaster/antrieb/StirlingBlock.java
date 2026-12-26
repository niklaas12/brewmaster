package fantasyserver.brewmaster.antrieb;

import com.mojang.serialization.MapCodec;
import fantasyserver.brewmaster.geraet.Waerme;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Dreht sich, solange darunter eine Waermequelle brennt. Die Welle sitzt an der Vorderseite. */
public class StirlingBlock extends TriebBlock
{
    public static final DirectionProperty RICHTUNG = HorizontalDirectionalBlock.FACING;
    public static final int KRAFT = 3;
    private static final VoxelShape FORM = box(1, 0, 1, 15, 15, 15);

    public StirlingBlock(final Properties p)
    {
        super(p);
        registerDefaultState(defaultBlockState().setValue(RICHTUNG, Direction.NORTH).setValue(Triebwerk.TEMPO, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return simpleCodec(StirlingBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> b)
    {
        super.createBlockStateDefinition(b);
        b.add(RICHTUNG);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext ctx)
    {
        // Auf eine Welle oder Pumpe geklickt zeigt die Vorderseite dorthin, sonst zum Spieler
        final Direction d = ctx.getClickedFace().getOpposite();
        final boolean anTeil = d.getAxis().isHorizontal() && ctx.getLevel().getBlockState(ctx.getClickedPos().relative(d)).getBlock() instanceof Triebwerk.Teil;
        return defaultBlockState().setValue(RICHTUNG, anTeil ? d : ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(final BlockState s, final Rotation r)
    {
        return s.setValue(RICHTUNG, r.rotate(s.getValue(RICHTUNG)));
    }

    @Override
    protected BlockState mirror(final BlockState s, final Mirror m)
    {
        return s.rotate(m.getRotation(s.getValue(RICHTUNG)));
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    public boolean greift(final BlockState state, final Direction seite)
    {
        return seite == state.getValue(RICHTUNG);
    }

    @Override
    protected boolean erzeugt()
    {
        return true;
    }

    @Override
    protected int miss(final Level level, final BlockPos pos, final BlockState state)
    {
        return Waerme.unter(level, pos) ? KRAFT : 0;
    }

    @Override
    public Component auskunft(final Level level, final BlockPos pos, final BlockState state)
    {
        return Waerme.unter(level, pos) ? Component.translatable("meldung.brewmaster.kraft", KRAFT) : Component.translatable("hindernis.brewmaster.waerme");
    }

    @Override
    public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource zufall)
    {
        if (state.getValue(Triebwerk.TEMPO) > 0 && Waerme.unter(level, pos))
        {
            if (zufall.nextInt(4) == 0)
            {
                level.addParticle(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 0, 0.02, 0);
            }
            if (zufall.nextInt(6) == 0)
            {
                level.playLocalSound(pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.08F, 1.8F, false);
            }
        }
    }
}
