package fantasyserver.brewmaster.test;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import fantasyserver.botanik.Botanik;
import fantasyserver.botanik.sorte.Erbgut;
import fantasyserver.botanik.sorte.Gruppe;
import fantasyserver.botanik.sorte.Guete;
import fantasyserver.botanik.sorte.Lese;
import fantasyserver.botanik.sorte.Sorten;
import fantasyserver.botanik.zucht.PflanzeBlock;
import fantasyserver.botanik.zucht.SorteEntdeckt;
import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Aromen;
import fantasyserver.brewmaster.gebraeu.Braurechner;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Kelterrechner;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.geraet.Saft;
import fantasyserver.brewmaster.getraenk.BierItem;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.brewmaster.zutat.Ware;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static fantasyserver.brewmaster.test.TestHilfe.gleich;
import static fantasyserver.brewmaster.test.TestHilfe.platz;
import static fantasyserver.brewmaster.test.TestHilfe.pruefe;
import static fantasyserver.brewmaster.test.TestHilfe.spieler;
import static fantasyserver.brewmaster.test.TestHilfe.weg;

/** Die Naht zu Botanik: Was dort waechst, ist hier Ware, und was vor dem Umzug gebraut wurde, bleibt, was es war. */
@GameTestHolder(Brewmaster.MOD_ID)
@PrefixGameTestTemplate(false)
public class BotanikTests
{
    private static final String TEMPLATE = "leer";
    private static final ResourceLocation CHORUS = Brewmaster.id("zutat/chorus");

    /** Jede Ernte ist im Geraet genau ihre Sorte, in ihrer Klasse und Lese. */
    @GameTest(template = TEMPLATE)
    public static void ernteIstWare(final GameTestHelper h)
    {
        final var reg = h.getLevel().registryAccess();
        final Zutaten z = Zutaten.von(reg);
        gleich(58, z.sorten().size(), "Sorten");
        z.sorten().forEach((id, s) -> {
            final ResourceLocation key = Sorten.sorte(id);
            pruefe(z.profil(key).filter(p -> p.gruppe().equals(s.gruppe().getSerializedName())).isPresent(), "Kein Brauprofil: " + id);
            if (Sorten.ernte(s).isEmpty())
            {
                return;
            }
            gleich(Optional.of(Ware.roh(key)), z.ware(PflanzeBlock.ernte(reg, Erbgut.standard(id), 1)), "Einfache Ernte");
            final ItemStack gut = PflanzeBlock.ernte(reg, new Erbgut(id, Optional.of(CHORUS), 10, 10, 10, 10), Lese.SPAETLESE, 1);
            gleich(Optional.of(new Ware(key, 3, Optional.of(CHORUS), 0, Optional.empty(), Lese.SPAETLESE)), z.ware(gut), "Beste Ernte");
            gleich(Optional.of("chorus"), z.verarbeitet(z.ware(gut).orElseThrow()).profil().eigenheit(), "Eigenheit des Einschlags bei " + id);
        });
        pruefe(z.ware(PflanzeBlock.saat(Erbgut.standard(Botanik.id("roggen")), 1)).isEmpty(), "Saatgut laesst sich verbrauen");
        // Gute Ware, die keine Sorte ist
        final ItemStack moehre = new Guete(2, Optional.empty(), Lese.NORMAL).an(new ItemStack(Items.CARROT));
        gleich(Optional.of(new Ware(Brewmaster.id("zutat/karotte"), 2, Optional.empty(), 0, Optional.empty())), z.ware(moehre), "Gute Karotte");
        h.succeed();
    }

    /** Pflanzen der Zutaten geben im Zuchtrahmen weiter ihren Einschlag, unter dem Schluessel der Zutat. */
    @GameTest(template = TEMPLATE)
    public static void fremdpflanzen(final GameTestHelper h)
    {
        final var reg = h.getLevel().registryAccess();
        gleich(Optional.of(CHORUS), Sorten.von(reg).pflanze(Blocks.CHORUS_PLANT.defaultBlockState()), "Chorus");
        gleich(Optional.of(Brewmaster.id("zutat/kartoffel")), Sorten.von(reg).pflanze(Blocks.POTATOES.defaultBlockState()), "Kartoffel");
        final var fremde = Register.alle(reg, fantasyserver.botanik.inhalt.Register.FREMDPFLANZE);
        pruefe(fremde.size() > 20, "Nur " + fremde.size() + " Fremdpflanzen");
        fremde.keySet().forEach(k -> pruefe(Zutaten.von(reg).profil(k).isPresent(), k + " ist keine Zutat"));
        h.succeed();
    }

    private static <T> T lies(final Codec<T> c, final String json)
    {
        final JsonElement e = JsonParser.parseString(json);
        return c.parse(JsonOps.INSTANCE, e).getOrThrow();
    }

    /** So standen Getraenke, Malz und Wissen bis 0.4 in der Welt. */
    @GameTest(template = TEMPLATE)
    public static void alteGetraenke(final GameTestHelper h)
    {
        final String alt = "{\"art\":\"bier\",\"aromen\":{\"malzig\":60.0,\"fruchtig\":40.0},\"alkohol\":5.0,\"guete\":72,\"auffaellig\":\"brewmaster:sorte/himbeere\"}";
        final Gebraeu g = lies(Gebraeu.CODEC, alt);
        final Gebraeu neu = new Gebraeu("bier", Aromen.LEER.plus(Aroma.MALZIG, 60).plus(Aroma.FRUCHTIG, 40), 5, 8, 0, 72, Optional.empty(), Optional.empty(), Optional.of(Sorten.sorte(Botanik.id("himbeere"))), "", "", 0, 0);
        gleich(neu, g, "Altes Bier");
        gleich(BierItem.mit(neu).getHoverName(), BierItem.mit(g).getHoverName(), "Name des alten Biers");
        pruefe(BierItem.mit(g).getHoverName().toString().contains("sorte.botanik.himbeere"), "Das alte Bier heisst nicht mehr nach seiner Zutat: " + BierItem.mit(g).getHoverName());
        final Posten malz = lies(Posten.CODEC, "{\"ware\":{\"quelle\":\"brewmaster:sorte/gerste\",\"klasse\":2,\"keim\":240,\"einschlag\":\"brewmaster:sorte/riesling\"},\"menge\":16}");
        gleich(new Posten(new Ware(Sorten.sorte(Botanik.id("gerste")), 2, Optional.of(Sorten.sorte(Botanik.id("riesling"))), 240, Optional.empty()), 16), malz, "Altes Malz");
        final Posten honig = lies(Posten.CODEC, "{\"ware\":{\"quelle\":\"brewmaster:zutat/honig\",\"einschlag\":\"brewmaster:zutat/chorus\"},\"menge\":3}");
        gleich(Brewmaster.id("zutat/honig"), honig.ware().quelle(), "Zutaten bleiben beim Braumeister");
        gleich(Optional.of(CHORUS), honig.ware().einschlag(), "Einschlag einer Zutat");
        final Wissen w = lies(Wissen.CODEC, "{\"sorten\":[\"brewmaster:riesling\",\"botanik:gerste\"],\"hefen\":[\"brewmaster:weinhefe\"],\"zutaten\":[\"brewmaster:sorte/hafer\",\"brewmaster:zutat/honig\"]}");
        gleich(List.of(Botanik.id("riesling"), Botanik.id("gerste")), w.sorten(), "Bekannte Sorten");
        gleich(List.of(Brewmaster.id("weinhefe")), w.hefen(), "Bekannte Hefen");
        gleich(List.of(Sorten.sorte(Botanik.id("hafer")), Brewmaster.id("zutat/honig")), w.zutaten(), "Bekannte Zutaten");
        h.succeed();
    }

    /** Zuchtrahmen und Wildpflanzen aus alten Welten und Kisten sind jetzt die von Botanik. */
    @GameTest(template = TEMPLATE)
    public static void alteBloecke(final GameTestHelper h)
    {
        final var reg = h.getLevel().registryAccess();
        for (final String n : List.of("zuchtrahmen", "wild_hirse", "wild_holunder"))
        {
            final CompoundTag b = new CompoundTag();
            b.putString("Name", "brewmaster:" + n);
            final BlockState s = NbtUtils.readBlockState(reg.lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK), b);
            gleich(Botanik.id(n), BuiltInRegistries.BLOCK.getKey(s.getBlock()), "Block");
            final CompoundTag i = new CompoundTag();
            i.putString("id", "brewmaster:" + n);
            i.putInt("count", 5);
            final Item item = ItemStack.parse(reg, i).orElseThrow().getItem();
            gleich(Botanik.id(n), BuiltInRegistries.ITEM.getKey(item), "Gegenstand");
        }
        h.succeed();
    }

    /** Welche Sorten jemand kennt, weiss das Herbarium. Das Braubuch zeigt sie, und altes Wissen zieht um. */
    @GameTest(template = TEMPLATE)
    public static void sortenImBraubuch(final GameTestHelper h)
    {
        final ServerPlayer s = spieler(h, platz(h, 210).east(8));
        NeoForge.EVENT_BUS.post(new SorteEntdeckt(s, Botanik.id("riesling")));
        s.setData(Inhalt.WISSEN.get(), new Wissen(List.of(Botanik.id("roggen")), List.of(Brewmaster.id("weinhefe")), List.of(), List.of(), List.of()));
        Wissen.zieheUm(s);
        gleich(List.of(), Wissen.von(s).sorten(), "Altes Wissen ist umgezogen");
        gleich(List.of(Brewmaster.id("weinhefe")), Wissen.von(s).hefen(), "Hefen bleiben");
        // Gezuechtete Karotten sind keine Sorte und gehoeren nicht ins Braubuch
        NeoForge.EVENT_BUS.post(new SorteEntdeckt(s, Botanik.id("karotte")));
        gleich(List.of(Botanik.id("riesling"), Botanik.id("roggen")), Wissen.fuerBuch(s).sorten().stream().sorted().toList(), "Sorten im Braubuch");
        h.getLevel().getServer().getCommands().performPrefixedCommand(s.createCommandSourceStack().withPermission(2), "brewmaster hefe weinhefe 3");
        gleich(1, s.getInventory().countItem(Inhalt.HEFE.get()), "Weinhefe");
        weg(h, s);
        h.succeed();
    }

    /** Saefte aus Vinery geben Most aus Trauben von Botanik. */
    @GameTest(template = TEMPLATE)
    public static void saftHatEinProfil(final GameTestHelper h)
    {
        final Zutaten z = Zutaten.von(h.getLevel().registryAccess());
        for (final Saft s : Saft.values())
        {
            pruefe(s.most(z).extrakt() > 3, s + " ist kaum mehr als Wasser: " + s.most(z).extrakt());
        }
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void wareSpeichern(final GameTestHelper h)
    {
        for (final Lese lese : Lese.values())
        {
            final Ware w = new Ware(Sorten.sorte(Botanik.id("riesling")), 2, Optional.empty(), 0, Optional.empty(), lese);
            gleich(w, Ware.CODEC.parse(JsonOps.INSTANCE, Ware.CODEC.encodeStart(JsonOps.INSTANCE, w).getOrThrow()).getOrThrow(), "Gespeichert");
            final io.netty.buffer.ByteBuf b = io.netty.buffer.Unpooled.buffer();
            Ware.STREAM_CODEC.encode(b, w);
            gleich(w, Ware.STREAM_CODEC.decode(b), "Uebertragen");
        }
        h.succeed();
    }

    /** Alle Kennungen fremder Mods in Zutaten und Hefen gibt es, soweit der Mod geladen ist. */
    @GameTest(template = TEMPLATE)
    public static void fremdeKennungen(final GameTestHelper h)
    {
        final var reg = h.getLevel().registryAccess();
        final Set<String> fehlt = new java.util.TreeSet<>();
        Register.alle(reg, Register.ZUTAT).values().forEach(z -> z.gegenstaende().forEach(g -> kennung(BuiltInRegistries.ITEM, g, fehlt)));
        Register.alle(reg, fantasyserver.botanik.inhalt.Register.FREMDPFLANZE).values().forEach(f -> f.pflanzen().forEach(b -> kennung(BuiltInRegistries.BLOCK, b, fehlt)));
        Register.alle(reg, Register.HEFE).values().forEach(x -> x.gegenstand().ifPresent(g -> kennung(BuiltInRegistries.ITEM, g, fehlt)));
        pruefe(fehlt.isEmpty(), "Unbekannt: " + fehlt);
        h.succeed();
    }

    private static void kennung(final net.minecraft.core.Registry<?> r, final String id, final Set<String> fehlt)
    {
        if (!id.startsWith("#") && !id.contains("["))
        {
            final ResourceLocation k = ResourceLocation.parse(id);
            if (net.neoforged.fml.ModList.get().isLoaded(k.getNamespace()) && !r.containsKey(k))
            {
                fehlt.add(id);
            }
        }
    }

    /** Die Lese aendert Zucker und Namen, macht einen Wein aber nicht von selbst besser. */
    @GameTest(template = TEMPLATE)
    public static void leseImGlas(final GameTestHelper h)
    {
        final Mischung.Daten d = TestHilfe.daten(h);
        final Zutaten z = Zutaten.von(h.getLevel().registryAccess());
        Register.alle(h.getLevel().registryAccess(), Register.SORTE).forEach((id, s) -> {
            if (s.gruppe() != Gruppe.TRAUBE)
            {
                return;
            }
            float vorher = 0;
            for (final Lese lese : Lese.values())
            {
                final Ware w = new Ware(Sorten.sorte(id), 2, Optional.empty(), 0, Optional.empty(), lese);
                gleich(Mischung.verarbeitet(d, w).profil(), z.verarbeitet(w).profil(), "Profil im Spiel und im Test");
                final Sud most = Kelterrechner.presse(List.of(new Braurechner.Schuettung(z.verarbeitet(w), 2, 24)), 300, 2);
                pruefe(most.extrakt() > vorher + 1, id + " " + lese + " ist nicht suesser: " + most.extrakt());
                vorher = most.extrakt();
            }
        });
        final String[] sorten = {"muskateller", "riesling", "spaetburgunder", "dornfelder", "traminer", "mitternachtsrebe"};
        for (final String s : sorten)
        {
            final Gebraeu normal = Mischung.sortenwein(s, Lese.NORMAL, 24).braue(d);
            final Gebraeu spaet = Mischung.sortenwein(s, Lese.SPAETLESE, 24).braue(d);
            final Gebraeu eis = Mischung.sortenwein(s, Lese.EISWEIN, 24).braue(d);
            gleich(Optional.of(Brewmaster.id(s)), normal.stil(), "Stil");
            gleich(Optional.of(Brewmaster.id(s + "_spaetlese")), spaet.stil(), "Stil");
            gleich(Optional.of(Brewmaster.id(s + "_eiswein")), eis.stil(), "Stil");
            gleich("suess", eis.wein().suesse(), s + "-Eiswein");
            pruefe(spaet.alkohol() > normal.alkohol(), s + "-Spaetlese ist nicht staerker");
            pruefe(Math.max(spaet.guete(), eis.guete()) <= normal.guete() + 6, s + ": normal " + normal.guete() + ", spaet " + spaet.guete() + ", Eis " + eis.guete());
        }
        // Trauben von Vinery bekommen den allgemeinen Namen
        gleich(Optional.of(Brewmaster.id("eiswein")), Mischung.sortenwein("weisse_traube", Lese.EISWEIN, 24).braue(d).stil(), "Stil");
        // Ein paar spaete Trauben unter vielen anderen machen noch keine Spaetlese
        gleich(Optional.of(Brewmaster.id("riesling")), Mischung.sortenwein("riesling", Lese.NORMAL, 18).mit(new Ware(Mischung.id("sorte/riesling"), 2, Optional.empty(), 0, Optional.empty(), Lese.SPAETLESE), 6)
                .braue(d).stil(), "Gemischte Lese");
        h.succeed();
    }
}
