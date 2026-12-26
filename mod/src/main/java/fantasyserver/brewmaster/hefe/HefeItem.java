package fantasyserver.brewmaster.hefe;

import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Hefe eines Stamms. */
public class HefeItem extends Item
{
    public HefeItem(final Properties p)
    {
        super(p);
    }

    @Override
    public Component getName(final ItemStack stack)
    {
        final Hefeprobe h = stack.get(Inhalt.HEFEPROBE.get());
        return h == null ? super.getName(stack) : Hefen.name(h.stamm());
    }

    @Override
    public void appendHoverText(final ItemStack stack, final TooltipContext ctx, final List<Component> zeilen, final TooltipFlag flag)
    {
        final Hefeprobe h = stack.get(Inhalt.HEFEPROBE.get());
        if (h == null || ctx.registries() == null)
        {
            return;
        }
        zeilen.add(Component.translatable("tooltip.brewmaster.generation", h.generation()).withStyle(h.generation() <= 5 ? ChatFormatting.GREEN : ChatFormatting.RED));
        final Hefestamm s = Register.alle(ctx.registries(), Register.HEFE).get(h.stamm());
        if (s != null)
        {
            zeilen.addAll(beschreibung(s));
        }
    }

    public static List<Component> beschreibung(final Hefestamm s)
    {
        final MutableComponent aromen = Component.empty();
        s.aromen().karte().keySet().stream().sorted((a, b) -> Float.compare(s.aromen().wert(b), s.aromen().wert(a))).limit(3)
                .forEach((Aroma a) -> aromen.append(aromen.getSiblings().isEmpty() ? "" : ", ").append(a.text()));
        return List.of(Component.translatable("tooltip.brewmaster.hefe.fenster", s.minTemperatur(), s.maxTemperatur()).withStyle(ChatFormatting.GRAY),
                Component.translatable("tooltip.brewmaster.hefe.grenze", Math.round(s.alkoholgrenze())).withStyle(ChatFormatting.GRAY),
                Component.translatable("tooltip.brewmaster.hefe.aromen", aromen).withStyle(ChatFormatting.GRAY));
    }
}
