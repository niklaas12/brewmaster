package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.geraet.Brennblase;
import fantasyserver.brewmaster.geraet.Reifefass;
import fantasyserver.brewmaster.geraet.SudkanneItem;
import fantasyserver.brewmaster.getraenk.BierBlock;
import fantasyserver.brewmaster.getraenk.BierItem;
import fantasyserver.brewmaster.getraenk.Etikett;
import fantasyserver.brewmaster.getraenk.Trunk;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

import static fantasyserver.brewmaster.test.TestHilfe.daten;
import static fantasyserver.brewmaster.test.TestHilfe.gleich;
import static fantasyserver.brewmaster.test.TestHilfe.klick;
import static fantasyserver.brewmaster.test.TestHilfe.platz;
import static fantasyserver.brewmaster.test.TestHilfe.pruefe;
import static fantasyserver.brewmaster.test.TestHilfe.spieler;
import static fantasyserver.brewmaster.test.TestHilfe.stelle;
import static fantasyserver.brewmaster.test.TestHilfe.weg;

/** Brennblase, Schnapsflasche und was ein Schnaps bewirkt. */
@GameTestHolder(Brewmaster.MOD_ID)
@PrefixGameTestTemplate(false)
public class SchnapsTests
{
    private static final String TEMPLATE = "leer";

    private static Brennblase blase(final GameTestHelper h, final BlockPos p, final Sud s, final int zahl)
    {
        h.getLevel().setBlock(p.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        final Brennblase b = stelle(h, p, Inhalt.BRENNBLASE.get());
        b.fuelle(s, zahl, "Test");
        b.fuelleWasser();
        return b;
    }

    /** Vom fertigen Wein bis zum getrunkenen Weinbrand, bedient wie im Spiel. */
    @GameTest(template = TEMPLATE)
    public static void vomWeinZumWeinbrand(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 240);
        final ServerPlayer s = spieler(h, p);
        final Sud wein = Meisterbiere.weine().get("weisswein").vergoren(daten(h));
        final Brennblase b = stelle(h, p, Inhalt.BRENNBLASE.get());
        gleich("vergorenes", b.hindernis(), "Leere Brennblase");
        final ItemStack kanne = new ItemStack(Inhalt.SUDKANNE.get());
        final Reifefass vorher = stelle(h, p.east(2), Inhalt.REIFEFASS.get());
        vorher.fuelle(wein, 8, "Test");
        b.fuelle(wein, 8, "Test");
        gleich("kuehlwasser", b.hindernis(), "Ohne Wasser");
        klick(s, p, new ItemStack(Items.WATER_BUCKET));
        gleich("waerme", b.hindernis(), "Ohne Feuer");
        h.getLevel().setBlock(p.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        b.stelle(Brennblase.DURCHGAENGE, 2);
        b.stelle(Brennblase.FEUER, 2);
        b.stelle(Brennblase.VORLAUF, 4);
        b.stelle(Brennblase.NACHLAUF, 12);
        final Sud vorschau = b.vorschau();
        final int wasser = b.wasser();
        pruefe(b.starte(s) && b.laeuft() && !b.abgabebereit(), "Startet nicht: " + b.hindernis());
        gleich(vorschau, b.sud(), "Vorschau und Ergebnis");
        gleich(4, b.portionen(), "Portionen");
        gleich(wasser - 1, b.wasser(), "Kuehlwasser");
        b.fertig();
        gleich("gebrannt", b.hindernis(), "Noch einmal brennen");
        klick(s, p, kanne);
        final ItemStack voll = s.getMainHandItem().copy();
        pruefe(SudkanneItem.voll(voll) && b.sud() == null, "Schnaps nicht in der Kanne");

        final Reifefass fass = stelle(h, p, Inhalt.REIFEFASS.get());
        klick(s, p, voll);
        gleich(4, fass.portionen(), "Im Fass");
        fass.lager().setStackInSlot(0, new ItemStack(Items.OAK_LOG));
        fass.starte(s);
        final Gebraeu frisch = fass.probe();
        fass.altere(fass.hoehepunkt());
        pruefe(fass.probe().guete() > frisch.guete(), "Reife bessert nicht: " + frisch.guete() + " -> " + fass.probe().guete());
        klick(s, p, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(fantasyserver.brewmaster.geraet.GeraetBlock.FLASCHE)));
        gleich(4, fass.portionen(), "Schnaps in der Weinflasche");
        klick(s, p, new ItemStack(Inhalt.SCHNAPSFLASCHE.get()));
        final ItemStack schnaps = s.getMainHandItem().copy();
        pruefe(schnaps.is(Inhalt.SCHNAPS.get()) && fass.portionen() == 3, "Kein Schnaps gezapft: " + schnaps);
        final Gebraeu g = schnaps.get(Inhalt.GEBRAEU.get());
        gleich("weinbrand", g.stil().map(ResourceLocation::getPath).orElse("-"), "Stil");
        gleich(Getraenkeart.SCHNAPS, g.typ(), "Art");
        pruefe(Etikett.zeilen(g, h.getLevel().registryAccess()).size() >= 4, "Etikett zu kurz");
        klick(s, p, new ItemStack(Inhalt.REZEPTKARTE.get()));
        final Rezept r = Wissen.von(s).rezepte().getFirst();
        pruefe(r.brand().durchgaenge() == 2 && r.brand().nachlauf() == 12, "Rezept: " + r.brand());
        final Brennblase neu = stelle(h, p, Inhalt.BRENNBLASE.get());
        neu.uebernimm(r);
        gleich(12, neu.regler(Brennblase.NACHLAUF), "Rezeptkarte stellt die Brennblase nicht ein");

        final ItemStack leer = schnaps.finishUsingItem(h.getLevel(), s);
        pruefe(leer.is(Inhalt.SCHNAPSFLASCHE.get()), "Leere Flasche: " + leer);
        final List<MobEffectInstance> w = Trunk.wirkungen(h.getLevel().registryAccess(), g);
        pruefe(!w.isEmpty() && w.stream().allMatch(e -> s.hasEffect(e.getEffect())), "Wirkung fehlt: " + w);
        pruefe(!s.hasEffect(MobEffects.CONFUSION), "Kater trotz Vorlauf");
        weg(h, s);
        h.succeed();
    }

    /** Ohne Vorlauf wird einem schlecht, mit Magenputzer verschwindet Gift. */
    @GameTest(template = TEMPLATE)
    public static void katerUndMagenputzer(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 250);
        final ServerPlayer s = spieler(h, p);
        final Mischung roh = Meisterbiere.braende().get("korn").kopie();
        roh.brand = new fantasyserver.brewmaster.gebraeu.Brand(2, 2, 0, 5, List.of());
        Trunk.trinke(s, roh.braue(daten(h)));
        pruefe(s.hasEffect(MobEffects.CONFUSION), "Kein Kater ohne Vorlauf");
        s.removeAllEffects();
        s.addEffect(new MobEffectInstance(MobEffects.POISON, 600));
        Trunk.trinke(s, Meisterbiere.braende().get("magenbitter").braue(daten(h)));
        pruefe(s.hasEffect(Inhalt.MAGENPUTZER), "Magenbitter putzt nicht");
        for (int i = 0; i < 60; i++)
        {
            s.doTick();
        }
        pruefe(!s.hasEffect(MobEffects.POISON), "Das Gift ist noch da");
        weg(h, s);
        h.succeed();
    }

    /** Honig nach dem Brennen macht aus Honigbrand einen Baerenfang. */
    @GameTest(template = TEMPLATE)
    public static void likoerImFass(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 260);
        final Reifefass fass = stelle(h, p, Inhalt.REIFEFASS.get());
        fass.fuelle(Meisterbiere.braende().get("honigbrand").gebrannt(daten(h)), 8, "Test");
        final Gebraeu trocken = fass.probe();
        gleich("honigbrand", trocken.stil().orElseThrow().getPath(), "Stil vorher");
        fass.lager().setStackInSlot(1, new ItemStack(Items.HONEY_BOTTLE, 5));
        pruefe(fass.starte(null), "Honig geht nicht ins Fass");
        fass.altere(2);
        final Gebraeu suess = fass.probe();
        gleich("honiglikoer", suess.stil().orElseThrow().getPath(), "Stil nachher");
        pruefe(suess.alkohol() < trocken.alkohol(), "Suesse verduennt nicht");
        h.succeed();
    }

    /** Was sich nicht brennen laesst. Und gemischt wird nichts. */
    @GameTest(template = TEMPLATE)
    public static void hindernisse(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 270);
        final Sud wein = Meisterbiere.weine().get("weisswein").vergoren(daten(h));
        final Brennblase b = blase(h, p, wein, 1);
        gleich("zu_wenig", b.hindernis(), "Eine Portion");
        b.leere();
        b.fuelle(wein, 7, "Test");
        pruefe(b.starte(null), "Sieben Portionen: " + b.hindernis());
        gleich(3, b.portionen(), "Aus sieben Portionen");
        gleich(0, b.frei(wein), "Platz waehrend des Brennens");
        b.fertig();
        gleich(0, b.frei(wein), "Platz neben fertigem Schnaps");
        h.succeed();
    }

    /** Drei Flaschen auf einem Block, und beim Abbauen kommt alles zurueck. */
    @GameTest(template = TEMPLATE)
    public static void flaschenStehen(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 280);
        final ServerPlayer s = spieler(h, p);
        for (final String n : List.of("korn", "whisky", "gin"))
        {
            // Schleichend stellt man ab, dazustellen geht mit einem einfachen Klick
            s.setShiftKeyDown(n.equals("korn"));
            klick(s, n.equals("korn") ? p.below() : p, BierItem.mit(Meisterbiere.braende().get(n).braue(daten(h))));
        }
        final var state = h.getLevel().getBlockState(p);
        pruefe(state.is(Inhalt.SCHNAPSBLOCK.get()) && state.getValue(BierBlock.KRUEGE) == 3, "Steht nicht: " + state);
        final int zahl = net.minecraft.world.level.block.Block.getDrops(state, h.getLevel(), p, h.getLevel().getBlockEntity(p)).stream().mapToInt(ItemStack::getCount).sum();
        gleich(3, zahl, "Flaschen beim Abbauen");
        weg(h, s);
        h.succeed();
    }
}
