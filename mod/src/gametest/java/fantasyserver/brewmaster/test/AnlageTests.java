package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.anlage.GrossGeraetBlock;
import fantasyserver.brewmaster.anlage.Leitung;
import fantasyserver.brewmaster.anlage.PumpeBlock;
import fantasyserver.brewmaster.anlage.PumpeBlockEntity;
import fantasyserver.brewmaster.anlage.RohrBlock;
import fantasyserver.brewmaster.anlage.VentilBlock;
import fantasyserver.brewmaster.antrieb.StirlingBlock;
import fantasyserver.brewmaster.antrieb.Triebwerk;
import fantasyserver.brewmaster.antrieb.WasserradBlock;
import fantasyserver.brewmaster.antrieb.WelleBlock;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.geraet.GeraetBlock;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.geraet.GeraetMenu;
import fantasyserver.brewmaster.geraet.Reifefass;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.List;

import static fantasyserver.brewmaster.test.TestHilfe.gleich;
import static fantasyserver.brewmaster.test.TestHilfe.pruefe;
import static fantasyserver.brewmaster.test.TestHilfe.sobaldGeladen;
import static fantasyserver.brewmaster.test.TestHilfe.spieler;
import static fantasyserver.brewmaster.test.TestHilfe.stelle;
import static fantasyserver.brewmaster.test.TestHilfe.weg;

/** Grossgeraete, Pumpen, Rohre und Antrieb. */
@GameTestHolder(Brewmaster.MOD_ID)
@PrefixGameTestTemplate(false)
public class AnlageTests
{
    private static final String TEMPLATE = "leer";

    /** Freie Flaeche von 21 x 9 Bloecken um diesen Punkt. */
    static BlockPos halle(final GameTestHelper h, final int oben)
    {
        // Abseits der anderen Plaetze: Eine Halle darueber naehme ihnen den Himmel und damit die Temperatur
        // Jede Hoehe bekommt eine eigene Reihe, sonst liegen auch die Hallen benachbarter Tests uebereinander
        return halle(h, oben, (oben - 200) / 10);
    }

    /** Reihen 0 bis 11 gehoeren diesen Tests, ab 12 kommen die der {@link BedienTests}. */
    static BlockPos halle(final GameTestHelper h, final int oben, final int reihe)
    {
        final BlockPos p = h.absolutePos(BlockPos.ZERO).offset(0, oben, -200 - reihe * 24);
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-10, -1, -4), p.offset(10, 5, 4)))
        {
            h.getLevel().setBlock(q, (q.getY() < p.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        }
        return p;
    }

    private static void wuerfel(final ServerLevel l, final BlockPos kern)
    {
        for (final BlockPos q : BlockPos.betweenClosed(kern.offset(-1, 0, -1), kern.offset(1, 2, 1)))
        {
            l.setBlock(q, Inhalt.KESSELBLECH.get().defaultBlockState(), 3);
        }
    }

    private static void klickSeite(final ServerPlayer s, final BlockPos pos, final Direction seite, final ItemStack hand)
    {
        s.setItemInHand(InteractionHand.MAIN_HAND, hand);
        s.gameMode.useItemOn(s, s.level(), hand, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), seite, pos, false));
    }

    @SuppressWarnings("unchecked")
    static <T extends GeraetBlockEntity> T gross(final GameTestHelper h, final ServerPlayer s, final BlockPos kern, final Direction front, final Block einfach)
    {
        wuerfel(h.getLevel(), kern);
        klickSeite(s, kern.relative(front).above(), front, new ItemStack(einfach));
        final T g = (T) h.getLevel().getBlockEntity(kern);
        pruefe(g != null && g.gross(), "Grossgeraet nicht entstanden: " + h.getLevel().getBlockState(kern));
        return g;
    }

    private static int gefallen(final ServerLevel l, final BlockPos p, final net.minecraft.world.level.ItemLike i)
    {
        return l.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(6)).stream().map(ItemEntity::getItem).filter(s -> s.is(i.asItem())).mapToInt(ItemStack::getCount).sum();
    }

    private static Sud sud(final GameTestHelper h, final int phase)
    {
        final Sud s = Meisterbiere.alle().get("helles").vergoren(TestHilfe.daten(h));
        return new Sud(phase, 12, 0.7F, s.aromen(), 20, 11, 60, 0, phase == Sud.VERGOREN ? 5 : 0, 0, s.rezept());
    }

    /** Bauen in alle vier Richtungen, Bedienen an jeder Stelle, Abbauen ohne Verlust und ohne Gewinn. */
    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void grossgeraetBauenUndZerlegen(final GameTestHelper h)
    {
        final BlockPos p = halle(h, 200);
        sobaldGeladen(h, p, 8, () -> {
            final ServerLevel l = h.getLevel();
            final ServerPlayer s = spieler(h, p);
            wuerfel(l, p);
            l.setBlock(p.above(), Blocks.AIR.defaultBlockState(), 3);
            klickSeite(s, p.north().above(), Direction.NORTH, new ItemStack(Inhalt.REIFEFASS.get()));
            pruefe(l.getBlockState(p).is(Inhalt.KESSELBLECH.get()) && s.getMainHandItem().getCount() == 1, "Hohler Wuerfel darf nicht gelten");
            for (final Direction d : Direction.Plane.HORIZONTAL)
            {
                final GeraetBlockEntity g = gross(h, s, p, d, Inhalt.REIFEFASS.get());
                pruefe(s.getMainHandItem().isEmpty(), "Einfaches Geraet nicht verbraucht");
                gleich(64, g.fassung(), "Fassung");
                int kerne = 0;
                for (final BlockPos q : BlockPos.betweenClosed(p.offset(-1, 0, -1), p.offset(1, 2, 1)))
                {
                    final BlockState b = l.getBlockState(q);
                    pruefe(b.getBlock() instanceof GrossGeraetBlock x && x.geraet(l, q, b) == g, "Teil findet sein Geraet nicht: " + q.subtract(p));
                    kerne += l.getBlockEntity(q) == null ? 0 : 1;
                    pruefe(l.getCapability(Capabilities.ItemHandler.BLOCK, q, Direction.UP) != null, "Kein Trichteranschluss: " + q.subtract(p));
                }
                gleich(1, kerne, "Block-Entities");
                final BlockPos vorn = p.relative(d);
                pruefe(GrossGeraetBlock.stutzen(l.getBlockState(vorn), d) && !GrossGeraetBlock.stutzen(l.getBlockState(vorn.above()), d), "Stutzen vorn unten");
                g.fuelle(sud(h, Sud.VERGOREN), 64, "Test");
                g.lager().setStackInSlot(1, new ItemStack(Items.APPLE, 5));
                l.getBlockState(p.above(2)).useWithoutItem(l, s, new BlockHitResult(Vec3.atCenterOf(p.above(2)), d, p.above(2), false));
                pruefe(s.containerMenu instanceof GeraetMenu m && m.geraet() == g, "Menue oeffnet nicht ueber das Dach");
                s.closeContainer();
                // Eine Ecke herausbrechen
                s.gameMode.destroyBlock(p.offset(1, 2, 1));
                gleich(26, (int) BlockPos.betweenClosedStream(p.offset(-1, 0, -1), p.offset(1, 2, 1)).filter(q -> l.getBlockState(q).is(Inhalt.KESSELBLECH.get())).count(), "Bleche stehen noch");
                final List<ItemStack> geraete = l.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(6)).stream().map(ItemEntity::getItem).filter(i -> i.is(Inhalt.REIFEFASS.get().asItem())).toList();
                gleich(1, geraete.size(), "Einfaches Geraet faellt einmal");
                gleich(8, geraete.getFirst().getOrDefault(DataComponents.BLOCK_ENTITY_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getInt("portionen"), "Rest im Geraet");
                gleich(0, gefallen(l, p, Items.APPLE), "Aepfel stecken im Geraet, nicht daneben");
                l.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(6)).forEach(ItemEntity::discard);
            }
            weg(h, s);
        }).thenSucceed();
    }

    private static ItemStack malz(final int zahl)
    {
        final ItemStack s = new ItemStack(Inhalt.MALZ.get(), zahl);
        s.set(Inhalt.WARE.get(), Mischung.malz("gerste", 2, 82, 300));
        return s;
    }

    private static Gebraeu braue(final GameTestHelper h, final ServerPlayer s, final BlockPos p, final boolean gross)
    {
        final ServerLevel l = h.getLevel();
        final int n = gross ? 8 : 1;
        Sud sud = null;
        for (final Block b : List.<Block>of(Inhalt.MAISCHBOTTICH.get(), Inhalt.SUDKESSEL.get(), Inhalt.GAERBOTTICH.get(), Inhalt.REIFEFASS.get()))
        {
            for (final BlockPos q : BlockPos.betweenClosed(p.offset(-1, 0, -1), p.offset(1, 2, 1)))
            {
                l.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
            }
            // Feuer unter einer Ecke genuegt dem Grossgeraet
            l.setBlock(gross ? p.offset(1, -1, 1) : p.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
            final GeraetBlockEntity g = gross ? gross(h, s, p, Direction.NORTH, b) : stelle(h, p, b);
            if (sud != null)
            {
                g.fuelle(sud, 8 * n, "Test");
            }
            switch (((GeraetBlock) b).art())
            {
                case MAISCHBOTTICH ->
                {
                    for (int i = 0; i < 2 * n; i++)
                    {
                        ItemHandlerHelper.insertItem(g.anschluss(), malz(8), false);
                    }
                    g.fuelleWasser();
                }
                case SUDKESSEL ->
                {
                    g.lager().setStackInSlot(0, TestHilfe.ernte("cascade", 3, 3 * n));
                    g.lager().setStackInSlot(1, new ItemStack(Items.HONEY_BOTTLE, 2 * n));
                }
                case GAERBOTTICH ->
                {
                    g.lager().setStackInSlot(0, Hefen.stack(new Hefeprobe(Brewmaster.id("obergaerig"), 2), n));
                    g.lager().setStackInSlot(6, new ItemStack(Items.SWEET_BERRIES, 2 * n));
                }
                default -> g.lager().setStackInSlot(1, new ItemStack(Items.APPLE, n));
            }
            pruefe(g.starte(s), b + " startet nicht: " + g.hindernis());
            g.fertig();
            gleich(8 * n, g.portionen(), "Kruege in " + b);
            sud = g.sud();
            if (g instanceof Reifefass f)
            {
                f.altere(2);
                final ItemStack krug = f.zapfe(1);
                return krug.get(Inhalt.GEBRAEU.get());
            }
            if (((GeraetBlock) b).art() == fantasyserver.brewmaster.geraet.GeraetArt.GAERBOTTICH)
            {
                gleich(2 * n, g.lager().getStackInSlot(3).getCount(), "Geerntete Hefe");
            }
        }
        throw new IllegalStateException();
    }

    /** Achtfache Menge an allem ergibt im Grossgeraet genau dasselbe Bier. */
    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void grosserSudSchmecktGleich(final GameTestHelper h)
    {
        final BlockPos p = halle(h, 210);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = spieler(h, p);
            final Gebraeu klein = braue(h, s, p.west(4), false);
            final Gebraeu gross = braue(h, s, p.east(4), true);
            gleich(klein.toString(), gross.toString(), "Bier aus dem Grossgeraet");
            weg(h, s);
        }).thenSucceed();
    }

    /** Wuerze laeuft durch Rohre und Ventil in den naechsten Kessel, angetrieben vom Stirlingmotor. Kein Krug geht verloren. */
    @GameTest(template = TEMPLATE, timeoutTicks = 3000)
    public static void pumpeFoerdert(final GameTestHelper h)
    {
        final BlockPos p = halle(h, 220);
        final GeraetBlockEntity[] g = new GeraetBlockEntity[2];
        final BlockPos pumpe = p;
        final ServerLevel l = h.getLevel();
        sobaldGeladen(h, p, 12, () -> {
            final ServerPlayer s = spieler(h, p);
            g[0] = gross(h, s, p.west(5), Direction.NORTH, Inhalt.MAISCHBOTTICH.get());
            g[1] = gross(h, s, p.east(5), Direction.SOUTH, Inhalt.SUDKESSEL.get());
            weg(h, s);
            g[0].fuelle(sud(h, Sud.WUERZE), 64, "Test");
            for (final int x : new int[]{-3, -2, -1, 1, 2, 3})
            {
                l.setBlock(p.east(x), Block.updateFromNeighbourShapes((x == 2 ? Inhalt.VENTIL.get().defaultBlockState().setValue(VentilBlock.ACHSE, Direction.Axis.X) : Inhalt.ROHR.get().defaultBlockState()),
                        l, p.east(x)), 3);
            }
            l.setBlock(pumpe, Inhalt.PUMPE.get().defaultBlockState().setValue(PumpeBlock.RICHTUNG, Direction.EAST), 3);
            pruefe(l.getBlockState(p.west(3)).getValue(RohrBlock.ARME.get(Direction.WEST)) && l.getBlockState(p.east(3)).getValue(RohrBlock.ARME.get(Direction.EAST)), "Rohre haengen nicht am Stutzen");
            pruefe(l.getBlockState(p.west()).getValue(RohrBlock.ARME.get(Direction.EAST)), "Rohr haengt nicht an der Pumpe");
            gleich(1, Leitung.suche(l, pumpe, Direction.EAST).geraete().size(), "Geraete am Ausgang");
            l.setBlock(p.east(2), l.getBlockState(p.east(2)).setValue(VentilBlock.OFFEN, false), 3);
            gleich(0, Leitung.suche(l, pumpe, Direction.EAST).geraete().size(), "Geraete hinter dem geschlossenen Ventil");
            l.setBlock(p.east(2), l.getBlockState(p.east(2)).setValue(VentilBlock.OFFEN, true), 3);
            // Antrieb: Motor, Getriebe, Welle von oben
            l.setBlock(p.above(), Inhalt.WELLE.get().defaultBlockState().setValue(WelleBlock.ACHSE, Direction.Axis.Y), 3);
            l.setBlock(p.above(2), Inhalt.GETRIEBE.get().defaultBlockState(), 3);
            l.setBlock(p.above(2).south(2), Inhalt.STIRLINGMOTOR.get().defaultBlockState().setValue(StirlingBlock.RICHTUNG, Direction.NORTH), 3);
            l.setBlock(p.above(2).south(), Inhalt.WELLE.get().defaultBlockState().setValue(WelleBlock.ACHSE, Direction.Axis.Z), 3);
        }).thenIdle(45).thenExecute(() -> {
            gleich(0, g[1].portionen(), "Ohne Feuer steht die Pumpe");
            gleich("kraft", ((PumpeBlockEntity) l.getBlockEntity(pumpe)).grund(), "Grund");
            l.setBlock(p.above().south(2), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        }).thenWaitUntil(() -> {
            h.assertTrue(g[1].portionen() > 0, "Es kommt nichts an");
        }).thenExecute(() -> {
            gleich(64, g[0].portionen() + g[1].portionen(), "Kruege unterwegs verloren");
            pruefe(l.getBlockState(p.above()).getValue(Triebwerk.TEMPO) > 0, "Welle dreht sich nicht");
            gleich(Leitung.Fluss.SUD, l.getBlockState(p.east()).getValue(Leitung.FLUSS), "Rohr zeigt keinen Fluss");
            pruefe(l.getBlockState(pumpe).getValue(PumpeBlock.AN), "Pumpe zeigt keine Arbeit");
            gleich("Test", g[1].braumeister(), "Braumeister wandert mit");
        }).thenWaitUntil(() -> h.assertTrue(g[1].portionen() == 64 && g[0].sud() == null, "Noch nicht umgepumpt: " + g[0].portionen() + "/" + g[1].portionen()))
                .thenIdle(45).thenExecute(() -> {
            gleich(Leitung.Fluss.LEER, l.getBlockState(p.east()).getValue(Leitung.FLUSS), "Rohr nach dem Pumpen");
            // Ungekochte Wuerze darf nicht weiter: Der Kessel hat seinen Schritt noch nicht getan
            l.setBlock(pumpe, l.getBlockState(pumpe).setValue(PumpeBlock.RICHTUNG, Direction.WEST), 3);
        }).thenIdle(45).thenExecute(() -> {
            gleich(64, g[1].portionen(), "Unfertiger Sud bleibt");
            // Motor weg: Die Welle muss stehen bleiben
            l.setBlock(p.above(2).south(2), Blocks.AIR.defaultBlockState(), 3);
            gleich(0, l.getBlockState(p.above()).getValue(Triebwerk.TEMPO), "Welle ohne Motor");
            pruefe(((PumpeBlockEntity) l.getBlockEntity(pumpe)).kraft() == 0, "Pumpe ohne Motor");
        }).thenSucceed();
    }

    /** Die grosse Kelter presst die achtfache Menge zu demselben Most. */
    @GameTest(template = TEMPLATE, timeoutTicks = 400)
    public static void grosseKelter(final GameTestHelper h)
    {
        final BlockPos p = halle(h, 280);
        sobaldGeladen(h, p, 8, () -> {
            final ServerPlayer s = spieler(h, p);
            final fantasyserver.brewmaster.geraet.Kelter g = gross(h, s, p, Direction.NORTH, Inhalt.KELTER.get());
            for (int i = 0; i < 3; i++)
            {
                g.lager().setStackInSlot(i, new ItemStack(Items.APPLE, 64));
            }
            pruefe(g.starte(s), "Startet nicht: " + g.hindernis());
            final Sud gross = g.sud();
            g.fertig();
            pruefe(g.abgabebereit() && g.portionen() == 64, "Portionen: " + g.portionen());
            final BlockPos q = p.south(4);
            final fantasyserver.brewmaster.geraet.Kelter klein = TestHilfe.stelle(h, q, Inhalt.KELTER.get());
            klein.lager().setStackInSlot(0, new ItemStack(Items.APPLE, 24));
            klein.starte(s);
            pruefe(Math.abs(klein.sud().extrakt() - gross.extrakt()) < 0.2, "Grosse Kelter presst anders: " + gross.extrakt() + " und " + klein.sud().extrakt());
            weg(h, s);
        }).thenSucceed();
    }

    /** Wasser aus einer Quelle direkt hinter der Pumpe. Einfache Geraete nehmen keine Rohre an. */
    @GameTest(template = TEMPLATE, timeoutTicks = 3000)
    public static void pumpeFuelltWasser(final GameTestHelper h)
    {
        wasserpumpe(h, 230, Inhalt.MAISCHBOTTICH.get());
    }

    /** Dasselbe als Kuehlwasser fuer die Brennblase. */
    @GameTest(template = TEMPLATE, timeoutTicks = 3000)
    public static void pumpeFuelltKuehlwasser(final GameTestHelper h)
    {
        wasserpumpe(h, 310, Inhalt.BRENNBLASE.get());
    }

    private static void wasserpumpe(final GameTestHelper h, final int hoehe, final Block einfach)
    {
        final BlockPos p = halle(h, hoehe);
        final GeraetBlockEntity[] g = new GeraetBlockEntity[1];
        final ServerLevel l = h.getLevel();
        sobaldGeladen(h, p, 12, () -> {
            final ServerPlayer s = spieler(h, p);
            g[0] = gross(h, s, p.east(3), Direction.NORTH, einfach);
            weg(h, s);
            l.setBlock(p.east(), Inhalt.PUMPE.get().defaultBlockState().setValue(PumpeBlock.RICHTUNG, Direction.EAST), 3);
            for (final Direction d : List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST))
            {
                l.setBlock(p.relative(d), Blocks.STONE.defaultBlockState(), 3);
            }
            l.setBlock(p, Blocks.WATER.defaultBlockState(), 3);
            l.setBlock(p.east().south(), Inhalt.STIRLINGMOTOR.get().defaultBlockState().setValue(StirlingBlock.RICHTUNG, Direction.NORTH), 3);
            l.setBlock(p.east().south().below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
            for (final Direction d : Direction.values())
            {
                pruefe(!Leitung.anschluss(Inhalt.SUDKESSEL.get().defaultBlockState(), d), "Einfacher Kessel nimmt ein Rohr an");
            }
        }).thenWaitUntil(() -> h.assertTrue(g[0].wasser() == GeraetBlockEntity.WASSER_VOLL, "Wasser: " + g[0].wasser())).thenSucceed();
    }

    @GameTest(template = TEMPLATE)
    public static void wasserrad(final GameTestHelper h)
    {
        final BlockPos p = halle(h, 240).above(2);
        final ServerLevel l = h.getLevel();
        final BlockState rad = Inhalt.WASSERRAD.get().defaultBlockState().setValue(WasserradBlock.ACHSE, Direction.Axis.X);
        l.setBlock(p, rad, 3);
        l.setBlock(p.east(), Inhalt.WELLE.get().defaultBlockState().setValue(WelleBlock.ACHSE, Direction.Axis.X), 3);
        gleich(0, Inhalt.WASSERRAD.get().leistung(l, p, rad), "Kraft ohne Wasser");
        final BlockState faellt = Fluids.FLOWING_WATER.getFlowing(8, true).createLegacyBlock();
        for (int y = -1; y <= 1; y++)
        {
            l.setBlock(p.south().above(y), faellt, 2);
        }
        gleich(2, Inhalt.WASSERRAD.get().leistung(l, p, rad), "Kraft an fallendem Wasser");
        Triebwerk.aktualisiere(l, p);
        gleich(2, l.getBlockState(p.east()).getValue(Triebwerk.TEMPO), "Welle am Rad");
        for (int y = -1; y <= 1; y++)
        {
            l.setBlock(p.south().above(y), Blocks.AIR.defaultBlockState(), 2);
            l.setBlock(p.north().above(y), faellt, 2);
        }
        gleich(-2, Inhalt.WASSERRAD.get().leistung(l, p, rad), "Andere Seite, andere Richtung");
        l.setBlock(p.above(), Blocks.STONE.defaultBlockState(), 2);
        gleich(0, Inhalt.WASSERRAD.get().leistung(l, p, rad), "Kraft mit Stein im Weg");
        for (int y = -1; y <= 1; y++)
        {
            l.setBlock(p.north().above(y), Blocks.WATER.defaultBlockState(), 2);
        }
        l.setBlock(p.above(), Blocks.AIR.defaultBlockState(), 2);
        gleich(0, Inhalt.WASSERRAD.get().leistung(l, p, rad), "Stehendes Wasser");
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-1, -2, -2), p.offset(2, 2, 2)))
        {
            l.setBlock(q, Blocks.AIR.defaultBlockState(), 2);
        }
        h.succeed();
    }

    /** Fliessendes Wasser spuelt weder Rohre noch Antrieb oder Geraete weg. */
    @GameTest(template = TEMPLATE, timeoutTicks = 3000)
    public static void wasserSpueltNichtsWeg(final GameTestHelper h)
    {
        final BlockPos p = halle(h, 270);
        final ServerLevel l = h.getLevel();
        final List<Block> alle = List.of(Inhalt.ROHR.get(), Inhalt.VENTIL.get(), Inhalt.PUMPE.get(), Inhalt.WELLE.get(), Inhalt.GETRIEBE.get(), Inhalt.WASSERRAD.get(), Inhalt.STIRLINGMOTOR.get(),
                Inhalt.MALZTENNE.get(), Inhalt.DARRE.get(), Inhalt.MAISCHBOTTICH.get(), Inhalt.SUDKESSEL.get(), Inhalt.GAERBOTTICH.get(), Inhalt.REIFEFASS.get(), Inhalt.RUETTELPULT.get(), Inhalt.BRENNBLASE.get(), Inhalt.GROSS_BRENNBLASE.get(),
                Inhalt.GROSS_MAISCHBOTTICH.get(), Inhalt.GROSS_SUDKESSEL.get(), Inhalt.GROSS_GAERBOTTICH.get(), Inhalt.GROSS_REIFEFASS.get());
        for (final Block b : alle)
        {
            for (final BlockState s : b.getStateDefinition().getPossibleStates())
            {
                pruefe(s.blocksMotion(), s + " wird weggespuelt");
            }
        }
        for (int x = -4; x <= 4; x++)
        {
            l.setBlock(p.offset(x, 0, -1), Blocks.STONE.defaultBlockState(), 3);
        }
        for (int i = 0; i < 7; i++)
        {
            l.setBlock(p.offset(i - 3, 0, 1), alle.get(i).defaultBlockState(), 3);
        }
        sobaldGeladen(h, p, 6, () -> l.setBlock(p, Blocks.WATER.defaultBlockState(), 3)).thenIdle(60).thenExecute(() -> {
            pruefe(!l.getFluidState(p.east(2)).isEmpty(), "Wasser fliesst nicht");
            for (int i = 0; i < 7; i++)
            {
                pruefe(l.getBlockState(p.offset(i - 3, 0, 1)).is(alle.get(i)), alle.get(i) + " ist weggespuelt");
            }
            halle(h, 270);
        }).thenSucceed();
    }

    /** Zwei Pumpen teilen sich die Kraft. */
    @GameTest(template = TEMPLATE)
    public static void kraftTeiltSichAuf(final GameTestHelper h)
    {
        final BlockPos p = halle(h, 250);
        final ServerLevel l = h.getLevel();
        l.setBlock(p.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        l.setBlock(p, Inhalt.STIRLINGMOTOR.get().defaultBlockState().setValue(StirlingBlock.RICHTUNG, Direction.EAST), 3);
        l.setBlock(p.east(), Inhalt.GETRIEBE.get().defaultBlockState(), 3);
        final BlockPos a = p.east().above();
        final BlockPos b = p.east(2);
        l.setBlock(a, Inhalt.PUMPE.get().defaultBlockState().setValue(PumpeBlock.RICHTUNG, Direction.EAST), 3);
        gleich(3F, ((PumpeBlockEntity) l.getBlockEntity(a)).kraft(), "Kraft fuer eine Pumpe");
        l.setBlock(b, Inhalt.PUMPE.get().defaultBlockState().setValue(PumpeBlock.RICHTUNG, Direction.NORTH), 3);
        gleich(1.5F, ((PumpeBlockEntity) l.getBlockEntity(a)).kraft(), "Kraft fuer zwei Pumpen");
        gleich(1.5F, ((PumpeBlockEntity) l.getBlockEntity(b)).kraft(), "Kraft der zweiten Pumpe");
        l.setBlock(b, Blocks.AIR.defaultBlockState(), 3);
        gleich(3F, ((PumpeBlockEntity) l.getBlockEntity(a)).kraft(), "Kraft nach dem Abbau");
        h.succeed();
    }

    /** Eine Welle treibt eine Reihe von Pulten: Sie ruetteln von selbst, auch fuer Tage, in denen niemand da war. */
    @GameTest(template = TEMPLATE, timeoutTicks = 3000)
    public static void pultMitWelle(final GameTestHelper h)
    {
        final BlockPos p = halle(h, 290);
        final ServerLevel l = h.getLevel();
        final fantasyserver.brewmaster.gebraeu.Gebraeu wein = Meisterbiere.weine().get("weisswein").braue(TestHilfe.daten(h));
        final fantasyserver.brewmaster.geraet.Ruettelpult[] r = new fantasyserver.brewmaster.geraet.Ruettelpult[2];
        for (int i = 0; i < 2; i++)
        {
            r[i] = stelle(h, p.east(2 + i), Inhalt.RUETTELPULT.get());
            r[i].lager().setStackInSlot(0, fantasyserver.brewmaster.getraenk.BierItem.mit(wein));
            r[i].lager().setStackInSlot(fantasyserver.brewmaster.geraet.Ruettelpult.ZUCKER, new ItemStack(net.minecraft.world.item.Items.SUGAR));
            r[i].lager().setStackInSlot(fantasyserver.brewmaster.geraet.Ruettelpult.HEFE, Hefen.stack(new Hefeprobe(Brewmaster.id("sekthefe"), 1), 1));
            pruefe(r[i].starte(null), "startet nicht: " + r[i].hindernis());
            r[i].fertig();
        }
        pruefe(!r[0].angetrieben(), "Angetrieben ohne Motor");
        l.setBlock(p.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        l.setBlock(p, Inhalt.STIRLINGMOTOR.get().defaultBlockState().setValue(StirlingBlock.RICHTUNG, Direction.EAST), 3);
        l.setBlock(p.east(), Inhalt.WELLE.get().defaultBlockState().setValue(WelleBlock.ACHSE, Direction.Axis.X), 3);
        pruefe(r[0].angetrieben() && r[1].angetrieben(), "Die Drehung kommt nicht bei beiden an");
        for (int i = 0; i < 2; i++)
        {
            r[i].altere(i == 0 ? 0 : 9);
        }
        // Ohne geladene Umgebung tickt das Pult nicht
        sobaldGeladen(h, p, 6, () -> {
        }).thenIdle(25).thenExecute(() -> {
            gleich(1, r[0].geruettelt(), "Am ersten Tag");
            gleich(4, r[1].geruettelt(), "Nach neun Tagen");
            l.setBlock(p.east(), Blocks.AIR.defaultBlockState(), 3);
            pruefe(!r[0].angetrieben() && !r[1].angetrieben(), "Dreht sich ohne Welle");
            // Quer zur Achse greift keine Welle
            l.setBlock(p.east(2).north(), Inhalt.WELLE.get().defaultBlockState().setValue(WelleBlock.ACHSE, Direction.Axis.Z), 3);
            pruefe(!Inhalt.RUETTELPULT.get().greift(l.getBlockState(p.east(2)), Direction.NORTH), "Welle greift vorn an");
            halle(h, 290);
        }).thenSucceed();
    }

    /** Gross gebrannt schmeckt wie klein gebrannt, der Korb braucht das Achtfache. Eine Pumpe bringt den Schnaps ins grosse Fass. */
    @GameTest(template = TEMPLATE, timeoutTicks = 3000)
    public static void grosseBrennblase(final GameTestHelper h)
    {
        final BlockPos p = halle(h, 300);
        final GeraetBlockEntity[] g = new GeraetBlockEntity[2];
        final ServerLevel l = h.getLevel();
        sobaldGeladen(h, p, 12, () -> {
            final ServerPlayer s = spieler(h, p);
            final BlockPos kern = p.west(3);
            for (final BlockPos q : BlockPos.betweenClosed(kern.offset(-1, -1, -1), kern.offset(1, -1, 1)))
            {
                l.setBlock(q, Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
            }
            g[0] = gross(h, s, kern, Direction.NORTH, Inhalt.BRENNBLASE.get());
            g[1] = gross(h, s, p.east(3), Direction.NORTH, Inhalt.REIFEFASS.get());
            final Sud wein = Meisterbiere.weine().get("weisswein").vergoren(TestHilfe.daten(h));
            g[0].fuelle(wein, 64, "Test");
            final ItemStack wacholder = new ItemStack(net.minecraft.world.item.Items.HONEYCOMB);
            g[0].lager().setStackInSlot(0, wacholder.copyWithCount(32));
            gleich("kuehlwasser", g[0].hindernis(), "Ohne Kuehlwasser");
            g[0].fuelleWasser();
            pruefe(g[0].starte(s), "Startet nicht: " + g[0].hindernis());
            gleich(32, g[0].portionen(), "Portionen");
            final BlockPos q = p.south(4).east(9);
            l.setBlock(q.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
            final fantasyserver.brewmaster.geraet.Brennblase klein = stelle(h, q, Inhalt.BRENNBLASE.get());
            klein.fuelle(wein, 8, "Test");
            klein.lager().setStackInSlot(0, wacholder.copyWithCount(4));
            klein.fuelleWasser();
            pruefe(klein.starte(s), "Kleine startet nicht: " + klein.hindernis());
            gleich(klein.sud(), g[0].sud(), "Grosser und kleiner Brand");
            weg(h, s);
            // Waehrend des Brennens zieht keine Pumpe etwas ab
            pruefe(!g[0].abgabebereit(), "Gibt schon waehrend des Brennens ab");
            l.setBlock(p.west(), Inhalt.ROHR.get().defaultBlockState(), 3);
            l.setBlock(p, Inhalt.PUMPE.get().defaultBlockState().setValue(PumpeBlock.RICHTUNG, Direction.EAST), 3);
            l.setBlock(p.east(), Inhalt.ROHR.get().defaultBlockState(), 3);
            l.setBlock(p.below(2), Blocks.STONE.defaultBlockState(), 3);
            l.setBlock(p.south(), Inhalt.STIRLINGMOTOR.get().defaultBlockState().setValue(StirlingBlock.RICHTUNG, Direction.NORTH), 3);
            l.setBlock(p.south().below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        }).thenIdle(100).thenExecute(() -> {
            gleich(0, g[1].portionen(), "Im Fass vor dem Ende");
            g[0].fertig();
        }).thenWaitUntil(() -> h.assertTrue(g[1].portionen() == 32 && g[0].sud() == null, "Im Fass: " + g[1].portionen())).thenExecute(() ->
                gleich(fantasyserver.brewmaster.gebraeu.Getraenkeart.SCHNAPS, g[1].sud().art(), "Art im Fass")).thenSucceed();
    }

    @GameTest(template = TEMPLATE)
    public static void hefeReichtNicht(final GameTestHelper h)
    {
        final BlockPos p = halle(h, 260);
        final ServerPlayer s = spieler(h, p);
        final int[] dauer = new int[2];
        for (int i = 0; i < 2; i++)
        {
            final GeraetBlockEntity g = gross(h, s, p, Direction.NORTH, Inhalt.GAERBOTTICH.get());
            g.fuelle(sud(h, Sud.GEKOCHT), 64, "Test");
            g.lager().setStackInSlot(0, Hefen.stack(new Hefeprobe(Brewmaster.id("obergaerig"), 2), i == 0 ? 8 : 1));
            pruefe(g.starte(s), "startet nicht");
            dauer[i] = g.dauer();
            // Speichern und laden mitten im Gaeren
            final var tag = g.saveWithFullMetadata(h.getLevel().registryAccess());
            final var neu = (GeraetBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(p, g.getBlockState(), tag, h.getLevel().registryAccess());
            pruefe(neu.gross() && neu.portionen() == 64 && neu.sud().equals(g.sud()) && neu.dauer() == g.dauer(), "Grossgeraet nach dem Laden veraendert");
        }
        pruefe(dauer[1] > dauer[0] * 2 && dauer[1] <= dauer[0] * 3 + 3, "Zu wenig Hefe: " + dauer[0] + " und " + dauer[1]);
        weg(h, s);
        h.succeed();
    }
}
