package fantasyserver.brewmaster.braubuch;

import fantasyserver.brewmaster.inhalt.Pakete;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/** Das Braubuch. Das Wissen haengt am Spieler, nicht am Buch. */
public class BraubuchItem extends Item
{
    public BraubuchItem(final Properties p)
    {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand)
    {
        if (player instanceof ServerPlayer s)
        {
            PacketDistributor.sendToPlayer(s, new Pakete.Buch(Wissen.fuerBuch(s)));
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide());
    }
}
