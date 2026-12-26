package fantasyserver.brewmaster.braubuch;

import fantasyserver.brewmaster.gebraeu.Brand;
import fantasyserver.brewmaster.gebraeu.Gabe;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.geraet.Anzeige;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.List;

/** Rezeptkarte: leer am Reifefass beschreiben, beschrieben an den Geraeten die Einstellungen uebernehmen. */
public class RezeptkarteItem extends Item
{
    public RezeptkarteItem(final Properties p)
    {
        super(p);
    }

    @Override
    public Component getName(final ItemStack stack)
    {
        final Rezept r = stack.get(Inhalt.REZEPT.get());
        return r == null ? super.getName(stack) : Component.translatable("item.brewmaster.rezeptkarte.von", titel(r));
    }

    public static Component titel(final Rezept r)
    {
        return r.name().isEmpty() ? Component.translatable("rezept.brewmaster.ohne_namen") : Component.literal(r.name());
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        final Rezept r = stack.get(Inhalt.REZEPT.get());
        if (r == null)
        {
            zeilen.add(Component.translatable("tooltip.brewmaster.rezeptkarte").withStyle(ChatFormatting.GRAY));
            return;
        }
        zeilen.addAll(zeilen(r));
    }

    /** Das Rezept als lesbare Anleitung, auch fuer das Braubuch. */
    public static List<Component> zeilen(final Rezept r)
    {
        final List<Component> l = new ArrayList<>();
        if (!r.braumeister().isEmpty())
        {
            l.add(Component.translatable("tooltip.brewmaster.braumeister", r.braumeister()).withStyle(ChatFormatting.GRAY));
        }
        l.add((r.gekeltert() ? Component.translatable("rezept.brewmaster.kelter", Anzeige.zeit(r.standzeit()), r.druck())
                : Component.translatable("rezept.brewmaster.maische", r.maischTemperatur(), Anzeige.zeit(r.maischSekunden()))).withStyle(ChatFormatting.GOLD));
        r.schuettung().forEach(p -> l.add(posten(p)));
        if (!r.gaben().isEmpty())
        {
            l.add(Component.translatable("rezept.brewmaster.kochen").withStyle(ChatFormatting.GOLD));
            for (final Gabe g : r.gaben())
            {
                l.add(posten(g.posten()).append(Component.translatable("rezept.brewmaster.bei", g.temperatur(), Anzeige.zeit(g.sekunden())).withStyle(ChatFormatting.DARK_GRAY)));
            }
        }
        final MutableComponent hefen = Component.empty();
        r.hefen().forEach(h -> hefen.append(hefen.getSiblings().isEmpty() ? "" : ", ").append(Hefen.name(h)));
        l.add(Component.translatable("rezept.brewmaster.gaerung", hefen, r.gaerTemperatur()).withStyle(ChatFormatting.GOLD));
        if (r.brand().da())
        {
            final Brand b = r.brand();
            l.add(Component.translatable("rezept.brewmaster.brand", b.durchgaenge(), b.feuer(), b.vorlauf(), b.nachlauf()).withStyle(ChatFormatting.GOLD));
            b.korb().forEach(p -> l.add(posten(p)));
        }
        if (!r.kalt().isEmpty())
        {
            l.add(Component.translatable("rezept.brewmaster.kalt").withStyle(ChatFormatting.GOLD));
            r.kalt().forEach(p -> l.add(posten(p)));
        }
        l.add(Component.translatable("rezept.brewmaster.reife", r.reifetage()).append(r.holz().map(h -> Component.literal(", ").append(Zutaten.name(h))).orElse(Component.empty()))
                .withStyle(ChatFormatting.GOLD));
        return l;
    }

    private static MutableComponent posten(final Posten p)
    {
        final MutableComponent c = Component.literal(" " + p.menge() + "x ").append(Zutaten.name(p.ware())).withStyle(ChatFormatting.GRAY);
        p.ware().roestung().ifPresent(r -> c.append(Component.translatable(r.rauch() ? "rezept.brewmaster.darre.rauch" : "rezept.brewmaster.darre", r.temperatur(),
                Anzeige.zeit(r.sekunden())).withStyle(ChatFormatting.DARK_GRAY)));
        return c;
    }
}
