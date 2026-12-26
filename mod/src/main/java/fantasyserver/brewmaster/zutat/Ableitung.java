package fantasyserver.brewmaster.zutat;

import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Aromen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.Optional;

/**
 * Profil fuer alles Essbare ohne eigene Datendatei, abgeleitet aus Naehrwert und Tags. So laesst sich auch mit Zutaten brauen, die der Mod
 * nicht kennt. Gleiche Items ergeben immer das gleiche Profil.
 */
public final class Ableitung
{
    private Ableitung()
    {
    }

    public static Optional<Profil> profil(final Item item)
    {
        final ItemStack stack = new ItemStack(item);
        final FoodProperties essen = stack.get(DataComponents.FOOD);
        final boolean pflanze = tag(stack, "c:crops") || tag(stack, "c:seeds") || tag(stack, "c:flours") || tag(stack, "c:mushrooms");
        final boolean blume = stack.is(ItemTags.FLOWERS);
        if (essen == null && !pflanze && !blume)
        {
            return Optional.empty();
        }
        final float wert = essen == null ? 1 : Math.max(1, essen.nutrition());
        if (blume)
        {
            return Optional.of(new Profil("kraut", mitNote(item, Aromen.von(Aroma.BLUMIG, 1.4)), 0, 0, 0, 4, 0.8F, 0, 1, Optional.empty()));
        }
        if (tag(stack, "c:foods/berry") || tag(stack, "c:foods/fruit") || tag(stack, "c:fruits") || tag(stack, "c:berries"))
        {
            return Optional.of(new Profil("frucht", mitNote(item, Aromen.von(Aroma.FRUCHTIG, 1.4).plus(Aroma.SAUER, 0.3)), Math.min(1, wert * 0.12F), 0, 0, 8, 0.6F, 0, 0.5F,
                    Optional.empty()));
        }
        if (tag(stack, "c:foods/candy") || tag(stack, "c:foods/cookie") || tag(stack, "c:foods/pie") || tag(stack, "c:foods/cake") || tag(stack, "c:foods/dessert"))
        {
            return Optional.of(new Profil("suess", mitNote(item, Aromen.von(Aroma.SUESS, 1.4)), Math.min(1, wert * 0.12F), 0.2F, 0, 10, 0.2F, 0, 1.5F, Optional.empty()));
        }
        if (tag(stack, "c:foods/raw_meat") || tag(stack, "c:foods/cooked_meat") || tag(stack, "c:foods/raw_fish") || tag(stack, "c:foods/cooked_fish")
                || tag(stack, "minecraft:meat") || tag(stack, "minecraft:fishes"))
        {
            // Fleisch im Bier: erlaubt, aber kein Genuss
            return Optional.of(new Profil("wild", mitNote(item, Aromen.von(Aroma.WUERZIG, 1).plus(Aroma.RAUCHIG, 0.4)), 0, 0, 0, 14, 0.1F, 0.4F, 7, Optional.empty()));
        }
        if (tag(stack, "c:foods/vegetable") || tag(stack, "c:crops") || tag(stack, "c:mushrooms"))
        {
            return Optional.of(new Profil("gemuese", mitNote(item, Aromen.von(Aroma.WUERZIG, 0.5).plus(Aroma.MALZIG, 0.4)), 0.1F, Math.min(0.7F, wert * 0.12F), 0, 6, 0.3F, 0.3F,
                    1.5F, Optional.empty()));
        }
        if (tag(stack, "c:foods/bread") || tag(stack, "c:flours") || tag(stack, "c:seeds"))
        {
            return Optional.of(new Profil("getreide", mitNote(item, Aromen.von(Aroma.MALZIG, 0.8)), 0, Math.min(0.9F, wert * 0.15F), 0, 6, 0.1F, 0, 1, Optional.empty()));
        }
        return Optional.of(new Profil("wild", mitNote(item, Aromen.von(Aroma.WUERZIG, 0.5)), 0.1F, Math.min(0.6F, wert * 0.08F), 0, 8, 0.3F, 0.2F, 3, Optional.empty()));
    }

    /** Eine schwache zweite Note, die vom Namen des Items abhaengt. So schmeckt nicht jede unbekannte Frucht gleich. */
    private static Aromen mitNote(final Item item, final Aromen a)
    {
        final ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        final Aroma[] alle = {Aroma.SUESS, Aroma.FRUCHTIG, Aroma.BLUMIG, Aroma.WUERZIG, Aroma.SAUER, Aroma.MALZIG};
        return a.plus(alle[Math.floorMod(id.toString().hashCode(), alle.length)], 0.4);
    }

    static boolean tag(final ItemStack stack, final String id)
    {
        return stack.is(TagKey.create(Registries.ITEM, ResourceLocation.parse(id)));
    }
}
