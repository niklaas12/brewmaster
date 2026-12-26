package fantasyserver.brewmaster.getraenk;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.List;

/** Bis zu drei abgestellte Kruege oder Flaschen. Jede behaelt ihren Inhalt. */
public class BierBlock extends BaseEntityBlock
{
    public static final int HOECHSTENS = 3;
    public static final IntegerProperty KRUEGE = IntegerProperty.create("kruege", 1, HOECHSTENS);
    public static final DirectionProperty RICHTUNG = HorizontalDirectionalBlock.FACING;
    private static final VoxelShape EINER = box(5, 0, 5, 11, 8, 11);
    private static final VoxelShape MEHRERE = box(1, 0, 1, 15, 8, 15);
    private static final VoxelShape FLASCHE = box(6, 0, 6, 10, 14, 10);
    private static final VoxelShape FLASCHEN = box(1, 0, 1, 15, 14, 15);

    private static final VoxelShape FLAESCHCHEN = box(6, 0, 6, 10, 9, 10);
    private static final VoxelShape FLAESCHCHENREIHE = box(2, 0, 2, 14, 9, 14);

    /** Was hier steht, bestimmt Umriss und Klang. */
    public enum Gefaess
    {
        KRUG(EINER, MEHRERE), WEINFLASCHE(FLASCHE, FLASCHEN), SCHNAPSFLASCHE(FLAESCHCHEN, FLAESCHCHENREIHE);

        private final VoxelShape eines;
        private final VoxelShape mehrere;

        Gefaess(final VoxelShape eines, final VoxelShape mehrere)
        {
            this.eines = eines;
            this.mehrere = mehrere;
        }
    }

    private final Gefaess gefaess;

    public BierBlock(final Properties p, final Gefaess gefaess)
    {
        super(p);
        this.gefaess = gefaess;
        registerDefaultState(defaultBlockState().setValue(KRUEGE, 1).setValue(RICHTUNG, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return simpleCodec(p -> new BierBlock(p, gefaess));
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> b)
    {
        b.add(KRUEGE, RICHTUNG);
    }

    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext ctx)
    {
        return defaultBlockState().setValue(RICHTUNG, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected RenderShape getRenderShape(final BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return state.getValue(KRUEGE) == 1 ? gefaess.eines : gefaess.mehrere;
    }

    @Override
    protected boolean canSurvive(final BlockState state, final LevelReader level, final BlockPos pos)
    {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(final BlockState state, final Direction seite, final BlockState nachbar, final LevelAccessor level, final BlockPos pos, final BlockPos npos)
    {
        return seite == Direction.DOWN && !canSurvive(state, level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state)
    {
        return new BierBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(final Level level, final BlockPos pos, final BlockState state, @Nullable final LivingEntity wer, final ItemStack stack)
    {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BierBlockEntity b)
        {
            b.stelle(stack);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand,
                                              final BlockHitResult treffer)
    {
        if (!stack.is(asItem()) || state.getValue(KRUEGE) >= HOECHSTENS || !(level.getBlockEntity(pos) instanceof BierBlockEntity b))
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide())
        {
            level.setBlock(pos, state.setValue(KRUEGE, state.getValue(KRUEGE) + 1), UPDATE_ALL);
            b.stelle(stack);
            stack.consume(1, player);
            level.playSound(null, pos, gefaess == Gefaess.KRUG ? SoundEvents.WOOD_PLACE : SoundEvents.GLASS_PLACE, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Mit leerer Hand einen Krug zurueckholen. */
    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult treffer)
    {
        if (!level.isClientSide() && level.getBlockEntity(pos) instanceof BierBlockEntity b)
        {
            final ItemStack krug = b.nimm();
            if (state.getValue(KRUEGE) <= 1)
            {
                level.removeBlock(pos, false);
            }
            else
            {
                level.setBlock(pos, state.setValue(KRUEGE, state.getValue(KRUEGE) - 1), UPDATE_ALL);
            }
            player.getInventory().placeItemBackInInventory(krug);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected List<ItemStack> getDrops(final BlockState state, final LootParams.Builder b)
    {
        return b.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof BierBlockEntity be ? be.kruege().stream().map(ItemStack::copy).toList() : List.of();
    }

    @Override
    public ItemStack getCloneItemStack(final LevelReader level, final BlockPos pos, final BlockState state)
    {
        return level.getBlockEntity(pos) instanceof BierBlockEntity b && !b.kruege().isEmpty() ? b.kruege().getLast().copy() : new ItemStack(this);
    }
}
