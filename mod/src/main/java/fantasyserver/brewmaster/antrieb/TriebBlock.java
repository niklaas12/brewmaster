package fantasyserver.brewmaster.antrieb;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/** Gemeinsames von Welle, Getriebe, Wasserrad und Stirlingmotor. */
public abstract class TriebBlock extends BaseEntityBlock implements Triebwerk.Teil
{
    protected TriebBlock(final Properties p)
    {
        super(p);
    }

    /** Fuer Spieler und Jade: Wie viel Kraft, oder woran es fehlt. */
    public abstract Component auskunft(Level level, BlockPos pos, BlockState state);

    /** Erzeugt selbst Kraft und muss deshalb regelmaessig nachsehen. */
    protected boolean erzeugt()
    {
        return false;
    }

    /** Kraft nach den Umstaenden am Ort. Das Vorzeichen ist die Drehrichtung. */
    protected int miss(final Level level, final BlockPos pos, final BlockState state)
    {
        return 0;
    }

    @Override
    public final int leistung(final Level level, final BlockPos pos, final BlockState state)
    {
        return erzeugt() ? miss(level, pos, state) : 0;
    }

    @Override
    protected void createBlockStateDefinition(final StateDefinition.Builder<Block, BlockState> b)
    {
        b.add(Triebwerk.TEMPO);
    }

    @Override
    protected RenderShape getRenderShape(final BlockState state)
    {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(final BlockPos pos, final BlockState state)
    {
        return new TriebBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(final Level level, final BlockState state, final BlockEntityType<T> typ)
    {
        return level.isClientSide() || !erzeugt() ? null : (l, p, s, be) -> {
            if (be instanceof TriebBlockEntity t)
            {
                t.pruefe(l, p, () -> miss(l, p, s));
            }
        };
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

    @Override
    protected InteractionResult useWithoutItem(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult treffer)
    {
        if (!level.isClientSide())
        {
            player.displayClientMessage(auskunft(level, pos, state), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(final ItemStack stack, final Item.TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("tooltip." + getDescriptionId().substring("block.".length())).withStyle(ChatFormatting.GRAY));
    }
}
