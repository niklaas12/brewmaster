package fantasyserver.brewmaster.anlage;

import com.mojang.serialization.MapCodec;
import fantasyserver.brewmaster.antrieb.Triebwerk;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Foerdert Sud von hinten nach vorn, von einem Grossgeraet zum naechsten. Wellen greifen an den vier uebrigen Seiten an. Geduckt mit
 * leerer Hand angeklickt kehrt sie die Richtung um, ein Redstonesignal haelt sie an.
 */
public class PumpeBlock extends BaseEntityBlock implements Triebwerk.Teil
{
    /** Zeigt zum Ausgang. */
    public static final DirectionProperty RICHTUNG = BlockStateProperties.FACING;
    /** Foerdert gerade. */
    public static final BooleanProperty AN = BooleanProperty.create("an");

    public PumpeBlock(final Properties p)
    {
        super(p);
        registerDefaultState(defaultBlockState().setValue(RICHTUNG, Direction.NORTH).setValue(AN, false).setValue(Triebwerk.TEMPO, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return simpleCodec(PumpeBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> b)
    {
        b.add(RICHTUNG, AN, Triebwerk.TEMPO);
    }

    /** An ein Rohr oder Grossgeraet gesetzt foerdert sie davon weg, sonst in Blickrichtung. */
    @Override
    public BlockState getStateForPlacement(final BlockPlaceContext ctx)
    {
        final Direction f = ctx.getClickedFace();
        final boolean anRohr = Leitung.anschluss(ctx.getLevel().getBlockState(ctx.getClickedPos().relative(f.getOpposite())), f);
        return defaultBlockState().setValue(RICHTUNG, anRohr ? f : ctx.getNearestLookingDirection());
    }

    @Override
    protected BlockState rotate(final BlockState s, final Rotation r)
    {
        return s.setValue(RICHTUNG, r.rotate(s.getValue(RICHTUNG)));
    }

    @Override
    protected BlockState mirror(final BlockState s, final Mirror m)
    {
        return s.setValue(RICHTUNG, m.mirror(s.getValue(RICHTUNG)));
    }

    @Override
    protected RenderShape getRenderShape(final BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Override
    public boolean greift(final BlockState state, final Direction seite)
    {
        return seite.getAxis() != state.getValue(RICHTUNG).getAxis();
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state)
    {
        return new PumpeBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> typ)
    {
        return level.isClientSide() ? null : createTickerHelper(typ, Inhalt.PUMPE_BE.get(), PumpeBlockEntity::tick);
    }

    @Override
    protected void onPlace(final BlockState state, final Level level, final BlockPos pos, final BlockState alt, final boolean bewegt)
    {
        super.onPlace(state, level, pos, alt, bewegt);
        if (!alt.is(this))
        {
            Triebwerk.aktualisiere(level, pos);
        }
    }

    @Override
    protected void onRemove(final BlockState state, final Level level, final BlockPos pos, final BlockState neu, final boolean bewegt)
    {
        super.onRemove(state, level, pos, neu, bewegt);
        if (!state.is(neu.getBlock()))
        {
            Leitung.beruhige(level, pos);
            Triebwerk.trenne(level, pos, state);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult treffer)
    {
        if (!level.isClientSide())
        {
            if (player.isSecondaryUseActive())
            {
                Leitung.beruhige(level, pos);
                level.setBlock(pos, state.setValue(RICHTUNG, state.getValue(RICHTUNG).getOpposite()).setValue(AN, false), UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.COPPER_TRAPDOOR_OPEN, SoundSource.BLOCKS, 0.6F, 1);
                player.displayClientMessage(Component.translatable("meldung.brewmaster.pumpe.gedreht"), true);
            }
            else if (level.getBlockEntity(pos) instanceof PumpeBlockEntity p)
            {
                player.displayClientMessage(p.auskunft(), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void animateTick(final BlockState state, final Level level, final BlockPos pos, final RandomSource zufall)
    {
        if (state.getValue(AN) && zufall.nextInt(4) == 0)
        {
            level.playLocalSound(pos, SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_AMBIENT, SoundSource.BLOCKS, 0.15F, 1.4F, false);
        }
    }

    @Override
    public void appendHoverText(final ItemStack stack, final Item.TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("tooltip.brewmaster.pumpe").withStyle(ChatFormatting.GRAY));
        zeilen.add(Component.translatable("tooltip.brewmaster.pumpe.wasser").withStyle(ChatFormatting.GRAY));
    }
}
