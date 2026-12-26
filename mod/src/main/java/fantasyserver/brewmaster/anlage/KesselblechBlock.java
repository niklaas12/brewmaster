package fantasyserver.brewmaster.anlage;

import fantasyserver.brewmaster.geraet.GeraetArt;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/** Baustoff der Grossgeraete: ein Wuerfel aus 3 x 3 x 3, dann mit einem einfachen Geraet anklicken. */
public class KesselblechBlock extends Block
{
    public KesselblechBlock(final Properties p)
    {
        super(p);
    }

    @Override
    protected ItemInteractionResult useItemOn(final ItemStack stack, final BlockState state, final Level level, final BlockPos pos, final Player player, final InteractionHand hand,
                                              final BlockHitResult treffer)
    {
        final GeraetArt art = Grossbau.kernart(stack);
        if (art == null)
        {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level instanceof ServerLevel s)
        {
            Grossbau.forme(s, pos, treffer.getDirection(), player, stack, art);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public void appendHoverText(final ItemStack stack, final Item.TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        zeilen.add(Component.translatable("tooltip.brewmaster.kesselblech").withStyle(ChatFormatting.GRAY));
    }
}
