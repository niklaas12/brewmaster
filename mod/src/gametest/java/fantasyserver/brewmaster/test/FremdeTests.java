package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.gebraeu.Aromen;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.getraenk.Trunk;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.brewmaster.gebraeu.Aroma;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import static fantasyserver.brewmaster.test.TestHilfe.pruefe;

/**
 * Zusammenspiel mit "Wesen der Fremde". Der Mod laeuft nur in test.sh kompat mit, ohne ihn pruefen die Tests nur die eigenen Daten.
 * Seine Klassen werden ueber Reflexion angesprochen, damit der Braumeister ohne ihn baut.
 */
@GameTestHolder(Brewmaster.MOD_ID)
@PrefixGameTestTemplate(false)
public class FremdeTests
{
    private static final String TEMPLATE = "leer";
    private static final Map<String, String> ZUTATEN = Map.of("glutschleim", "fremde:kaelteschutz", "frostessenz", "fremde:hitzeschutz", "wolkenflaum", "minecraft:slow_falling",
            "bernsteinsplitter", "brewery:mining", "mondsplitter", "fremde:mondsegen", "glimmsporen", "minecraft:night_vision", "tatzelwurmschuppe", "fremde:giftfest",
            "gelbes_tuch", "fremde:gelber_rausch");

    private static boolean da()
    {
        return ModList.get().isLoaded("fremde");
    }

    private static Class<?> klasse(final String name) throws ReflectiveOperationException
    {
        return Class.forName("fantasyserver.fremde." + name);
    }

    @GameTest(template = TEMPLATE)
    public static void fremdeZutatenWirken(final GameTestHelper h)
    {
        final var reg = h.getLevel().registryAccess();
        ZUTATEN.forEach((name, wirkung) -> {
            final var z = Register.alle(reg, Register.ZUTAT).get(Brewmaster.id(name));
            pruefe(z != null && z.profil().eigenheit().isPresent(), "Zutat oder Eigenheit fehlt: " + name);
            final ResourceLocation id = ResourceLocation.parse(wirkung);
            if (!da() && id.getNamespace().equals("fremde"))
            {
                return;
            }
            for (final String art : List.of("bier", "wein", "obstwein", "met", "schnaps"))
            {
                // Die Hauptwirkung darf die Eigenheit nicht verdecken: saurer Trunk bringt keine der geprueften Wirkungen
                final Gebraeu g = new Gebraeu(art, Aromen.von(Aroma.SAUER, 60).plus(Aroma.SUESS, 40), 5, 12, 20, 40, z.profil().eigenheit(), Optional.empty(), Optional.empty(), "", "", 0, 0);
                final var l = Trunk.wirkungen(reg, g);
                pruefe(l.stream().anyMatch(e -> e.getEffect().is(id) && e.getAmplifier() == 0 && e.getDuration() <= Gebraeu.HOECHSTDAUER / 2), name + " in " + art + " ohne " + id + ": " + l);
            }
        });
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void brauereiZaehltAlsZivilisation(final GameTestHelper h) throws ReflectiveOperationException
    {
        for (final String n : List.of("brauerei", "grosse_brauerei"))
        {
            pruefe(h.getLevel().getServer().getResourceManager().getResource(Brewmaster.id("fremde/zivilisation/" + n + ".json")).isPresent(), "Datei fehlt: " + n);
        }
        if (da())
        {
            final Predicate<BlockState> zaehlt = passt();
            for (final Block b : List.of(Inhalt.MALZTENNE.get(), Inhalt.DARRE.get(), Inhalt.REIFEFASS.get(), Inhalt.RUETTELPULT.get(), Inhalt.BRENNBLASE.get(),
                    Inhalt.GROSS_SUDKESSEL.get(), Inhalt.GROSS_REIFEFASS.get()))
            {
                pruefe(zaehlt.test(b.defaultBlockState()), "Zaehlt nicht als Zivilisation: " + b);
            }
            pruefe(!zaehlt.test(fantasyserver.botanik.inhalt.Inhalt.HOPFEN.get().defaultBlockState()), "Pflanzen sollen nicht zaehlen");
        }
        h.succeed();
    }

    @SuppressWarnings("unchecked")
    private static Predicate<BlockState> passt() throws ReflectiveOperationException
    {
        return (Predicate<BlockState>) klasse("zivil.ZivilRegister").getMethod("irgendeine").invoke(null);
    }
}
