package fantasyserver.brewmaster.befehl;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Aromen;
import fantasyserver.brewmaster.gebraeu.Brennwerte;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Weinwerte;
import fantasyserver.brewmaster.getraenk.BierItem;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.geraet.Reifefass;
import fantasyserver.brewmaster.geraet.Ruettelpult;
import fantasyserver.brewmaster.geraet.Anzeige;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.botanik.klima.Klima;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Befehl /brewmaster zum Testen und fuer Betreiber. */
public final class BrewmasterBefehl
{
    private BrewmasterBefehl()
    {
    }

    public static void register(final CommandDispatcher<CommandSourceStack> d)
    {
        final LiteralArgumentBuilder<CommandSourceStack> b = Commands.literal("brewmaster").requires(q -> q.hasPermission(2));
        b.then(Commands.literal("hefe").then(Commands.argument("stamm", ResourceLocationArgument.id()).suggests(aus(Register.HEFE))
                .executes(c -> hefe(c, 1))
                .then(Commands.argument("generation", IntegerArgumentType.integer(0, 20)).executes(c -> hefe(c, IntegerArgumentType.getInteger(c, "generation"))))));
        for (final Getraenkeart art : Getraenkeart.values())
        {
            b.then(Commands.literal(art.getSerializedName()).then(Commands.argument("aroma", StringArgumentType.word())
                    .suggests((c, s) -> SharedSuggestionProvider.suggest(Arrays.stream(Aroma.values()).map(Aroma::getSerializedName), s))
                    .then(Commands.argument("guete", IntegerArgumentType.integer(0, 100)).executes(c -> getraenk(c, art, Optional.empty()))
                            .then(Commands.argument("eigenheit", StringArgumentType.word()).executes(c -> getraenk(c, art, Optional.of(StringArgumentType.getString(c, "eigenheit"))))))));
        }
        b.then(Commands.literal("fertig").then(Commands.argument("ort", BlockPosArgument.blockPos()).executes(BrewmasterBefehl::fertig)));
        b.then(Commands.literal("reife").then(Commands.argument("ort", BlockPosArgument.blockPos()).then(Commands.argument("tage", DoubleArgumentType.doubleArg(0, 100))
                .executes(BrewmasterBefehl::reife))));
        b.then(Commands.literal("wissen").then(Commands.literal("alles").executes(c -> wissen(c, true))).then(Commands.literal("nichts").executes(c -> wissen(c, false))));
        d.register(b);
    }

    private static <T> SuggestionProvider<CommandSourceStack> aus(final ResourceKey<Registry<T>> key)
    {
        return (c, s) -> SharedSuggestionProvider.suggestResource(Register.alle(c.getSource().registryAccess(), key).keySet(), s);
    }

    private static int gib(final CommandContext<CommandSourceStack> c, final ItemStack s) throws CommandSyntaxException
    {
        c.getSource().getPlayerOrException().getInventory().placeItemBackInInventory(s);
        return 1;
    }

    private static <T> T suche(final CommandContext<CommandSourceStack> c, final ResourceKey<Registry<T>> key, final ResourceLocation id)
    {
        final Map<ResourceLocation, T> m = Register.alle(c.getSource().registryAccess(), key);
        if (!m.containsKey(id))
        {
            c.getSource().sendFailure(Component.translatable("befehl.brewmaster.unbekannt", id.toString()));
        }
        return m.get(id);
    }

    /** Ohne Namensraum ist ein Name aus diesem Mod gemeint: "weinhefe" statt "brewmaster:weinhefe". */
    private static ResourceLocation eigen(final CommandContext<CommandSourceStack> c, final String feld)
    {
        final ResourceLocation id = ResourceLocationArgument.getId(c, feld);
        return id.getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) ? Brewmaster.id(id.getPath()) : id;
    }

    private static int hefe(final CommandContext<CommandSourceStack> c, final int generation) throws CommandSyntaxException
    {
        final ResourceLocation id = eigen(c, "stamm");
        return suche(c, Register.HEFE, id) == null ? 0 : gib(c, Hefen.stack(new Hefeprobe(id, generation), 1));
    }

    private static int getraenk(final CommandContext<CommandSourceStack> c, final Getraenkeart art, final Optional<String> eigenheit) throws CommandSyntaxException
    {
        final String name = StringArgumentType.getString(c, "aroma");
        final Aroma a = Arrays.stream(Aroma.values()).filter(x -> x.getSerializedName().equals(name)).findFirst().orElse(null);
        if (a == null)
        {
            c.getSource().sendFailure(Component.translatable("befehl.brewmaster.unbekannt", name));
            return 0;
        }
        final Aroma zweites = Aroma.values()[(a.ordinal() + 1) % Aroma.values().length];
        final boolean bier = art == Getraenkeart.BIER;
        final boolean schnaps = art == Getraenkeart.SCHNAPS;
        final Gebraeu g = new Gebraeu(art.getSerializedName(), Aromen.LEER.plus(a, 60).plus(zweites, 40), bier ? 5 : schnaps ? 42 : 12, bier ? 12 : 6, 20, IntegerArgumentType.getInteger(c, "guete"), eigenheit,
                Optional.empty(), Optional.empty(), "", c.getSource().getTextName(), (int) (c.getSource().getLevel().getDayTime() / 24000), 0,
                bier ? Weinwerte.LEER : new Weinwerte(art == Getraenkeart.WEIN ? 80 : 0, schnaps ? 0 : 1, Klima.jahr(c.getSource().getLevel())),
                schnaps ? new Brennwerte(Getraenkeart.OBSTWEIN, 2, false) : Brennwerte.KEINE);
        return gib(c, BierItem.mit(g));
    }

    private static GeraetBlockEntity geraet(final CommandContext<CommandSourceStack> c) throws CommandSyntaxException
    {
        if (c.getSource().getLevel().getBlockEntity(BlockPosArgument.getLoadedBlockPos(c, "ort")) instanceof GeraetBlockEntity g)
        {
            return g;
        }
        c.getSource().sendFailure(Component.translatable("befehl.brewmaster.kein_geraet"));
        return null;
    }

    private static int fertig(final CommandContext<CommandSourceStack> c) throws CommandSyntaxException
    {
        final GeraetBlockEntity g = geraet(c);
        if (g == null || !g.laeuft())
        {
            return 0;
        }
        g.fertig();
        c.getSource().sendSuccess(() -> Component.translatable("befehl.brewmaster.fertig"), false);
        return 1;
    }

    private static int reife(final CommandContext<CommandSourceStack> c) throws CommandSyntaxException
    {
        final GeraetBlockEntity g = geraet(c);
        if (g instanceof Ruettelpult p && p.zu())
        {
            p.altere(DoubleArgumentType.getDouble(c, "tage"));
            c.getSource().sendSuccess(() -> Component.translatable("befehl.brewmaster.reife.sekt", Anzeige.zahl(p.tage())), false);
            return 1;
        }
        if (g instanceof Reifefass f && f.sud() != null)
        {
            f.altere(DoubleArgumentType.getDouble(c, "tage"));
            c.getSource().sendSuccess(() -> Component.translatable("befehl.brewmaster.reife", (int) f.tage()), false);
            return 1;
        }
        return 0;
    }

    private static int wissen(final CommandContext<CommandSourceStack> c, final boolean alles) throws CommandSyntaxException
    {
        final ServerPlayer p = c.getSource().getPlayerOrException();
        final Wissen alt = Wissen.von(p);
        if (alles)
        {
            // Die Sorten stehen im Herbarium
            fantasyserver.botanik.herbarium.Herbarium.uebernimm(p, schluessel(p, Register.SORTE));
        }
        p.setData(Inhalt.WISSEN.get(), !alles ? Wissen.LEER : new Wissen(List.of(), schluessel(p, Register.HEFE),
                Register.alle(p.registryAccess(), Register.ZUTAT).keySet().stream().map(i -> i.withPrefix(Zutaten.ZUTAT)).toList(), schluessel(p, Register.STIL), alt.rezepte()));
        return 1;
    }

    private static <T> List<ResourceLocation> schluessel(final ServerPlayer p, final ResourceKey<Registry<T>> key)
    {
        return List.copyOf(Register.alle(p.registryAccess(), key).keySet());
    }
}
