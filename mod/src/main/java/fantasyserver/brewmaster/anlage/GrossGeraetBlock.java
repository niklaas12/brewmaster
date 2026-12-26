package fantasyserver.brewmaster.anlage;

import com.mojang.serialization.MapCodec;
import fantasyserver.brewmaster.geraet.GeraetArt;
import fantasyserver.brewmaster.geraet.GeraetBlock;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Ein Block eines Grossgeraets. Alle 27 Bloecke des Wuerfels sind dieser Block, das Geraet selbst sitzt unten in der Mitte. Wird einer
 * entfernt, zerfaellt das Ganze wieder in Kupferblech.
 */
public class GrossGeraetBlock extends GeraetBlock
{
    /** Platz im Wuerfel: x + 3 * z + 9 * y, von vorn links unten gezaehlt, wenn die Front nach Norden zeigt. */
    public static final IntegerProperty TEIL = IntegerProperty.create("teil", 0, 26);
    public static final int TEILE = 27;
    /** Unten in der Mitte. */
    public static final int KERN = 4;
    /** Mitte der Front. */
    public static final int FRONT = 10;
    public static final int OBEN_MITTE = 22;

    public GrossGeraetBlock(final Properties p, final GeraetArt art)
    {
        super(p, art);
        registerDefaultState(defaultBlockState().setValue(TEIL, KERN));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return simpleCodec(p -> new GrossGeraetBlock(p, art));
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> b)
    {
        super.createBlockStateDefinition(b);
        b.add(TEIL);
    }

    // ---------------------------------------------------------------------------------------------------- Lage

    public static Rotation drehung(final Direction front)
    {
        return switch (front)
        {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** Wo ein Teil liegt, vom Kern aus. */
    public static BlockPos versatz(final int teil, final Direction front)
    {
        return new BlockPos(teil % 3 - 1, teil / 9, teil / 3 % 3 - 1).rotate(drehung(front));
    }

    public static BlockPos kern(final BlockPos pos, final BlockState state)
    {
        return pos.subtract(versatz(state.getValue(TEIL), state.getValue(RICHTUNG)));
    }

    /** Unten in der Mitte jeder Seite sitzt ein Stutzen fuer Rohre und Pumpen. */
    public static boolean stutzen(final BlockState state, final Direction seite)
    {
        return seite.getAxis().isHorizontal() && versatz(state.getValue(TEIL), state.getValue(RICHTUNG)).equals(BlockPos.ZERO.relative(seite));
    }

    @Override
    @Nullable
    public GeraetBlockEntity geraet(final BlockGetter level, final BlockPos pos, final BlockState state)
    {
        final BlockPos k = kern(pos, state);
        // Der Kern kann im Nachbarchunk liegen, der gerade nicht geladen ist
        return level instanceof Level l && !l.isLoaded(k) ? null : level.getBlockEntity(k) instanceof GeraetBlockEntity g ? g : null;
    }

    @Override
    @Nullable
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state)
    {
        return state.getValue(TEIL) == KERN ? super.newBlockEntity(pos, state) : null;
    }

    @Override
    protected BlockState mirror(final BlockState s, final Mirror m)
    {
        return s;
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return Formen.form(art, state.getValue(RICHTUNG), state.getValue(TEIL));
    }

    // ---------------------------------------------------------------------------------------------------- Abbau

    @Override
    protected void onRemove(final BlockState state, final Level level, final BlockPos pos, final BlockState neu, final boolean bewegt)
    {
        if (!state.is(neu.getBlock()))
        {
            Grossbau.zerlege(level, kern(pos, state), state.getValue(RICHTUNG), this);
        }
        super.onRemove(state, level, pos, neu, bewegt);
    }

    @Override
    protected List<ItemStack> getDrops(final BlockState state, final LootParams.Builder b)
    {
        return List.of(new ItemStack(Inhalt.KESSELBLECH.get()));
    }

    @Override
    public ItemStack getCloneItemStack(final BlockState state, final HitResult ziel, final LevelReader level, final BlockPos pos, final net.minecraft.world.entity.player.Player wer)
    {
        return new ItemStack(Inhalt.KESSELBLECH.get());
    }

    // ---------------------------------------------------------------------------------------------------- Dampf

    @Override
    public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource zufall)
    {
        if (!state.getValue(AN) || state.getValue(TEIL) != OBEN_MITTE || art == GeraetArt.REIFEFASS || art == GeraetArt.KELTER)
        {
            return;
        }
        final double x = pos.getX() + 0.35 + zufall.nextDouble() * 0.3;
        final double z = pos.getZ() + 0.35 + zufall.nextDouble() * 0.3;
        if (art == GeraetArt.GAERBOTTICH)
        {
            level.addParticle(ParticleTypes.BUBBLE_POP, x, pos.getY() + 1.1, z, 0, 0.02, 0);
            return;
        }
        for (int i = 0; i < 2; i++)
        {
            level.addParticle(art == GeraetArt.SUDKESSEL ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.CLOUD, x, pos.getY() + (art == GeraetArt.SUDKESSEL ? 1.05 : 0.1), z, 0, 0.05, 0);
        }
        if (zufall.nextInt(10) == 0)
        {
            level.playLocalSound(pos, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.5F, 0.8F, false);
        }
    }
}
