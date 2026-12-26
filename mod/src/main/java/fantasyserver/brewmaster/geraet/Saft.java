package fantasyserver.brewmaster.geraet;

import fantasyserver.botanik.Botanik;
import fantasyserver.botanik.sorte.Sorten;
import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.gebraeu.Kelterrechner;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.zutat.Ware;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Optional;

/** Fertiger Saft aus Vinery geht ohne Kelter in den Gaerbottich. Er zaehlt als einfacher Most: bequem, aber nie besonders gut. */
public enum Saft
{
    ROT(Sorten.sorte(Botanik.id("rote_traube")), 480),
    WEISS(Sorten.sorte(Botanik.id("weisse_traube")), 0),
    APFEL(Brewmaster.id("zutat/apfel"), 0);

    private static final int DRUCK = 2;

    private final TagKey<Item> tag = TagKey.create(Registries.ITEM, Brewmaster.id("saft/" + name().toLowerCase(java.util.Locale.ROOT)));
    private final ResourceLocation zutat;
    private final int standzeit;

    Saft(final ResourceLocation zutat, final int standzeit)
    {
        this.zutat = zutat;
        this.standzeit = standzeit;
    }

    public static Optional<Saft> von(final ItemStack s)
    {
        for (final Saft x : values())
        {
            if (s.is(x.tag))
            {
                return Optional.of(x);
            }
        }
        return Optional.empty();
    }

    /** Eine Flasche ist eine Portion dieses Mosts. Gleicher Saft ergibt immer denselben Most, er laesst sich also nachfuellen. */
    public Sud most(final Zutaten z)
    {
        final Ware w = Ware.roh(zutat);
        return Kelter.presse(z, List.of(new Posten(w, Kelterrechner.UEBLICHE_MENGE)), standzeit, DRUCK, 1);
    }
}
