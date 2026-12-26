package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Oeffnet fuer die Sichtpruefung die JEI-Seiten des Mods. Wird nur von JEI geladen. */
@JeiPlugin
public class SichtJei implements IModPlugin
{
    private static IJeiRuntime laufzeit;

    @Override
    public ResourceLocation getPluginUid()
    {
        return Brewmaster.id("sicht");
    }

    @Override
    public void onRuntimeAvailable(final IJeiRuntime r)
    {
        laufzeit = r;
    }

    static void zeige(final String art)
    {
        if (art.equals("wein"))
        {
            letzte(laufzeit.getRecipeManager().createRecipeCategoryLookup().get().filter(c -> c.getRecipeType().getUid().equals(Brewmaster.id("geraete"))).findFirst().orElseThrow());
            return;
        }
        final RecipeType<?> t = laufzeit.getRecipeManager().createRecipeCategoryLookup().get().map(c -> c.getRecipeType())
                .filter(x -> x.getUid().equals(Brewmaster.id(art)) || x.getUid().equals(fantasyserver.botanik.Botanik.id(art))).findFirst().orElseThrow();
        laufzeit.getRecipesGui().showTypes(List.of(t));
    }

    /** Zeigt nur die letzten Schritte: Keltern und Wein. */
    private static <T> void letzte(final mezz.jei.api.recipe.category.IRecipeCategory<T> k)
    {
        final List<T> l = laufzeit.getRecipeManager().createRecipeLookup(k.getRecipeType()).get().toList();
        laufzeit.getRecipesGui().showRecipes(k, l.subList(Math.max(0, l.size() - 3), l.size()), List.of());
    }
}
