package fantasyserver.brewmaster.hefe;

import com.mojang.serialization.MapCodec;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.geraet.SudkanneItem;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/** Fangglas: mit Wuerze gefuellt und offen aufgestellt, siedelt sich darin die Hefe der Umgebung an. */
public class FangglasBlock extends Block
{
    /** 0 = leer, 1 = Wuerze, 2 = es gaert, 3 = Hefe fertig. */
    public static final IntegerProperty STAND = IntegerProperty.create("stand", 0, 3);
    private static final VoxelShape FORM = box(5, 0, 5, 11, 9, 11);
    private static final float TEMPO = 0.12F;

    public FangglasBlock(final Properties p)
    {
        super(p);
        registerDefaultState(defaultBlockState().setValue(STAND, 0));
    }

    @Override
    protected MapCodec<? extends Block> codec()
    {
        return simpleCodec(FangglasBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> b)
    {
        b.add(STAND);
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos)
    {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(final BlockState state, final Direction d, final BlockState nachbar, final net.minecraft.world.level.LevelAccessor level, final BlockPos pos, final BlockPos dort)
    {
        return d == Direction.DOWN && !state.canSurvive(level, pos) ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected boolean isRandomlyTicking(final BlockState state)
    {
        return state.getValue(STAND) == 1 || state.getValue(STAND) == 2;
    }

    @Override
    protected void randomTick(final BlockState state, final ServerLevel level, final BlockPos pos, final RandomSource zufall)
    {
        if (zufall.nextFloat() < TEMPO * 2)
        {
            level.setBlock(pos, state.setValue(STAND, state.getValue(STAND) + 1), UPDATE_ALL);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand,
                                              final BlockHitResult treffer)
    {
        if (state.getValue(STAND) != 0 || !SudkanneItem.hatWuerze(stack))
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide())
        {
            SudkanneItem.vereinzle(stack, player);
            SudkanneItem.nimm(stack, 1);
            level.setBlock(pos, state.setValue(STAND, 1), UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 1, 1);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult treffer)
    {
        if (state.getValue(STAND) != 3)
        {
            if (!level.isClientSide())
            {
                player.displayClientMessage(Component.translatable(state.getValue(STAND) == 0 ? "meldung.brewmaster.fangglas.leer" : "meldung.brewmaster.fangglas.warten"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!level.isClientSide())
        {
            final Hefeprobe h = new Hefeprobe(Hefen.fange(level, pos, level.getRandom()), 1);
            popResource(level, pos, Hefen.stack(h, 2));
            Wissen.lerneHefe(player, h.stamm());
            level.setBlock(pos, state.setValue(STAND, 0), UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1, 1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected List<ItemStack> getDrops(final BlockState state, final LootParams.Builder b)
    {
        final ItemStack glas = new ItemStack(Inhalt.FANGGLAS.get());
        final net.minecraft.world.phys.Vec3 ort = b.getOptionalParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN);
        if (state.getValue(STAND) != 3 || ort == null)
        {
            return List.of(glas);
        }
        return List.of(glas, Hefen.stack(new Hefeprobe(Hefen.fange(b.getLevel(), BlockPos.containing(ort), b.getLevel().getRandom()), 1), 2));
    }
}
