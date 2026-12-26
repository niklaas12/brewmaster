package fantasyserver.brewmaster.braubuch;

import fantasyserver.botanik.sorte.Sorten;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.botanik.Botanik;
import fantasyserver.botanik.herbarium.Herbarium;
import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Was ein Spieler ueber das Brauen weiss. Haengt als Attachment am Spieler und bleibt nach dem Tod erhalten.
 *
 * @param sorten nur im Buch gefuellt, siehe {@link #fuerBuch}. Am Spieler steht hier hoechstens noch Altes aus frueheren Versionen
 */
public record Wissen(List<ResourceLocation> sorten, List<ResourceLocation> hefen, List<ResourceLocation> zutaten, List<ResourceLocation> stile, List<Rezept> rezepte)
{
    public static final int REZEPTE = 40;
    public static final Wissen LEER = new Wissen(List.of(), List.of(), List.of(), List.of(), List.of());
    /** Bis 0.4 gehoerten die Sorten dem Braumeister. */
    private static final Codec<ResourceLocation> SORTE = ResourceLocation.CODEC.xmap(k -> k.getNamespace().equals(Brewmaster.MOD_ID) ? Botanik.id(k.getPath()) : k, k -> k);
    public static final Codec<Wissen> CODEC = RecordCodecBuilder.create(i -> i.group(
            SORTE.listOf().optionalFieldOf("sorten", List.of()).forGetter(Wissen::sorten),
            ResourceLocation.CODEC.listOf().optionalFieldOf("hefen", List.of()).forGetter(Wissen::hefen),
            Zutaten.SCHLUESSEL.listOf().optionalFieldOf("zutaten", List.of()).forGetter(Wissen::zutaten),
            ResourceLocation.CODEC.listOf().optionalFieldOf("stile", List.of()).forGetter(Wissen::stile),
            Rezept.CODEC.listOf().optionalFieldOf("rezepte", List.of()).forGetter(Wissen::rezepte)
    ).apply(i, Wissen::new));

    public static Wissen von(final Player p)
    {
        return p.getData(Inhalt.WISSEN.get());
    }

    private static List<ResourceLocation> mit(final List<ResourceLocation> l, final ResourceLocation id)
    {
        final List<ResourceLocation> neu = new ArrayList<>(l);
        neu.add(id);
        return List.copyOf(neu);
    }

    private static void melde(final Player p, final String art, final Component was)
    {
        p.displayClientMessage(Component.translatable("meldung.brewmaster.entdeckt." + art, was), true);
    }

    /** Was das Braubuch zeigt. Welche Sorten jemand kennt, weiss das Herbarium von Botanik. */
    public static Wissen fuerBuch(final Player p)
    {
        final Wissen w = von(p);
        return new Wissen(Sorten.von(p.registryAccess()).sorten().keySet().stream().filter(id -> Herbarium.kennt(p, id)).toList(), w.hefen, w.zutaten, w.stile, w.rezepte);
    }

    /** Bis 0.5 standen die Sorten im Braubuch. Sie ziehen beim naechsten Anmelden ins Herbarium um. */
    public static void zieheUm(final Player p)
    {
        final Wissen w = von(p);
        if (p instanceof ServerPlayer s && !w.sorten.isEmpty())
        {
            Herbarium.uebernimm(s, w.sorten);
            p.setData(Inhalt.WISSEN.get(), new Wissen(List.of(), w.hefen, w.zutaten, w.stile, w.rezepte));
        }
    }

    public static void lerneHefe(final Player p, final ResourceLocation id)
    {
        final Wissen w = von(p);
        if (p instanceof ServerPlayer && !w.hefen.contains(id))
        {
            p.setData(Inhalt.WISSEN.get(), new Wissen(w.sorten, mit(w.hefen, id), w.zutaten, w.stile, w.rezepte));
            melde(p, "hefe", Hefen.name(id));
        }
    }

    public static void lerneStil(final Player p, final ResourceLocation id)
    {
        final Wissen w = von(p);
        if (p instanceof ServerPlayer && !w.stile.contains(id))
        {
            p.setData(Inhalt.WISSEN.get(), new Wissen(w.sorten, w.hefen, w.zutaten, mit(w.stile, id), w.rezepte));
            melde(p, "stil", Component.translatable("stil." + id.getNamespace() + "." + id.getPath()));
        }
    }

    /** Zutaten lernt, wer ein Bier damit trinkt oder ein Rezept aufschreibt. */
    public static void lerneZutaten(final Player p, final List<ResourceLocation> ids)
    {
        final Wissen w = von(p);
        final List<ResourceLocation> neu = new ArrayList<>(w.zutaten);
        ids.stream().filter(i -> !neu.contains(i)).distinct().forEach(neu::add);
        if (p instanceof ServerPlayer && neu.size() > w.zutaten.size())
        {
            p.setData(Inhalt.WISSEN.get(), new Wissen(w.sorten, w.hefen, List.copyOf(neu), w.stile, w.rezepte));
        }
    }

    public static void merkeRezept(final Player p, final Rezept r)
    {
        lerneZutaten(p, r.zutaten().map(x -> x.ware().quelle()).toList());
        final Wissen w = von(p);
        final List<Rezept> neu = new ArrayList<>(w.rezepte);
        neu.removeIf(r::equals);
        neu.addFirst(r);
        p.setData(Inhalt.WISSEN.get(), new Wissen(w.sorten, w.hefen, w.zutaten, w.stile, List.copyOf(neu.subList(0, Math.min(REZEPTE, neu.size())))));
    }

    /** Aufgesammelte Hefe gilt als entdeckt. */
    public static void aufgehoben(final Player p, final ItemStack s)
    {
        if (s.has(Inhalt.HEFEPROBE.get()))
        {
            lerneHefe(p, s.get(Inhalt.HEFEPROBE.get()).stamm());
        }
    }
}
