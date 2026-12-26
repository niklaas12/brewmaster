package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Traegt einen Sud von Geraet zu Geraet. Der Rechtsklick auf Geraete steht in {@link GeraetBlock}. */
public class SudkanneItem extends Item
{
    public SudkanneItem(final Properties p)
    {
        super(p);
    }

    public static boolean leer(final ItemStack s)
    {
        return s.is(Inhalt.SUDKANNE.get()) && !s.has(Inhalt.SUD.get());
    }

    public static boolean voll(final ItemStack s)
    {
        return s.is(Inhalt.SUDKANNE.get()) && s.has(Inhalt.SUD.get());
    }

    /** Noch nicht vergoren: taugt fuer das Fangglas. */
    public static boolean hatWuerze(final ItemStack s)
    {
        return voll(s) && s.get(Inhalt.SUD.get()).phase() < Sud.VERGOREN;
    }

    public static void fuelle(final ItemStack s, final Sud sud, final int portionen)
    {
        s.set(Inhalt.SUD.get(), sud);
        s.set(Inhalt.PORTIONEN.get(), portionen);
    }

    public static int portionen(final ItemStack s)
    {
        return s.getOrDefault(Inhalt.PORTIONEN.get(), Sud.KRUEGE);
    }

    /** Volle Kannen stapeln nicht: Beim Ausgiessen ginge sonst der Sud des ganzen Stapels verloren. */
    @Override
    public int getMaxStackSize(final ItemStack s)
    {
        return voll(s) ? 1 : super.getMaxStackSize(s);
    }

    /** Stapel aus alten Spielstaenden: Eine Kanne bleibt in der Hand, der Rest kommt ins Inventar. */
    public static void vereinzle(final ItemStack s, final net.minecraft.world.entity.player.Player wer)
    {
        if (s.getCount() > 1)
        {
            final ItemStack rest = s.split(s.getCount() - 1);
            for (int i = rest.getCount(); i > 0; i--)
            {
                wer.getInventory().placeItemBackInInventory(rest.copyWithCount(1));
            }
        }
    }

    public static void nimm(final ItemStack s, final int zahl)
    {
        final int rest = portionen(s) - zahl;
        if (rest > 0)
        {
            s.set(Inhalt.PORTIONEN.get(), rest);
        }
        else
        {
            leere(s);
        }
    }

    public static void leere(final ItemStack s)
    {
        s.remove(Inhalt.SUD.get());
        s.remove(Inhalt.PORTIONEN.get());
    }

    @Override
    public Component getName(final ItemStack stack)
    {
        final Sud s = stack.get(Inhalt.SUD.get());
        return s == null ? super.getName(stack) : Component.translatable("item.brewmaster.sudkanne.voll", Anzeige.phase(s));
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        final Sud s = stack.get(Inhalt.SUD.get());
        if (s == null)
        {
            zeilen.add(Component.translatable("tooltip.brewmaster.sudkanne").withStyle(ChatFormatting.GRAY));
            return;
        }
        zeilen.add(Component.translatable("tooltip.brewmaster.portionen", portionen(stack)).withStyle(ChatFormatting.GRAY));
        zeilen.addAll(Anzeige.sud(s));
    }

    @Override
    public boolean isBarVisible(final ItemStack s)
    {
        return voll(s) && portionen(s) < Sud.KRUEGE;
    }

    @Override
    public int getBarWidth(final ItemStack s)
    {
        return Math.round(13F * portionen(s) / Sud.KRUEGE);
    }

    @Override
    public int getBarColor(final ItemStack s)
    {
        return 0xE0A83A;
    }
}
