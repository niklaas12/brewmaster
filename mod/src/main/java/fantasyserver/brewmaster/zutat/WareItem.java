package fantasyserver.brewmaster.zutat;

import fantasyserver.botanik.sorte.Lese;
import fantasyserver.brewmaster.gebraeu.Darrrechner;
import fantasyserver.brewmaster.geraet.Anzeige;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Erntegut, Gruenmalz, Malz und Roestgut. Was genau es ist, steht in der {@link Ware}. */
public class WareItem extends Item
{
    public WareItem(final Properties p)
    {
        super(p);
    }

    @Override
    public Component getName(final ItemStack stack)
    {
        final Ware w = stack.get(Inhalt.WARE.get());
        return w == null ? super.getName(stack) : Component.translatable(getDescriptionId() + ".von", Zutaten.name(w));
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        final Ware w = stack.get(Inhalt.WARE.get());
        if (w == null)
        {
            return;
        }
        if (w.klasse() > 0)
        {
            zeilen.add(Component.translatable("tooltip.brewmaster.klasse." + w.klasse()).withStyle(ChatFormatting.GRAY));
        }
        if (w.lese() != Lese.NORMAL)
        {
            zeilen.add(Component.translatable("tooltip.brewmaster.lese." + w.lese().getSerializedName()).withStyle(w.lese() == Lese.EISWEIN ? ChatFormatting.AQUA : ChatFormatting.GOLD));
        }
        if (w.keim() > 0)
        {
            zeilen.add(Component.translatable("tooltip.brewmaster.keim", Anzeige.zeit(w.keim())).withStyle(ChatFormatting.GRAY));
        }
        w.roestung().ifPresent(r -> zeilen.add(Component.translatable(r.rauch() ? "tooltip.brewmaster.roestung.rauch" : "tooltip.brewmaster.roestung", Anzeige.zeit(r.sekunden()),
                r.temperatur()).withStyle(ChatFormatting.GOLD)));
        if (ctx.registries() == null)
        {
            return;
        }
        final Darrrechner.Ergebnis e = Zutaten.von(ctx.registries()).verarbeitet(w);
        zeilen.add(Anzeige.farbe(e.profil().ebc()));
        zeilen.add(Anzeige.aromen(e.profil().aromen().prozent(), 3));
        if (w.keim() > 0)
        {
            zeilen.add(Component.translatable("tooltip.brewmaster.enzym", Math.round(e.enzym() * 100)).withStyle(ChatFormatting.GRAY));
        }
        if (w.roestung().isPresent())
        {
            if (e.feuchte() > 0.05)
            {
                zeilen.add(Component.translatable("tooltip.brewmaster.feucht").withStyle(ChatFormatting.BLUE));
            }
            if (e.verbrannt() > 0.05)
            {
                zeilen.add(Component.translatable("tooltip.brewmaster.verbrannt").withStyle(ChatFormatting.RED));
            }
        }
    }
}
