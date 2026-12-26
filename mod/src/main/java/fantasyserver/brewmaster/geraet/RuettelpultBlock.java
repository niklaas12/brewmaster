package fantasyserver.brewmaster.geraet;

import com.mojang.serialization.MapCodec;
import fantasyserver.brewmaster.antrieb.Triebwerk;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Zwei schraege Bretter mit zwoelf Flaschen. Rechtsklick ruettelt, wenn es Zeit ist, geduckt mit leerer Hand kommt eine fertige Flasche heraus.
 * Eine Welle greift links oder rechts an und laeuft durch: Pulte in einer Reihe treiben sich gegenseitig.
 */
public class RuettelpultBlock extends GeraetBlock implements Triebwerk.Teil
{
    /** Sichtbare Flaschen. */
    public static final IntegerProperty FLASCHEN = IntegerProperty.create("flaschen", 0, Ruettelpult.FLASCHEN);
    private static final VoxelShape FORM = box(0, 0, 0, 16, 15, 16);

    public RuettelpultBlock(final Properties p)
    {
        super(p, GeraetArt.RUETTELPULT);
        registerDefaultState(defaultBlockState().setValue(FLASCHEN, 0));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec()
    {
        return simpleCodec(RuettelpultBlock::new);
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> b)
    {
        super.createBlockStateDefinition(b);
        b.add(FLASCHEN);
    }

    @Override
    protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos, final CollisionContext ctx)
    {
        return FORM;
    }

    @Override
    public boolean greift(final BlockState state, final Direction seite)
    {
        return seite.getAxis() == state.getValue(RICHTUNG).getClockWise().getAxis();
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> typ)
    {
        return level.isClientSide() ? null : createTickerHelper(typ, Inhalt.RUETTELPULT_BE.get(), Ruettelpult::tick);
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
            Triebwerk.trenne(level, pos, state);
        }
    }

    /** Eine Flasche in der Hand kommt gleich ins Pult, geduckt so viele wie hineinpassen. */
    @Override
    protected ItemInteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand,
                                              final BlockHitResult treffer)
    {
        if (!(level.getBlockEntity(pos) instanceof Ruettelpult r) || stack.is(Inhalt.REZEPTKARTE.get()))
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!nimmt(stack, r))
        {
            return super.useItemOn(stack, state, level, pos, player, hand, treffer);
        }
        if (!level.isClientSide())
        {
            final int zahl = player.isSecondaryUseActive() ? stack.getCount() : 1;
            int rein = 0;
            for (int i = 0; i < Ruettelpult.FLASCHEN && rein < zahl; i++)
            {
                rein += r.lager().insertItem(i, stack.copyWithCount(1), false).isEmpty() ? 1 : 0;
            }
            if (rein > 0)
            {
                stack.consume(rein, player);
                r.arbeite();
                klang(level, pos, SoundEvents.GLASS_PLACE);
            }
            else
            {
                melde(player, "pult_voll");
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Flaschen, die sich eignen, solange das Pult offen ist. */
    private static boolean nimmt(final ItemStack s, final Ruettelpult r)
    {
        return s.is(Inhalt.FLASCHE.get()) && r.passt(0, s);
    }

    @Override
    public boolean wirktDirekt(final ItemStack s, final GeraetBlockEntity g)
    {
        return g instanceof Ruettelpult r && nimmt(s, r) || !s.is(Inhalt.REZEPTKARTE.get()) && super.wirktDirekt(s, g);
    }

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult treffer)
    {
        if (level.getBlockEntity(pos) instanceof Ruettelpult r && r.zu())
        {
            if (player.isSecondaryUseActive() && player.getMainHandItem().isEmpty())
            {
                if (!level.isClientSide())
                {
                    r.degorgiere(player, false);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
            if (r.faellig())
            {
                if (r.starte(player))
                {
                    player.displayClientMessage(Component.translatable("meldung.brewmaster.geruettelt", r.geruettelt(), fantasyserver.brewmaster.gebraeu.Sektrechner.RUETTELN), true);
                }
                return InteractionResult.sidedSuccess(level.isClientSide());
            }
        }
        return super.useWithoutItem(state, level, pos, player, treffer);
    }
}
