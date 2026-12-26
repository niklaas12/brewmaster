package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Aromen;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Kelterrechner;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.gebraeu.Weinwerte;
import fantasyserver.brewmaster.geraet.Gaerbottich;
import fantasyserver.brewmaster.geraet.GeraetBlock;
import fantasyserver.brewmaster.geraet.Kelter;
import fantasyserver.brewmaster.geraet.Reifefass;
import fantasyserver.brewmaster.geraet.Saft;
import fantasyserver.brewmaster.geraet.SudkanneItem;
import fantasyserver.brewmaster.getraenk.BierBlock;
import fantasyserver.brewmaster.getraenk.BierItem;
import fantasyserver.brewmaster.getraenk.Etikett;
import fantasyserver.brewmaster.getraenk.Trunk;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.botanik.klima.Klima;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;

import static fantasyserver.brewmaster.test.TestHilfe.gleich;
import static fantasyserver.brewmaster.test.TestHilfe.klick;
import static fantasyserver.brewmaster.test.TestHilfe.platz;
import static fantasyserver.brewmaster.test.TestHilfe.pruefe;
import static fantasyserver.brewmaster.test.TestHilfe.spieler;
import static fantasyserver.brewmaster.test.TestHilfe.stelle;
import static fantasyserver.brewmaster.test.TestHilfe.weg;

/** Kelter, Saft, Weinflasche und was ein Wein bewirkt. */
@GameTestHolder(Brewmaster.MOD_ID)
@PrefixGameTestTemplate(false)
public class WeinTests
{
    private static final String TEMPLATE = "leer";

    private static Item vinery(final String name)
    {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("vinery", name)).orElseThrow(() -> new IllegalStateException("Vinery kennt " + name + " nicht"));
    }

    private static int zaehle(final ServerPlayer s, final Item i)
    {
        return s.getInventory().countItem(i);
    }

    /** Vom Traubenstock bis zur getrunkenen Flasche, bedient wie im Spiel. */
    @GameTest(template = TEMPLATE)
    public static void vonDerTraubeZurFlasche(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 170);
        final ServerPlayer s = spieler(h, p);
        Klima.erzwinge("fruehling");

        final Kelter kelter = stelle(h, p, Inhalt.KELTER.get());
        gleich("obst", kelter.hindernis(), "Hindernis der leeren Kelter");
        pruefe(kelter.lager().isItemValid(0, new ItemStack(vinery("red_grape"))) && kelter.lager().isItemValid(0, new ItemStack(Items.APPLE)) && kelter.lager().isItemValid(0, new ItemStack(Items.SWEET_BERRIES)),
                "Obst passt nicht hinein");
        pruefe(!kelter.lager().isItemValid(0, new ItemStack(Items.SUGAR)) && !kelter.lager().isItemValid(0, new ItemStack(Items.WHEAT)) && !kelter.lager().isItemValid(0, new ItemStack(Items.HONEY_BOTTLE)),
                "Zucker, Korn oder Honig laesst sich pressen");
        kelter.lager().setStackInSlot(0, new ItemStack(vinery("red_grape"), 24));
        kelter.stelle(0, 600);
        kelter.stelle(1, 3);
        final Sud vorschau = kelter.vorschau();
        pruefe(kelter.starte(s) && kelter.laeuft(), "Kelter startet nicht: " + kelter.hindernis());
        gleich(vorschau, kelter.sud(), "Vorschau und Ergebnis");
        kelter.fertig();
        pruefe(kelter.abgabebereit() && kelter.sud().art() == Getraenkeart.WEIN && kelter.sud().extrakt() > 18, "Most: " + kelter.sud());
        klick(s, p, new ItemStack(Inhalt.SUDKANNE.get()));
        ItemStack voll = s.getMainHandItem().copy();
        pruefe(SudkanneItem.voll(voll) && kelter.sud() == null, "Most nicht in der Kanne");

        final Gaerbottich gaer = stelle(h, p, Inhalt.GAERBOTTICH.get());
        klick(s, p, voll);
        gaer.lager().setStackInSlot(0, Hefen.stack(new Hefeprobe(Brewmaster.id("weinhefe"), 2), 1));
        final float vorher = gaer.sud().abzug();
        pruefe(gaer.starte(s), "Gaerbottich startet nicht: " + gaer.hindernis());
        pruefe(gaer.sud().abzug() < vorher + 8, "Ungekochter Most wird bestraft: " + vorher + " -> " + gaer.sud().abzug());
        gaer.fertig();
        klick(s, p, new ItemStack(Inhalt.SUDKANNE.get()));
        voll = s.getMainHandItem().copy();

        final Reifefass fass = stelle(h, p, Inhalt.REIFEFASS.get());
        klick(s, p, voll);
        final Gebraeu frisch = fass.probe();
        fass.altere(fass.hoehepunkt());
        pruefe(fass.hoehepunkt() >= 3 && fass.probe().guete() > frisch.guete() + 5, "Reife bessert nicht: " + frisch.guete() + " -> " + fass.probe().guete());
        // Das falsche Gefaess: nichts passiert, nichts geht verloren
        klick(s, p, new ItemStack(BuiltInRegistries.ITEM.get(GeraetBlock.KRUG)));
        pruefe(fass.portionen() == 8 && !s.getMainHandItem().has(Inhalt.GEBRAEU.get()), "Wein im Bierkrug");
        klick(s, p, new ItemStack(vinery("wine_bottle")));
        final ItemStack wein = s.getMainHandItem().copy();
        pruefe(wein.is(Inhalt.FLASCHE.get()) && fass.portionen() == 7, "Kein Wein gezapft: " + wein);
        final Gebraeu g = wein.get(Inhalt.GEBRAEU.get());
        gleich("wein", g.art(), "Art");
        gleich("rot", Weinwerte.farbe(g.typ(), g.wein().rot()), "Farbe");
        gleich(Optional.of(Brewmaster.id("rotwein")), g.stil(), "Stil");
        pruefe(g.guete() >= 55 && g.alkohol() > 9, "Wein: " + g);
        pruefe(Etikett.zeilen(g, h.getLevel().registryAccess()).size() >= 5, "Etikett zu kurz");
        klick(s, p, new ItemStack(Inhalt.REZEPTKARTE.get()));
        final Rezept r = Wissen.von(s).rezepte().getFirst();
        pruefe(r.gekeltert() && r.standzeit() == 600 && r.druck() == 3 && r.schuettung().getFirst().menge() == 24, "Rezept: " + r);
        final Kelter neu = stelle(h, p, Inhalt.KELTER.get());
        neu.uebernimm(r);
        pruefe(neu.regler(0) == 600 && neu.regler(1) == 3, "Rezeptkarte stellt die Kelter nicht ein");

        final ItemStack leer = wein.finishUsingItem(h.getLevel(), s);
        gleich(GeraetBlock.FLASCHE, BuiltInRegistries.ITEM.getKey(leer.getItem()), "Leere Flasche");
        final List<MobEffectInstance> w = Trunk.wirkungen(h.getLevel().registryAccess(), g);
        pruefe(!w.isEmpty() && w.stream().allMatch(e -> s.hasEffect(e.getEffect())), "Wirkung fehlt: " + w);
        Klima.erzwinge(null);
        weg(h, s);
        h.succeed();
    }

    /** Jedes Aroma wirkt in jeder Flasche, nie staerker als beim Bier, und nie mit einer Kaelte wie frosty_armor. */
    @GameTest(template = TEMPLATE)
    public static void jedesAromaWirkt(final GameTestHelper h)
    {
        for (final Getraenkeart art : Getraenkeart.values())
        {
            for (final Aroma a : Aroma.values())
            {
                final Gebraeu g = new Gebraeu(art.getSerializedName(), Aromen.von(a, 100), 5, 12, 20, 95, Optional.empty(), Optional.empty(), Optional.empty(), "", "", 0, 0);
                final List<MobEffectInstance> w = Trunk.wirkungen(h.getLevel().registryAccess(), g);
                gleich(1, w.size(), art + " " + a + ": Wirkungen");
                pruefe(w.getFirst().getAmplifier() <= (art == Getraenkeart.BIER || a == Aroma.MALZIG ? 2 : 1), art + " " + a + " ist zu stark");
            }
        }
        h.succeed();
    }

    /** Saft aus Vinery: eine Flasche je Portion, leere Flaschen zurueck, verschiedene Saefte mischen sich nicht. */
    @GameTest(template = TEMPLATE)
    public static void saftImGaerbottich(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 170);
        final ServerPlayer s = spieler(h, p);
        for (final String n : List.of("red_grapejuice", "white_grapejuice", "red_taiga_grapejuice", "white_taiga_grapejuice", "red_savanna_grapejuice", "white_savanna_grapejuice", "red_jungle_grapejuice",
                "white_jungle_grapejuice", "apple_juice"))
        {
            pruefe(Saft.von(new ItemStack(vinery(n))).isPresent(), "Kein Saft: " + n);
        }
        final Gaerbottich g = stelle(h, p, Inhalt.GAERBOTTICH.get());
        klick(s, p, new ItemStack(vinery("red_grapejuice"), 3));
        gleich(1, g.portionen(), "Portionen nach einer Flasche");
        gleich(2, s.getMainHandItem().getCount(), "Saft in der Hand");
        gleich(1, zaehle(s, vinery("wine_bottle")), "Leere Flaschen");
        s.setShiftKeyDown(true);
        klick(s, p, new ItemStack(vinery("red_jungle_grapejuice"), 16));
        gleich(8, g.portionen(), "Geduckt wird aufgefuellt");
        gleich(9, s.getMainHandItem().getCount(), "Uebriger Saft");
        gleich(8, zaehle(s, vinery("wine_bottle")), "Leere Flaschen");
        klick(s, p, new ItemStack(vinery("white_grapejuice"), 1));
        gleich(8, g.portionen(), "Anderer Saft darf nicht dazu");
        gleich(1, s.getMainHandItem().getCount(), "Anderer Saft bleibt in der Hand");
        s.setShiftKeyDown(false);
        pruefe(g.sud().art() == Getraenkeart.WEIN && g.sud().herkunft().rot() > 40 && g.sud().extrakt() > 15, "Most aus Saft: " + g.sud());
        final Sud weiss = Saft.WEISS.most(g.zutaten());
        gleich("weiss", Weinwerte.farbe(weiss.art(), weiss.herkunft().rot()), "Weisser Saft");
        gleich(Getraenkeart.OBSTWEIN, Saft.APFEL.most(g.zutaten()).art(), "Apfelsaft");
        weg(h, s);
        h.succeed();
    }

    /** Flaschen lassen sich abstellen und in ein Weinregal von Vinery legen, jede behaelt ihren Wein. */
    @GameTest(template = TEMPLATE)
    public static void flaschenAbstellen(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 170);
        final ServerPlayer s = spieler(h, p);
        final Gebraeu g = Meisterbiere.weine().get("rotwein").braue(TestHilfe.daten(h));
        final ItemStack wein = BierItem.mit(g);
        s.setShiftKeyDown(true);
        klick(s, p.below(), wein.copyWithCount(3));
        s.setShiftKeyDown(false);
        pruefe(h.getLevel().getBlockState(p).is(Inhalt.WEINFLASCHE.get()), "Flasche steht nicht: " + h.getLevel().getBlockState(p));
        klick(s, p, wein.copyWithCount(2));
        gleich(2, h.getLevel().getBlockState(p).getValue(BierBlock.KRUEGE), "Flaschen");
        klick(s, p, new ItemStack(Inhalt.BIER.get()));
        // Ein Bierkrug kommt nicht dazu. Der Klick holt wie mit jedem anderen Gegenstand eine Flasche zurueck
        gleich(1, h.getLevel().getBlockState(p).getValue(BierBlock.KRUEGE), "Bierkrug zwischen den Flaschen");
        gleich(1, zaehle(s, Inhalt.FLASCHE.get()), "Zurueckgeholte Flasche");
        final List<ItemStack> beute = Block.getDrops(h.getLevel().getBlockState(p), h.getLevel(), p, h.getLevel().getBlockEntity(p));
        pruefe(beute.size() == 1 && ItemStack.isSameItemSameComponents(beute.getFirst(), wein), "Beute: " + beute);

        final Block regal = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("vinery", "oak_wine_rack_small"));
        h.getLevel().setBlock(p, regal.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH), 3);
        final ItemStack hand = wein.copyWithCount(2);
        s.setItemInHand(InteractionHand.MAIN_HAND, hand);
        s.gameMode.useItemOn(s, s.level(), hand, InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(p.getX() + 0.5, p.getY() + 0.2, p.getZ() + 1), Direction.SOUTH, p, false));
        gleich(1, s.getMainHandItem().getCount(), "Flasche liegt nicht im Weinregal");
        weg(h, s);
        h.succeed();
    }

    /** Aus dem Maischbottich mit denselben Trauben wird auch Wein, aber ein duenner. Die Kelter lohnt sich. */
    @GameTest(template = TEMPLATE)
    public static void kelterLohntSich(final GameTestHelper h)
    {
        final Mischung.Daten d = TestHilfe.daten(h);
        final Mischung gekeltert = Meisterbiere.weine().get("rotwein");
        final Mischung gemaischt = gekeltert.kopie();
        gemaischt.druck = 0;
        final Gebraeu a = gekeltert.braue(d);
        final Gebraeu b = gemaischt.braue(d);
        pruefe(b.typ() == Getraenkeart.WEIN && a.guete() > b.guete() + 15 && a.alkohol() > b.alkohol() + 3, "Gekeltert " + a.guete() + ", gemaischt " + b.guete());
        pruefe(Kelterrechner.UEBLICHE_MENGE == 24 && Math.abs(a.alkohol() - 12) < 1, "24 Trauben ergeben nicht etwa 12 %: " + a.alkohol());
        pruefe(Register.alle(h.getLevel().registryAccess(), Register.HEFE).containsKey(Brewmaster.id("sekthefe")), "Sekthefe fehlt");
        h.succeed();
    }
}
