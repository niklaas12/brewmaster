package fantasyserver.brewmaster.kompat;

import fantasyserver.botanik.sorte.Sorten;
import fantasyserver.botanik.Botanik;
import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.client.Zeichner;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Aromen;
import fantasyserver.brewmaster.gebraeu.Brennwerte;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Kelterrechner;
import fantasyserver.brewmaster.gebraeu.Perlage;
import fantasyserver.brewmaster.gebraeu.Weinwerte;
import fantasyserver.brewmaster.geraet.GeraetBlock;
import fantasyserver.brewmaster.getraenk.BierItem;
import fantasyserver.brewmaster.geraet.Anzeige;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.botanik.sorte.Erbgut;
import fantasyserver.botanik.sorte.Gruppe;
import fantasyserver.botanik.sorte.Sorte;
import fantasyserver.botanik.zucht.PflanzeBlock;
import fantasyserver.brewmaster.zutat.Profil;
import fantasyserver.brewmaster.zutat.Roestung;
import fantasyserver.brewmaster.zutat.Ware;
import fantasyserver.brewmaster.zutat.Zutaten;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/** JEI zeigt den Weg durch die Geraete und das Profil jeder Zutat. JEI findet und laedt die Klasse selbst. */
@JeiPlugin
public class JeiAnbindung implements IModPlugin
{
    private static final RecipeType<Schritt> GERAETE = RecipeType.create(Brewmaster.MOD_ID, "geraete", Schritt.class);
    private static final RecipeType<Steckbrief> ZUTAT = RecipeType.create(Brewmaster.MOD_ID, "zutat", Steckbrief.class);
    private static final int BREITE = 150;

    /** Ein Arbeitsschritt: Zutaten, Geraet, Ergebnis. */
    private record Schritt(String name, List<List<ItemStack>> rein, ItemStack geraet, List<ItemStack> raus)
    {
    }

    private record Steckbrief(List<ItemStack> gegenstaende, Component name, Profil profil)
    {
    }

    @Override
    public ResourceLocation getPluginUid()
    {
        return Brewmaster.id("jei");
    }

    // ---------------------------------------------------------------------------------------------------- Varianten

    @Override
    public void registerItemSubtypes(final ISubtypeRegistration r)
    {
        r.registerSubtypeInterpreter(Inhalt.HEFE.get(), nach(Inhalt.HEFEPROBE, Hefeprobe::stamm));
    }

    private static <T> ISubtypeInterpreter<ItemStack> nach(final Supplier<DataComponentType<T>> komponente, final Function<T, ResourceLocation> merkmal)
    {
        return new ISubtypeInterpreter<>()
        {
            @Override
            public Object getSubtypeData(final ItemStack s, final UidContext ctx)
            {
                final T t = s.get(komponente.get());
                return t == null ? null : merkmal.apply(t);
            }

            @Override
            public String getLegacyStringSubtypeInfo(final ItemStack s, final UidContext ctx)
            {
                final Object o = getSubtypeData(s, ctx);
                return o == null ? "" : o.toString();
            }
        };
    }

    // ---------------------------------------------------------------------------------------------------- Inhalte

    @Override
    public void registerCategories(final IRecipeCategoryRegistration r)
    {
        final IGuiHelper g = r.getJeiHelpers().getGuiHelper();
        r.addRecipeCategories(new Geraete(g), new Steckbriefe(g));
    }

    @Override
    public void registerRecipeCatalysts(final IRecipeCatalystRegistration r)
    {
        for (final ItemLike i : List.<ItemLike>of(Inhalt.MALZTENNE.get(), Inhalt.DARRE.get(), Inhalt.MAISCHBOTTICH.get(), Inhalt.SUDKESSEL.get(), Inhalt.GAERBOTTICH.get(), Inhalt.REIFEFASS.get(), Inhalt.KELTER.get(), Inhalt.BRENNBLASE.get(), Inhalt.RUETTELPULT.get(), Inhalt.FANGGLAS.get()))
        {
            r.addRecipeCatalyst(new ItemStack(i), GERAETE);
        }
        r.addRecipeCatalyst(new ItemStack(Inhalt.SUDKESSEL.get()), ZUTAT);
    }

    @Override
    public void registerRecipes(final IRecipeRegistration r)
    {
        if (Minecraft.getInstance().level == null)
        {
            return;
        }
        final HolderLookup.Provider reg = Minecraft.getInstance().level.registryAccess();
        final Zutaten z = Zutaten.von(reg);
        r.addRecipes(GERAETE, schritte(reg, z));
        final List<Steckbrief> l = new ArrayList<>();
        z.sorten().forEach((id, s) -> z.profil(Sorten.sorte(id)).filter(p -> Sorten.ernte(s).isPresent()).ifPresent(p -> l.add(new Steckbrief(ernte(reg, id, s), Sorten.sortenname(id), p))));
        z.zutaten().forEach((id, x) -> {
            final List<ItemStack> g = Sorten.stapel(x.gegenstaende());
            if (!g.isEmpty())
            {
                l.add(new Steckbrief(g, Zutaten.name(id.withPrefix(Zutaten.ZUTAT)), x.profil()));
            }
        });
        r.addRecipes(ZUTAT, l);
        r.addIngredientInfo(List.of(new ItemStack(Inhalt.KESSELBLECH.get())), VanillaTypes.ITEM_STACK, Component.translatable("buch.brewmaster.11.text"));
        r.addIngredientInfo(java.util.stream.Stream.<ItemLike>of(Inhalt.PUMPE.get(), Inhalt.ROHR.get(), Inhalt.VENTIL.get(), Inhalt.WELLE.get(), Inhalt.GETRIEBE.get(), Inhalt.WASSERRAD.get(),
                Inhalt.STIRLINGMOTOR.get()).map(ItemStack::new).toList(), VanillaTypes.ITEM_STACK, Component.translatable("buch.brewmaster.12.text"));
        r.addIngredientInfo(List.of(new ItemStack(Inhalt.KELTER.get())), VanillaTypes.ITEM_STACK, Component.translatable("buch.brewmaster.13.text"));
        r.addIngredientInfo(List.of(new ItemStack(Inhalt.RUETTELPULT.get())), VanillaTypes.ITEM_STACK, Component.translatable("buch.brewmaster.17.text"));
        r.addIngredientInfo(List.of(new ItemStack(Inhalt.BRENNBLASE.get())), VanillaTypes.ITEM_STACK, Component.translatable("buch.brewmaster.18.text"));
    }

    private static List<ItemStack> ernte(final HolderLookup.Provider reg, final ResourceLocation id, final Sorte s)
    {
        final List<ItemStack> l = new ArrayList<>(List.of(PflanzeBlock.ernte(reg, Erbgut.standard(id), 1)));
        l.addAll(Sorten.stapel(s.gegenstaende()));
        // Der Ernte-Gegenstand steht oft auch unter den Gegenstaenden der Sorte
        final List<ItemStack> einmal = new ArrayList<>();
        l.stream().filter(i -> !i.isEmpty() && einmal.stream().noneMatch(e -> ItemStack.isSameItemSameComponents(e, i))).forEach(einmal::add);
        return einmal;
    }

    private static List<ItemStack> gruppe(final HolderLookup.Provider reg, final Zutaten z, final Gruppe g)
    {
        final List<ItemStack> l = new ArrayList<>();
        z.sorten().forEach((id, s) -> {
            if (s.gruppe() == g)
            {
                l.addAll(ernte(reg, id, s));
            }
        });
        return l;
    }

    private static ItemStack malz(final ItemLike art, final int klasse, final Optional<Roestung> roestung)
    {
        final ItemStack s = new ItemStack(art);
        s.set(Inhalt.WARE.get(), new Ware(Sorten.sorte(Botanik.id("gerste")), klasse, Optional.empty(), 240, roestung));
        return s;
    }

    private static List<Schritt> schritte(final HolderLookup.Provider reg, final Zutaten z)
    {
        final List<ItemStack> korn = gruppe(reg, z, Gruppe.GETREIDE);
        final List<ItemStack> malz = new ArrayList<>();
        for (final int grad : new int[]{80, 105, 135, 160, 200})
        {
            malz.add(malz(Inhalt.MALZ.get(), 1, Optional.of(new Roestung(grad, 300, false))));
        }
        final List<ItemStack> hefen = new ArrayList<>();
        Register.alle(reg, Register.HEFE).forEach((id, h) -> hefen.add(Hefen.stack(new Hefeprobe(id, 1), 1)));
        final List<ItemStack> wuerzung = new ArrayList<>(gruppe(reg, z, Gruppe.HOPFEN));
        wuerzung.addAll(gruppe(reg, z, Gruppe.KRAUT));
        final ItemStack kanne = new ItemStack(Inhalt.SUDKANNE.get());
        final ItemStack bier = new ItemStack(Inhalt.BIER.get());
        bier.set(Inhalt.GEBRAEU.get(), new Gebraeu("bier", Aromen.von(Aroma.MALZIG, 100), 5, 12, 20, 60, Optional.empty(), Optional.empty(), Optional.empty(), "", "", 0, 0));
        final List<ItemStack> wasser = List.of(new ItemStack(Items.WATER_BUCKET));
        final List<ItemStack> krug = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("brewery", "beer_mug")).map(i -> List.of(new ItemStack(i))).orElse(List.of());
        final List<ItemStack> obst = new ArrayList<>();
        z.sorten().forEach((id, s) -> {
            if (z.profil(Sorten.sorte(id)).filter(Kelterrechner::pressbar).isPresent())
            {
                obst.addAll(ernte(reg, id, s));
            }
        });
        z.zutaten().forEach((id, x) -> {
            if (Kelterrechner.pressbar(x.profil()))
            {
                obst.addAll(Sorten.stapel(x.gegenstaende()));
            }
        });
        final List<ItemStack> honig = new ArrayList<>();
        z.zutaten().forEach((id, x) -> {
            if (x.profil().gruppe().equals("honig"))
            {
                honig.addAll(Sorten.stapel(x.gegenstaende()));
            }
        });
        final ItemStack wein = BierItem.mit(new Gebraeu("wein", Aromen.von(Aroma.FRUCHTIG, 100), 12, 8, 20, 60, Optional.empty(), Optional.empty(), Optional.empty(), "", "", 0, 0,
                new Weinwerte(80, 0.5F, 0)));
        final ItemStack sekt = BierItem.mit(new Gebraeu("wein", Aromen.von(Aroma.FRUCHTIG, 100), 13, 5, 10, 70, Optional.empty(), Optional.of(Brewmaster.id("sekt")), Optional.empty(), "", "", 0, 0,
                new Weinwerte(0, 0.3F, 0, new Perlage(6, 100, 10, Optional.empty()))));
        final ItemStack schnaps = BierItem.mit(new Gebraeu("schnaps", Aromen.von(Aroma.MALZIG, 100), 42, 24, 0, 70, Optional.empty(), Optional.of(Brewmaster.id("whisky")), Optional.empty(), "", "", 0, 12,
                new Weinwerte(0, 0, 0), new Brennwerte(Getraenkeart.BIER, 2, false)));
        final List<ItemStack> flasche = BuiltInRegistries.ITEM.getOptional(GeraetBlock.FLASCHE).map(i -> List.of(new ItemStack(i))).orElse(List.of());
        return List.of(
                new Schritt("malztenne", List.of(korn, wasser), new ItemStack(Inhalt.MALZTENNE.get()), List.of(malz(Inhalt.GRUENMALZ.get(), 1, Optional.empty()))),
                new Schritt("darre", List.of(List.of(malz(Inhalt.GRUENMALZ.get(), 1, Optional.empty())), List.of(new ItemStack(Items.COAL), new ItemStack(Items.OAK_LOG))), new ItemStack(Inhalt.DARRE.get()), malz),
                new Schritt("maischbottich", List.of(malz, wasser, List.of(kanne)), new ItemStack(Inhalt.MAISCHBOTTICH.get()), List.of(kanne)),
                new Schritt("sudkessel", List.of(List.of(kanne), wuerzung), new ItemStack(Inhalt.SUDKESSEL.get()), List.of(kanne)),
                new Schritt("fangglas", List.of(List.of(kanne)), new ItemStack(Inhalt.FANGGLAS.get()), hefen),
                new Schritt("gaerbottich", List.of(List.of(kanne), hefen), new ItemStack(Inhalt.GAERBOTTICH.get()), List.of(kanne)),
                new Schritt("reifefass", List.of(List.of(kanne), krug), new ItemStack(Inhalt.REIFEFASS.get()), List.of(bier)),
                new Schritt("kelter", List.of(obst, List.of(kanne)), new ItemStack(Inhalt.KELTER.get()), List.of(kanne)),
                new Schritt("wein", List.of(List.of(kanne), flasche), new ItemStack(Inhalt.REIFEFASS.get()), List.of(wein)),
                new Schritt("met", List.of(honig, wasser, List.of(kanne)), new ItemStack(Inhalt.MAISCHBOTTICH.get()), List.of(kanne)),
                new Schritt("ruettelpult", List.of(List.of(wein), List.of(new ItemStack(Items.SUGAR)), hefen), new ItemStack(Inhalt.RUETTELPULT.get()), List.of(sekt)),
                new Schritt("brennblase", List.of(List.of(kanne), wasser, wuerzung), new ItemStack(Inhalt.BRENNBLASE.get()), List.of(kanne)),
                new Schritt("schnaps", List.of(List.of(kanne), List.of(new ItemStack(Inhalt.SCHNAPSFLASCHE.get()))), new ItemStack(Inhalt.REIFEFASS.get()), List.of(schnaps)));
    }

    // ---------------------------------------------------------------------------------------------------- Seiten

    private abstract static class Seite<T> implements IRecipeCategory<T>
    {
        private final RecipeType<T> art;
        private final IDrawable bild;
        private final int hoehe;

        Seite(final RecipeType<T> art, final IGuiHelper g, final ItemLike bild, final int hoehe)
        {
            this.art = art;
            this.bild = g.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(bild));
            this.hoehe = hoehe;
        }

        @Override
        public RecipeType<T> getRecipeType()
        {
            return art;
        }

        @Override
        public Component getTitle()
        {
            return Component.translatable("jei.brewmaster." + art.getUid().getPath());
        }

        @Override
        public IDrawable getIcon()
        {
            return bild;
        }

        @Override
        public int getWidth()
        {
            return BREITE;
        }

        @Override
        public int getHeight()
        {
            return hoehe;
        }

        static int text(final GuiGraphics g, final Component c, final int x, final int y, final int breite)
        {
            int h = y;
            for (final FormattedCharSequence z : Zeichner.umbruch(c, breite, 0.8F))
            {
                Zeichner.text(g, z, x, h, 0.8F, Zeichner.TINTE);
                h += 9;
            }
            return h;
        }
    }

    private static final class Geraete extends Seite<Schritt>
    {
        Geraete(final IGuiHelper g)
        {
            super(GERAETE, g, Inhalt.SUDKESSEL.get(), 64);
        }

        @Override
        public void setRecipe(final IRecipeLayoutBuilder b, final Schritt s, final IFocusGroup f)
        {
            for (int i = 0; i < s.rein().size(); i++)
            {
                b.addInputSlot(2 + i * 20, 3).setStandardSlotBackground().addItemStacks(s.rein().get(i));
            }
            b.addSlot(RecipeIngredientRole.CATALYST, 83, 3).addItemStack(s.geraet());
            b.addOutputSlot(126, 3).setOutputSlotBackground().addItemStacks(s.raus());
        }

        @Override
        public void draw(final Schritt s, final IRecipeSlotsView v, final GuiGraphics g, final double mx, final double my)
        {
            Zeichner.mittig(g, Component.literal("\u2192"), 73, 8, 12, 1, Zeichner.TINTE);
            Zeichner.mittig(g, Component.literal("\u2192"), 111, 8, 12, 1, Zeichner.TINTE);
            text(g, Component.translatable("jei.brewmaster.schritt." + s.name()), 2, 28, BREITE - 4);
        }
    }

    private static final class Steckbriefe extends Seite<Steckbrief>
    {
        Steckbriefe(final IGuiHelper g)
        {
            super(ZUTAT, g, fantasyserver.botanik.inhalt.Inhalt.ERNTEN.get("hallertauer").get(), 58);
        }

        @Override
        public void setRecipe(final IRecipeLayoutBuilder b, final Steckbrief s, final IFocusGroup f)
        {
            b.addInputSlot(2, 3).setStandardSlotBackground().addItemStacks(s.gegenstaende());
        }

        @Override
        public void draw(final Steckbrief s, final IRecipeSlotsView v, final GuiGraphics g, final double mx, final double my)
        {
            Zeichner.passend(g, s.name(), 26, 7, BREITE - 28, 1, Zeichner.TINTE);
            int y = text(g, Component.literal(Anzeige.aromen(s.profil().aromen().prozent(), 4).getString()), 2, 25, BREITE - 4);
            final List<String> werte = new ArrayList<>();
            for (final Map.Entry<String, Float> e : List.of(Map.entry("bitterkraft", s.profil().bitterkraft()), Map.entry("zucker", s.profil().zucker()), Map.entry("staerke", s.profil().staerke())))
            {
                if (e.getValue() > 0)
                {
                    werte.add(Component.translatable("jei.brewmaster." + e.getKey(), Anzeige.zahl(e.getValue())).getString());
                }
            }
            if (!werte.isEmpty())
            {
                text(g, Component.literal(String.join(", ", werte)), 2, y, BREITE - 4);
            }
        }
    }
}
