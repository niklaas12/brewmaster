package fantasyserver.brewmaster.getraenk;

import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Ein Krug selbst gebrautes Bier, eine Flasche Wein oder Schnaps. Rechtsklick trinkt, beim Schleichen wird er abgestellt. */
public class BierItem extends BlockItem
{
    private final ResourceLocation leer;

    /** @param leer was nach dem Trinken uebrig bleibt */
    public BierItem(final Block block, final Properties p, final ResourceLocation leer)
    {
        super(block, p);
        this.leer = leer;
    }

    /** Krug, Wein- oder Schnapsflasche, je nachdem was es ist. */
    public static BierItem von(final Gebraeu g)
    {
        return g.typ() == Getraenkeart.SCHNAPS ? Inhalt.SCHNAPS.get() : g.typ().flasche() ? Inhalt.FLASCHE.get() : Inhalt.BIER.get();
    }

    public static ItemStack mit(final Gebraeu g)
    {
        final ItemStack s = new ItemStack(von(g));
        s.set(Inhalt.GEBRAEU.get(), g);
        return s;
    }

    @Override
    public String getDescriptionId()
    {
        return Util.makeDescriptionId("item", BuiltInRegistries.ITEM.getKey(this));
    }

    @Override
    public Component getName(final ItemStack stack)
    {
        final Gebraeu g = stack.get(Inhalt.GEBRAEU.get());
        return g == null ? super.getName(stack) : Etikett.name(g);
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        final Gebraeu g = stack.get(Inhalt.GEBRAEU.get());
        if (g != null)
        {
            zeilen.addAll(Etikett.zeilen(g, ctx.registries()));
        }
    }

    @Override
    public InteractionResult useOn(final UseOnContext ctx)
    {
        return ctx.getPlayer() != null && ctx.getPlayer().isSecondaryUseActive() ? super.useOn(ctx) : InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(final Level level, final Player player, final InteractionHand hand)
    {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public UseAnim getUseAnimation(final ItemStack stack)
    {
        return UseAnim.DRINK;
    }

    @Override
    public int getUseDuration(final ItemStack stack, final LivingEntity wer)
    {
        return 32;
    }

    @Override
    public ItemStack finishUsingItem(final ItemStack stack, final Level level, final LivingEntity wer)
    {
        final Gebraeu g = stack.get(Inhalt.GEBRAEU.get());
        if (!level.isClientSide() && g != null)
        {
            Trunk.trinke(wer, g);
            if (wer instanceof Player p)
            {
                g.stil().ifPresent(s -> Wissen.lerneStil(p, s));
                g.auffaellig().ifPresent(a -> Wissen.lerneZutaten(p, List.of(a)));
            }
        }
        final ItemStack krug = new ItemStack(BuiltInRegistries.ITEM.get(leer));
        if (wer instanceof Player p)
        {
            return ItemUtils.createFilledResult(stack, p, krug);
        }
        stack.shrink(1);
        return stack.isEmpty() ? krug : stack;
    }
}
