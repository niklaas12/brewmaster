package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Aromen;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.geraet.Darre;
import fantasyserver.brewmaster.geraet.Gaerbottich;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.geraet.Maischbottich;
import fantasyserver.brewmaster.geraet.Malztenne;
import fantasyserver.brewmaster.geraet.Reifefass;
import fantasyserver.brewmaster.geraet.Sudkessel;
import fantasyserver.brewmaster.geraet.SudkanneItem;
import fantasyserver.brewmaster.getraenk.Trunk;
import fantasyserver.brewmaster.hefe.FangglasBlock;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.botanik.klima.Klima;
import fantasyserver.brewmaster.zutat.Ware;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.List;
import java.util.Optional;

import static fantasyserver.brewmaster.test.TestHilfe.gleich;
import static fantasyserver.brewmaster.test.TestHilfe.klick;
import static fantasyserver.brewmaster.test.TestHilfe.platz;
import static fantasyserver.brewmaster.test.TestHilfe.pruefe;
import static fantasyserver.brewmaster.test.TestHilfe.spieler;
import static fantasyserver.brewmaster.test.TestHilfe.stelle;
import static fantasyserver.brewmaster.test.TestHilfe.weg;

/** Geraete, der ganze Weg vom Korn zum Krug und das Trinken. */
@GameTestHolder(Brewmaster.MOD_ID)
@PrefixGameTestTemplate(false)
public class BrauTests
{
    private static final String TEMPLATE = "leer";
    private static final ResourceLocation KRUG = ResourceLocation.fromNamespaceAndPath("brewery", "beer_mug");

    private static ItemStack ernte(final String sorte, final int zahl)
    {
        return TestHilfe.ernte(sorte, 5, zahl);
    }

    private static ItemStack ware(final net.minecraft.world.level.ItemLike i, final Ware w, final int zahl)
    {
        final ItemStack s = new ItemStack(i, zahl);
        s.set(Inhalt.WARE.get(), w);
        return s;
    }

    private static Holder<MobEffect> effekt(final String id)
    {
        return BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse(id)).orElseThrow();
    }

    /** Vom Korn bis zum getrunkenen Krug, bedient wie im Spiel. */
    @GameTest(template = TEMPLATE)
    public static void vomKornZumKrug(final GameTestHelper h)
    {
        final ServerLevel l = h.getLevel();
        final BlockPos p = platz(h, 80);
        final ServerPlayer s = spieler(h, p);
        Klima.erzwinge("fruehling");

        // Maelzen
        final Malztenne tenne = stelle(h, p, Inhalt.MALZTENNE.get());
        tenne.lager().setStackInSlot(0, ernte("braugerste", 32));
        gleich("wasser", tenne.hindernis(), "Hindernis ohne Wasser");
        klick(s, p, new ItemStack(Items.WATER_BUCKET));
        gleich(Items.BUCKET, s.getMainHandItem().getItem(), "Eimer nach dem Fuellen");
        pruefe(tenne.starte(s) && tenne.laeuft(), "Malztenne startet nicht");
        tenne.fertig();
        final ItemStack gruen = tenne.lager().getStackInSlot(1);
        pruefe(gruen.is(Inhalt.GRUENMALZ.get()) && gruen.getCount() == 32, "Gruenmalz: " + gruen);

        // Darren
        final Darre darre = stelle(h, p, Inhalt.DARRE.get());
        darre.lager().setStackInSlot(0, gruen);
        gleich("brennstoff", darre.hindernis(), "Hindernis ohne Kohle");
        darre.lager().setStackInSlot(1, new ItemStack(Items.COAL, 4));
        darre.stelle(0, 82);
        darre.stelle(1, 300);
        pruefe(darre.starte(s), "Darre startet nicht: " + darre.hindernis());
        darre.fertig();
        final ItemStack malz = darre.lager().getStackInSlot(2);
        pruefe(malz.is(Inhalt.MALZ.get()) && malz.getCount() == 32, "Malz: " + malz);
        gleich(82, malz.get(Inhalt.WARE.get()).roestung().orElseThrow().temperatur(), "Temperatur im Malz");
        pruefe(darre.lager().getStackInSlot(1).getCount() < 4, "Kein Brennstoff verbraucht");

        // Maischen
        l.setBlock(p.below(), Blocks.CAMPFIRE.defaultBlockState(), 3);
        final Maischbottich maische = stelle(h, p, Inhalt.MAISCHBOTTICH.get());
        maische.lager().setStackInSlot(0, malz.split(18));
        maische.stelle(0, 64);
        klick(s, p, new ItemStack(Items.WATER_BUCKET));
        pruefe(maische.starte(s), "Maischbottich startet nicht: " + maische.hindernis());
        final ItemStack kanne = new ItemStack(Inhalt.SUDKANNE.get());
        klick(s, p, kanne);
        pruefe(!SudkanneItem.voll(s.getMainHandItem()), "Wuerze vor der Zeit entnommen");
        maische.fertig();
        klick(s, p, new ItemStack(Inhalt.SUDKANNE.get()));
        ItemStack voll = s.getMainHandItem().copy();
        pruefe(SudkanneItem.voll(voll) && voll.get(Inhalt.SUD.get()).extrakt() > 10, "Wuerze: " + voll.get(Inhalt.SUD.get()));

        // Kochen: eine Gabe nach Plan, eine von Hand bei der gerade herrschenden Temperatur
        final Sudkessel kessel = stelle(h, p, Inhalt.SUDKESSEL.get());
        klick(s, p, voll);
        pruefe(kessel.sud() != null && SudkanneItem.leer(s.getMainHandItem()), "Kessel nicht gefuellt");
        kessel.lager().setStackInSlot(0, ernte("saazer", 6));
        kessel.stelle(0, 100);
        kessel.stelle(1, 240);
        pruefe(kessel.starte(s), "Kessel startet nicht: " + kessel.hindernis());
        final int warm = (int) Math.round(kessel.temperatur());
        klick(s, p, ernte("saazer", 3));
        gleich(2, kessel.gaben().size(), "Gaben");
        gleich(warm, kessel.gaben().get(1).temperatur(), "Temperatur der Zugabe von Hand");
        gleich(2, s.getMainHandItem().getCount(), "Hopfen in der Hand");
        kessel.fertig();
        pruefe(kessel.sud().phase() == Sud.GEKOCHT && kessel.sud().bitter() > 12, "Gekochte Wuerze: " + kessel.sud());
        klick(s, p, new ItemStack(Inhalt.SUDKANNE.get()));
        voll = s.getMainHandItem().copy();

        // Gaeren
        l.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 3);
        final Gaerbottich gaer = stelle(h, p, Inhalt.GAERBOTTICH.get());
        klick(s, p, voll);
        gaer.lager().setStackInSlot(0, Hefen.stack(new Hefeprobe(Brewmaster.id("obergaerig"), 2), 1));
        pruefe(gaer.starte(s), "Gaerbottich startet nicht: " + gaer.hindernis());
        pruefe(gaer.lager().getStackInSlot(0).isEmpty(), "Hefe nicht verbraucht");
        gaer.fertig();
        gleich(new Hefeprobe(Brewmaster.id("obergaerig"), 3), gaer.lager().getStackInSlot(3).get(Inhalt.HEFEPROBE.get()), "Geerntete Hefe");
        klick(s, p, new ItemStack(Inhalt.SUDKANNE.get()));
        voll = s.getMainHandItem().copy();

        // Reifen, benennen, zapfen
        final Reifefass fass = stelle(h, p, Inhalt.REIFEFASS.get());
        klick(s, p, voll);
        fass.benenne("Kellergold\n\u00A7k");
        final Gebraeu frisch = fass.probe();
        fass.altere(fass.hoehepunkt());
        pruefe(fass.probe().guete() > frisch.guete() + 5, "Reife bessert nicht: " + frisch.guete() + " -> " + fass.probe().guete());
        klick(s, p, new ItemStack(Inhalt.REZEPTKARTE.get()));
        Rezept karte = null;
        for (int i = 0; i < s.getInventory().getContainerSize(); i++)
        {
            karte = s.getInventory().getItem(i).has(Inhalt.REZEPT.get()) ? s.getInventory().getItem(i).get(Inhalt.REZEPT.get()) : karte;
        }
        pruefe(karte != null && karte.gaben().size() == 2 && karte.maischTemperatur() == 64 && karte.hefen().size() == 1, "Rezeptkarte: " + karte);
        gleich(1, Wissen.von(s).rezepte().size(), "Rezepte im Braubuch");
        klick(s, p, new ItemStack(BuiltInRegistries.ITEM.get(KRUG)));
        final ItemStack bier = s.getMainHandItem().copy();
        pruefe(bier.is(Inhalt.BIER.get()), "Kein Bier gezapft: " + bier);
        final Gebraeu g = bier.get(Inhalt.GEBRAEU.get());
        gleich("Kellergoldk", g.name(), "Gesaeuberter Name");
        gleich("test-brauer", g.braumeister(), "Braumeister");
        pruefe(g.guete() >= 60 && g.alkohol() > 3.5, "Bier: " + g);
        gleich(7, fass.portionen(), "Restliche Portionen");

        // Trinken
        final ItemStack leer = bier.finishUsingItem(l, s);
        gleich(KRUG, BuiltInRegistries.ITEM.getKey(leer.getItem()), "Leerer Krug");
        for (final MobEffectInstance e : Trunk.wirkungen(l.registryAccess(), g))
        {
            pruefe(s.hasEffect(e.getEffect()), "Wirkung fehlt: " + e);
        }
        pruefe(s.hasEffect(effekt("brewery:drunk")), "Kein Rausch");
        g.stil().ifPresent(x -> pruefe(Wissen.von(s).stile().contains(x), "Stil nicht im Braubuch"));
        for (int i = 0; i < 7; i++)
        {
            klick(s, p, new ItemStack(BuiltInRegistries.ITEM.get(KRUG)));
        }
        pruefe(fass.sud() == null, "Fass nach 8 Kruegen nicht leer");
        Klima.erzwinge(null);
        weg(h, s);
        h.succeed();
    }

    /** Speichern und Laden mitten im Vorgang, auch als Gegenstand nach dem Abbau. */
    @GameTest(template = TEMPLATE)
    public static void speichernMittendrin(final GameTestHelper h)
    {
        final ServerLevel l = h.getLevel();
        final BlockPos p = platz(h, 90);
        final Darre d = stelle(h, p, Inhalt.DARRE.get());
        d.lager().setStackInSlot(0, ware(Inhalt.GRUENMALZ.get(), Mischung.roh("sorte/gerste", 2).gekeimt(240), 20));
        d.lager().setStackInSlot(1, new ItemStack(Items.OAK_LOG, 20));
        d.stelle(0, 137);
        d.stelle(1, 450);
        pruefe(d.starte(null), "Darre startet nicht: " + d.hindernis());
        final CompoundTag t = d.saveWithoutMetadata(l.registryAccess());
        l.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        final Darre neu = stelle(h, p, Inhalt.DARRE.get());
        neu.loadWithComponents(t, l.registryAccess());
        pruefe(neu.laeuft() && neu.regler(0) == 137 && neu.regler(1) == 450, "Zustand nach dem Laden falsch");
        neu.fertig();
        final Ware w = neu.lager().getStackInSlot(2).get(Inhalt.WARE.get());
        pruefe(neu.lager().getStackInSlot(2).getCount() == 20 && w.roestung().orElseThrow().rauch(), "Rauchmalz nach dem Laden: " + w);

        // Ein gefuellter Kessel faellt samt Sud
        final Sudkessel k = stelle(h, p, Inhalt.SUDKESSEL.get());
        final ServerPlayer s = spieler(h, p);
        k.giesseEin(new Sud(Sud.WUERZE, 12, 0.7F, Aromen.von(Aroma.MALZIG, 10), 0, 8, 60, 0, 0, 0, Rezept.LEER), 8, s);
        final List<ItemStack> beute = Block.getDrops(k.getBlockState(), l, p, k);
        gleich(1, beute.size(), "Beute");
        l.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        s.setShiftKeyDown(true);
        klick(s, p.below(), beute.getFirst());
        pruefe(l.getBlockEntity(p) instanceof Sudkessel x && x.sud() != null && x.portionen() == 8, "Sud nach dem Aufstellen weg: " + l.getBlockState(p));
        weg(h, s);
        h.succeed();
    }

    /** Trichter legen nur Passendes ein und holen nur Fertiges. */
    @GameTest(template = TEMPLATE)
    public static void trichter(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 100);
        final Darre d = stelle(h, p, Inhalt.DARRE.get());
        final IItemHandler i = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, p, null);
        pruefe(i != null, "Kein Trichteranschluss");
        pruefe(ItemHandlerHelper.insertItem(i, new ItemStack(Items.COAL, 5), false).isEmpty(), "Kohle nicht angenommen");
        gleich(5, d.lager().getStackInSlot(1).getCount(), "Kohle im Brennstoffplatz");
        pruefe(ItemHandlerHelper.insertItem(i, new ItemStack(Items.COCOA_BEANS, 9), false).isEmpty(), "Kakao nicht angenommen");
        gleich(3, ItemHandlerHelper.insertItem(i, new ItemStack(Items.DIRT, 3), false).getCount(), "Erde");
        pruefe(i.extractItem(0, 9, false).isEmpty() && i.extractItem(1, 9, false).isEmpty(), "Trichter holt Zutaten heraus");
        d.stelle(0, 180);
        pruefe(d.starte(null), "Darre startet nicht: " + d.hindernis());
        d.fertig();
        final ItemStack kakao = i.extractItem(2, 64, false);
        pruefe(kakao.is(Inhalt.ROESTGUT.get()) && kakao.getCount() == 9, "Geroesteter Kakao: " + kakao);
        h.succeed();
    }

    /** Die Zeit laeuft nach Spielzeit, nicht nach geladenen Ticks. */
    @GameTest(template = TEMPLATE, timeoutTicks = 2000)
    public static void laeuftVonSelbst(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 110);
        final Malztenne[] tenne = new Malztenne[1];
        TestHilfe.sobaldGeladen(h, p, 2, () -> {
            final Malztenne t = stelle(h, p, Inhalt.MALZTENNE.get());
            t.lager().setStackInSlot(0, new ItemStack(Items.WHEAT, 8));
            t.fuelleWasser();
            t.stelle(0, 60);
            pruefe(t.starte(null), "Start: " + t.hindernis());
            // So tun, als waere der Chunk fast die ganze Zeit entladen gewesen
            final CompoundTag tag = t.saveWithoutMetadata(h.getLevel().registryAccess());
            tag.putLong("beginn", tag.getLong("beginn") - t.dauer() + 5);
            t.loadWithComponents(tag, h.getLevel().registryAccess());
            tenne[0] = t;
        }).thenWaitUntil(() -> pruefe(tenne[0].lager().getStackInSlot(1).is(Inhalt.GRUENMALZ.get()), "Noch nicht fertig")).thenSucceed();
    }

    /** Neues Bier loest das alte ab, Biere stapeln sich nicht. Fremde Wirkungen bleiben. */
    @GameTest(template = TEMPLATE)
    public static void bierLoestAb(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 120);
        final ServerPlayer s = spieler(h, p);
        s.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400));
        Trunk.trinke(s, bier(Aroma.MALZIG, Aroma.RAUCHIG, 90, Optional.empty()));
        final MobEffectInstance eins = s.getEffect(effekt("farm_and_charm:sustenance"));
        pruefe(eins != null && eins.getAmplifier() == 2, "Hauptwirkung: " + eins);
        final MobEffectInstance neben = s.getEffect(MobEffects.FIRE_RESISTANCE);
        pruefe(neben != null && neben.getAmplifier() == 0 && neben.getDuration() <= eins.getDuration() / 2 + 1, "Nebenwirkung: " + neben);
        Trunk.trinke(s, bier(Aroma.SAUER, Aroma.SUESS, 40, Optional.of("leuchten")));
        pruefe(!s.hasEffect(effekt("farm_and_charm:sustenance")) && !s.hasEffect(MobEffects.FIRE_RESISTANCE), "Altes Bier wirkt noch");
        pruefe(s.hasEffect(effekt("farm_and_charm:rested")) && !s.hasEffect(effekt("farm_and_charm:satiation")), "Schwaches Bier: falsche Wirkung");
        pruefe(s.hasEffect(MobEffects.NIGHT_VISION) && s.hasEffect(MobEffects.GLOWING), "Eigenheit fehlt");
        pruefe(s.hasEffect(MobEffects.REGENERATION), "Fremde Wirkung entfernt");
        weg(h, s);
        h.succeed();
    }

    private static Gebraeu bier(final Aroma a, final Aroma b, final int guete, final Optional<String> eigenheit)
    {
        return new Gebraeu("bier", Aromen.von(a, 60).plus(b, 40), 5, 12, 20, guete, eigenheit, Optional.empty(), Optional.empty(), "", "", 0, 0);
    }

    @GameTest(template = TEMPLATE)
    public static void alkoholMachtBetrunken(final GameTestHelper h)
    {
        gleich(0, Trunk.rausch(0.3F), "Alkoholfrei");
        gleich(1, Trunk.rausch(5), "Bier");
        gleich(2, Trunk.rausch(12), "Starkbier");
        h.succeed();
    }

    /** Das Fangglas liefert den Stamm, der zur Umgebung passt. */
    @GameTest(template = TEMPLATE)
    public static void fangglas(final GameTestHelper h)
    {
        final ServerLevel l = h.getLevel();
        final BlockPos p = platz(h, 130);
        l.setBlock(p.east(2), Blocks.LECTERN.defaultBlockState(), 2);
        pruefe(Hefen.amOrt(l, p).containsKey(Brewmaster.id("klosterhefe")), "Keine Klosterhefe am Lesepult: " + Hefen.amOrt(l, p));
        l.setBlock(p.east(2), Blocks.AIR.defaultBlockState(), 2);
        pruefe(!Hefen.amOrt(l, p).containsKey(Brewmaster.id("klosterhefe")), "Klosterhefe ohne Lesepult");
        l.setBlock(p, Inhalt.FANGGLAS.get().defaultBlockState(), 2);
        final ServerPlayer s = spieler(h, p);
        final ItemStack kanne = new ItemStack(Inhalt.SUDKANNE.get());
        SudkanneItem.fuelle(kanne, new Sud(Sud.WUERZE, 12, 0.7F, Aromen.von(Aroma.MALZIG, 10), 0, 8, 60, 0, 0, 0, Rezept.LEER), 8);
        klick(s, p, kanne);
        gleich(1, l.getBlockState(p).getValue(FangglasBlock.STAND), "Glas gefuellt");
        gleich(7, SudkanneItem.portionen(s.getMainHandItem()), "Portionen in der Kanne");
        l.setBlock(p, l.getBlockState(p).setValue(FangglasBlock.STAND, 3), 2);
        klick(s, p, ItemStack.EMPTY);
        pruefe(!Wissen.von(s).hefen().isEmpty(), "Hefe nicht im Braubuch");
        weg(h, s);
        h.succeed();
    }

    /** Abgestellte Kruege behalten ihr Bier. */
    @GameTest(template = TEMPLATE)
    public static void kruegeAbstellen(final GameTestHelper h)
    {
        final ServerLevel l = h.getLevel();
        final BlockPos p = platz(h, 140);
        final ServerPlayer s = spieler(h, p);
        final ItemStack a = new ItemStack(Inhalt.BIER.get());
        a.set(Inhalt.GEBRAEU.get(), bier(Aroma.MALZIG, Aroma.BITTER, 60, Optional.empty()));
        final ItemStack b = new ItemStack(Inhalt.BIER.get());
        b.set(Inhalt.GEBRAEU.get(), bier(Aroma.SAUER, Aroma.BITTER, 30, Optional.empty()));
        s.setShiftKeyDown(true);
        klick(s, p.below(), a.copy());
        s.setShiftKeyDown(false);
        klick(s, p, b.copy());
        final List<ItemStack> beute = Block.getDrops(l.getBlockState(p), l, p, l.getBlockEntity(p));
        pruefe(beute.size() == 2 && ItemStack.isSameItemSameComponents(a, beute.get(0)) && ItemStack.isSameItemSameComponents(b, beute.get(1)), "Kruege: " + beute);
        klick(s, p, ItemStack.EMPTY);
        klick(s, p, ItemStack.EMPTY);
        pruefe(l.getBlockState(p).isAir(), "Kruege nicht abgeraeumt");
        weg(h, s);
        h.succeed();
    }

    /** Fast alles Essbare laesst sich verbrauen, Unbrauchbares nicht. */
    @GameTest(template = TEMPLATE)
    public static void fastAllesGeht(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 150);
        final GeraetBlockEntity g = stelle(h, p, Inhalt.MAISCHBOTTICH.get());
        int essbar = 0;
        for (final var i : BuiltInRegistries.ITEM)
        {
            final ItemStack s = new ItemStack(i);
            if (s.has(net.minecraft.core.component.DataComponents.FOOD) && !(i instanceof fantasyserver.brewmaster.getraenk.BierItem))
            {
                essbar++;
                pruefe(g.zutaten().ware(s).isPresent(), "Laesst sich nicht verbrauen: " + i);
                pruefe(g.zutaten().profil(g.zutaten().ware(s).get().quelle()).orElseThrow().aromen().summe() > 0, "Ohne Aroma: " + i);
            }
        }
        pruefe(essbar > 60, "Nur " + essbar + " Lebensmittel gefunden");
        for (final var i : List.of(Items.DIRT, Items.DIAMOND, Items.STONE, Items.IRON_SWORD))
        {
            pruefe(g.zutaten().ware(new ItemStack(i)).isEmpty(), "Braut mit " + i);
        }
        h.succeed();
    }
}
