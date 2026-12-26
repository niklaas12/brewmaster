package fantasyserver.brewmaster.getraenk;

import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Perlage;
import fantasyserver.brewmaster.gebraeu.Weinwerte;
import fantasyserver.brewmaster.geraet.Anzeige;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Name und Etikett eines Gebraeus. */
public final class Etikett
{
    private static final int HELL = 12;
    private static final int BERNSTEIN = 28;
    private static final int DUNKEL = 70;

    private Etikett()
    {
    }

    public static MutableComponent stil(final ResourceLocation id)
    {
        return Component.translatable("stil." + id.getNamespace() + "." + id.getPath());
    }

    /** Eigener Name, sonst Stil, sonst ein Name aus Aroma, Farbe und auffaelligster Zutat. */
    public static MutableComponent name(final Gebraeu g)
    {
        return g.name().isEmpty() ? g.stil().map(Etikett::stil).orElseGet(() -> erzeugt(g)) : Component.literal(g.name());
    }

    private static MutableComponent erzeugt(final Gebraeu g)
    {
        final Aroma a = g.aromen().leit();
        if (g.typ() != Getraenkeart.BIER)
        {
            // "Fruchtiger Rotwein", "Blumiger Met mit Ingwer"
            final String key = "name.brewmaster." + g.art() + (g.typ() == Getraenkeart.WEIN ? "." + Weinwerte.farbe(g.typ(), g.wein().rot())
                    : g.typ() == Getraenkeart.SCHNAPS ? "." + g.brand().basis().getSerializedName() : "");
            final Component aroma = Component.translatable("name.brewmaster.maennlich." + a.getSerializedName());
            return g.auffaellig().map(q -> Component.translatable(key + ".mit", aroma, Zutaten.name(q))).orElseGet(() -> Component.translatable(key, aroma));
        }
        final String farbe = g.ebc() < HELL ? "hell" : g.ebc() < BERNSTEIN ? "bernstein" : g.ebc() < DUNKEL ? "dunkel" : "schwarz";
        final Component eins = Component.translatable("name.brewmaster.aroma." + a.getSerializedName());
        final Component zwei = Component.translatable("name.brewmaster.farbe." + farbe);
        return g.auffaellig().map(q -> Component.translatable("name.brewmaster." + g.art() + ".mit", eins, zwei, Zutaten.name(q)))
                .orElseGet(() -> Component.translatable("name.brewmaster." + g.art(), eins, zwei));
    }

    public static ChatFormatting farbe(final int guete)
    {
        return guete >= 85 ? ChatFormatting.LIGHT_PURPLE : guete >= 70 ? ChatFormatting.AQUA : guete >= 50 ? ChatFormatting.GREEN : guete >= 25 ? ChatFormatting.YELLOW : ChatFormatting.RED;
    }

    public static List<Component> zeilen(final Gebraeu g, @Nullable final HolderLookup.Provider reg)
    {
        final List<Component> l = new ArrayList<>();
        // Der Stil steht nur dann extra da, wenn das Getraenk einen eigenen Namen hat
        if (!g.name().isEmpty())
        {
            l.add(g.stil().map(Etikett::stil).orElseGet(() -> erzeugt(g)).withStyle(ChatFormatting.GOLD));
        }
        l.add(Component.translatable("tooltip.brewmaster.guete", g.guete()).withStyle(farbe(g.guete())));
        l.add(Anzeige.werte(g).withStyle(ChatFormatting.GRAY));
        l.add(Anzeige.farbe(g));
        l.add(Anzeige.aromen(g.aromen(), 4));
        if (g.brand().kater())
        {
            l.add(Component.translatable("tooltip.brewmaster.kater").withStyle(ChatFormatting.RED));
        }
        final Perlage p = g.wein().perlage();
        if (p.da())
        {
            l.add(Component.translatable("tooltip.brewmaster.perlage", Anzeige.zahl(p.druck()), p.tage()).withStyle(ChatFormatting.GRAY));
            if (p.trueb())
            {
                l.add(Component.translatable("tooltip.brewmaster.trueb").withStyle(ChatFormatting.GRAY));
            }
            p.grund().ifPresent(x -> l.add(Component.translatable("tooltip.brewmaster.grundwein", stil(x)).withStyle(ChatFormatting.GRAY)));
        }
        if (g.wein().jahrgang() > 0)
        {
            l.add(Component.translatable("tooltip.brewmaster.jahrgang", g.wein().jahrgang()).withStyle(ChatFormatting.GRAY));
        }
        if (!g.braumeister().isEmpty())
        {
            l.add(Component.translatable("tooltip.brewmaster.gebraut", g.braumeister(), g.brautag(), g.reifetage()).withStyle(ChatFormatting.DARK_GRAY));
        }
        if (reg != null)
        {
            for (final MobEffectInstance e : Trunk.wirkungen(reg, g))
            {
                final MutableComponent c = Component.translatable(e.getDescriptionId());
                if (e.getAmplifier() > 0)
                {
                    c.append(" ").append(Component.translatable("potion.potency." + e.getAmplifier()));
                }
                l.add(c.append(" (").append(MobEffectUtil.formatDuration(e, 1, 20)).append(")").withStyle(e.getEffect().value().getCategory().getTooltipFormatting()));
            }
        }
        return l;
    }
}
