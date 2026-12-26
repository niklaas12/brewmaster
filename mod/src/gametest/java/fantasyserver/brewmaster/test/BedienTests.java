package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.anlage.GrossGeraetBlock;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Aromen;
import fantasyserver.brewmaster.gebraeu.Gabe;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.geraet.GeraetBlock;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.geraet.Kesselplan;
import fantasyserver.brewmaster.geraet.Reifefass;
import fantasyserver.brewmaster.geraet.SudkanneItem;
import fantasyserver.brewmaster.geraet.Sudkessel;
import fantasyserver.brewmaster.inhalt.Inhalt;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComparatorBlock;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static fantasyserver.brewmaster.test.TestHilfe.gleich;
import static fantasyserver.brewmaster.test.TestHilfe.klick;
import static fantasyserver.brewmaster.test.TestHilfe.pruefe;
import static fantasyserver.brewmaster.test.TestHilfe.sobaldGeladen;
import static fantasyserver.brewmaster.test.TestHilfe.spieler;
import static fantasyserver.brewmaster.test.TestHilfe.stelle;
import static fantasyserver.brewmaster.test.TestHilfe.weg;

/** Bedienung der Geraete: Meldungen, Schutz vor Versehen, Komparator und Anzeige des Kesselplans. */
@GameTestHolder(Brewmaster.MOD_ID)
@PrefixGameTestTemplate(false)
public class BedienTests
{
    private static final String TEMPLATE = "leer";

    private static Sud sud(final int phase)
    {
        return new Sud(phase, 12, 0.7F, Aromen.von(Aroma.MALZIG, 10), 10, 8, 60, 0, phase == Sud.VERGOREN ? 5 : 0, 0, Rezept.LEER);
    }

    private static ItemStack kanne(final int phase)
    {
        final ItemStack s = new ItemStack(Inhalt.SUDKANNE.get());
        SudkanneItem.fuelle(s, sud(phase), 8);
        return s;
    }

    /** Der letzte Text ueber der Schnellleiste seit dem vorigen Aufruf. */
    private static String meldung(final ServerPlayer s)
    {
        final EmbeddedChannel k = (EmbeddedChannel) s.connection.getConnection().channel();
        k.runPendingTasks();
        String letzte = "";
        for (Object o = k.readOutbound(); o != null; o = k.readOutbound())
        {
            if (o instanceof ClientboundSystemChatPacket p && p.overlay() && p.content().getContents() instanceof TranslatableContents t)
            {
                letzte = t.getKey();
            }
        }
        return letzte;
    }

    /** Tut so, als liefe der Vorgang schon so lange. Der Takt des Geraets bleibt dabei echt. */
    private static void vorgespult(final GameTestHelper h, final GeraetBlockEntity g, final double anteil)
    {
        final var reg = h.getLevel().registryAccess();
        final CompoundTag t = g.saveWithoutMetadata(reg);
        t.putLong("beginn", h.getLevel().getGameTime() - Math.round(t.getInt("dauer") * anteil));
        g.loadWithComponents(t, reg);
    }

    /** Komparator, der dieses Geraet von der Seite liest. */
    private static BlockPos komparator(final ServerLevel l, final BlockPos geraet, final Direction seite)
    {
        final BlockPos p = geraet.relative(seite);
        l.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 3);
        l.setBlock(p, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, seite.getOpposite()), 3);
        return p;
    }

    private static int stromstaerke(final ServerLevel l, final BlockPos p)
    {
        return ((ComparatorBlockEntity) l.getBlockEntity(p)).getOutputSignal();
    }

    private static int wuerzig(final Reifefass f)
    {
        return (int) Math.round(f.probe().aromen().prozent().wert(Aroma.WUERZIG));
    }

    /** Eine leere Kanne zieht ein Fass, das schon reift, nur geduckt ab. Frisch Eingefuelltes geht wie bisher zurueck. */
    @GameTest(template = TEMPLATE)
    public static void kanneSchontReifesFass(final GameTestHelper h)
    {
        final BlockPos p = AnlageTests.halle(h, 200, 12);
        final ServerPlayer s = spieler(h, p);
        final Reifefass f = stelle(h, p, Inhalt.REIFEFASS.get());
        f.fuelle(sud(Sud.VERGOREN), 8, "Test");
        klick(s, p, new ItemStack(Inhalt.SUDKANNE.get()));
        gleich(0, f.portionen(), "Frischer Sud bleibt im Fass");

        f.fuelle(sud(Sud.VERGOREN), 8, "Test");
        f.altere(3);
        meldung(s);
        klick(s, p, new ItemStack(Inhalt.SUDKANNE.get()));
        gleich(8, f.portionen(), "Reifes Bier abgezogen");
        gleich("hindernis.brewmaster.fass_reift", meldung(s), "Meldung am reifen Fass");
        s.setShiftKeyDown(true);
        klick(s, p, new ItemStack(Inhalt.SUDKANNE.get()));
        gleich(0, f.portionen(), "Geduckt geht es trotzdem");

        // Holz allein genuegt schon, auch am ersten Tag
        s.setShiftKeyDown(false);
        f.fuelle(sud(Sud.VERGOREN), 8, "Test");
        f.lager().setStackInSlot(0, new ItemStack(Items.OAK_LOG));
        pruefe(f.starte(s), "Holz nicht angenommen: " + f.hindernis());
        klick(s, p, new ItemStack(Inhalt.SUDKANNE.get()));
        gleich(8, f.portionen(), "Fass mit Holz abgezogen");
        weg(h, s);
        h.succeed();
    }

    /** Wer einen Krug alten Biers mit sieben frischen auffuellt, hat danach kein altes, gewuerztes Fass. */
    @GameTest(template = TEMPLATE)
    public static void nachfuellenMischtDasAlter(final GameTestHelper h)
    {
        final BlockPos p = AnlageTests.halle(h, 200, 13);
        final Reifefass f = stelle(h, p, Inhalt.REIFEFASS.get());
        f.fuelle(sud(Sud.VERGOREN), 1, "Test");
        f.lager().setStackInSlot(0, new ItemStack(Items.OAK_LOG));
        f.lager().setStackInSlot(1, new ItemStack(Items.OAK_LOG));
        pruefe(f.starte(null), "Gaben nicht angenommen: " + f.hindernis());
        f.altere(8);
        final int vorher = wuerzig(f);
        f.fuelle(sud(Sud.VERGOREN), 7, "Test");
        pruefe(Math.abs(f.tage() - 1) < 0.05, "Alter nach dem Nachfuellen: " + f.tage());
        pruefe(vorher > 0 && wuerzig(f) < vorher / 2, "Wuerze vorher " + vorher + ", nachher " + wuerzig(f));
        // Ein volles Fass nimmt nichts an und wird davon nicht juenger
        f.altere(4);
        f.fuelle(sud(Sud.VERGOREN), 8, "Test");
        pruefe(Math.abs(f.tage() - 5) < 0.05, "Volles Fass wurde juenger: " + f.tage());
        h.succeed();
    }

    /** Der Komparator folgt dem Fortschritt und nicht nur Anfang und Ende. */
    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public static void komparatorZeigtFortschritt(final GameTestHelper h)
    {
        final BlockPos p = AnlageTests.halle(h, 200, 14);
        final BlockPos[] k = new BlockPos[1];
        sobaldGeladen(h, p, 4, () -> {
            h.getLevel().setBlock(p.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
            final Sudkessel kessel = stelle(h, p, Inhalt.SUDKESSEL.get());
            k[0] = komparator(h.getLevel(), p, Direction.EAST);
            kessel.fuelle(sud(Sud.WUERZE), 8, "Test");
            pruefe(kessel.starte(null), "Kessel startet nicht: " + kessel.hindernis());
            vorgespult(h, kessel, 0.5);
        }).thenWaitUntil(() -> {
            final int ist = stromstaerke(h.getLevel(), k[0]);
            h.assertTrue(ist >= 7 && ist <= 9, "Komparator bei halber Zeit: " + ist);
        }).thenExecute(() -> vorgespult(h, (GeraetBlockEntity) h.getLevel().getBlockEntity(p), 1)).thenWaitUntil(() ->
                h.assertTrue(stromstaerke(h.getLevel(), k[0]) == 15, "Komparator am Ende: " + stromstaerke(h.getLevel(), k[0]))).thenSucceed();
    }

    /** Am Grossgeraet liest der Komparator an jeder Stelle dasselbe, und ueber der Mitte dampft es nur, solange es laeuft. */
    @GameTest(template = TEMPLATE, timeoutTicks = 600)
    public static void komparatorAmGrossgeraet(final GameTestHelper h)
    {
        final BlockPos p = AnlageTests.halle(h, 200, 15);
        final ServerLevel l = h.getLevel();
        final List<BlockPos> k = new ArrayList<>();
        final BlockPos dampf = p.offset(GrossGeraetBlock.versatz(GrossGeraetBlock.OBEN_MITTE, Direction.SOUTH));
        sobaldGeladen(h, p, 6, () -> {
            l.setBlock(p.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
            final ServerPlayer s = spieler(h, p.offset(0, 0, 3));
            final Sudkessel kessel = AnlageTests.gross(h, s, p, Direction.SOUTH, Inhalt.SUDKESSEL.get());
            weg(h, s);
            k.add(komparator(l, p.offset(1, 0, 0), Direction.EAST));
            k.add(komparator(l, p.offset(1, 0, -1), Direction.EAST));
            k.add(komparator(l, p.offset(-1, 2, 1), Direction.WEST));
            kessel.fuelle(sud(Sud.WUERZE), 64, "Test");
            pruefe(kessel.starte(null), "Kessel startet nicht: " + kessel.hindernis());
            pruefe(l.getBlockState(dampf).getValue(GeraetBlock.AN), "Oben ist nichts von Betrieb zu sehen");
            vorgespult(h, kessel, 0.5);
        }).thenWaitUntil(() -> k.forEach(q -> h.assertTrue(stromstaerke(l, q) >= 7 && stromstaerke(l, q) <= 9, "Komparator bei " + q.subtract(p) + ": " + stromstaerke(l, q))))
                .thenExecute(() -> vorgespult(h, (GeraetBlockEntity) l.getBlockEntity(p), 1))
                .thenWaitUntil(() -> k.forEach(q -> h.assertTrue(stromstaerke(l, q) == 15, "Komparator am Ende bei " + q.subtract(p) + ": " + stromstaerke(l, q))))
                .thenExecute(() -> pruefe(!l.getBlockState(dampf).getValue(GeraetBlock.AN), "Es dampft nach dem Ende weiter")).thenSucceed();
    }

    /** Ein gefuelltes Fass zeigt auch nach dem Umstellen, dass etwas darin ist. */
    @GameTest(template = TEMPLATE)
    public static void umgestelltesFassZeigtInhalt(final GameTestHelper h)
    {
        final BlockPos p = AnlageTests.halle(h, 200, 16);
        final ServerLevel l = h.getLevel();
        final Reifefass f = stelle(h, p, Inhalt.REIFEFASS.get());
        f.fuelle(sud(Sud.VERGOREN), 5, "Test");
        final ItemStack fass = Block.getDrops(l.getBlockState(p), l, p, f).getFirst();
        l.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
        final ServerPlayer s = spieler(h, p.offset(3, 0, 0));
        klick(s, p.below(), fass);
        pruefe(l.getBlockEntity(p) instanceof Reifefass n && n.portionen() == 5, "Inhalt nicht mitgekommen: " + l.getBlockState(p));
        pruefe(l.getBlockState(p).getValue(GeraetBlock.AN), "Volles Fass sieht leer aus");
        weg(h, s);
        h.succeed();
    }

    /** Der Knopf am Fass sagt, warum nichts mehr hineingeht. */
    @GameTest(template = TEMPLATE)
    public static void volleFaesserLehnenAb(final GameTestHelper h)
    {
        final Reifefass f = stelle(h, AnlageTests.halle(h, 200, 17), Inhalt.REIFEFASS.get());
        f.fuelle(sud(Sud.VERGOREN), 8, "Test");
        f.lager().setStackInSlot(0, new ItemStack(Items.OAK_LOG, 2));
        pruefe(f.starte(null), "Erstes Holz nicht angenommen");
        gleich("holz_da", String.valueOf(f.hindernis()), "Zweites Holz");
        for (int i = 0; i < 6; i++)
        {
            f.lager().setStackInSlot(1, new ItemStack(Items.APPLE));
            pruefe(f.starte(null), "Zugabe " + (i + 1) + ": " + f.hindernis());
        }
        f.lager().setStackInSlot(1, new ItemStack(Items.APPLE));
        gleich("zugaben_voll", String.valueOf(f.hindernis()), "Siebte Zugabe");
        pruefe(!f.lager().getStackInSlot(1).isEmpty(), "Siebte Zugabe verbraucht");
        h.succeed();
    }

    /** Die Rezeptkarte meldet nur dann Erfolg, wenn das Geraet etwas uebernommen hat. Die Malztenne uebernimmt die Keimdauer. */
    @GameTest(template = TEMPLATE)
    public static void karteMeldetEhrlich(final GameTestHelper h)
    {
        final BlockPos p = AnlageTests.halle(h, 200, 18);
        final ServerPlayer s = spieler(h, p);
        final ItemStack karte = new ItemStack(Inhalt.REZEPTKARTE.get());
        karte.set(Inhalt.REZEPT.get(), Meisterbiere.alle().get("helles").vergoren(TestHilfe.daten(h)).rezept());
        final Consumer<String> soll = text -> {
            meldung(s);
            klick(s, p, karte);
            gleich("meldung.brewmaster.rezept." + text, meldung(s), "Meldung an " + h.getLevel().getBlockState(p).getBlock());
        };
        final GeraetBlockEntity tenne = stelle(h, p, Inhalt.MALZTENNE.get());
        final int keimt = karte.get(Inhalt.REZEPT.get()).zutaten().mapToInt(x -> x.ware().keim()).filter(x -> x > 0).findFirst().orElseThrow();
        tenne.stelle(0, keimt == 60 ? 120 : 60);
        soll.accept("uebernommen");
        gleich(keimt, tenne.regler(0), "Keimdauer");
        stelle(h, p, Inhalt.SUDKESSEL.get());
        soll.accept("uebernommen");
        stelle(h, p, Inhalt.BRENNBLASE.get());
        soll.accept("nichts");
        weg(h, s);
        h.succeed();
    }

    /** Am kochenden Kessel: Eine volle Kanne erfaehrt, dass er laeuft, und Holz faellt nicht hinein. */
    @GameTest(template = TEMPLATE)
    public static void kochenderKessel(final GameTestHelper h)
    {
        final BlockPos p = AnlageTests.halle(h, 200, 19);
        h.getLevel().setBlock(p.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        final ServerPlayer s = spieler(h, p);
        final Sudkessel k = stelle(h, p, Inhalt.SUDKESSEL.get());
        k.fuelle(sud(Sud.WUERZE), 8, "Test");
        pruefe(k.starte(s), "Kessel startet nicht: " + k.hindernis());
        meldung(s);
        klick(s, p, kanne(Sud.WUERZE));
        gleich("hindernis.brewmaster.laeuft", meldung(s), "Meldung mit voller Kanne");
        s.closeContainer();
        klick(s, p, new ItemStack(Items.OAK_LOG));
        gleich(0, k.gaben().size(), "Holz im Kessel");
        pruefe(s.getMainHandItem().is(Items.OAK_LOG), "Holz verbraucht");
        weg(h, s);
        h.succeed();
    }

    /** Was das Menue ueber den Kesselplan erzaehlt, stimmt mit dem Verlauf ueberein, auch nach dem Laden der Welt. */
    @GameTest(template = TEMPLATE)
    public static void kesselplanAnzeige(final GameTestHelper h)
    {
        final BlockPos p = AnlageTests.halle(h, 200, 20);
        h.getLevel().setBlock(p.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        final Sudkessel k = stelle(h, p, Inhalt.SUDKESSEL.get());
        k.fuelle(sud(Sud.WUERZE), 8, "Test");
        final int[][] plan = {{0, 100, 60}, {2, 78, 120}, {5, 100, 300}};
        for (final int[] g : plan)
        {
            k.lager().setStackInSlot(g[0], new ItemStack(Items.APPLE, g[0] + 1));
            k.stelle(g[0] * 2, g[1]);
            k.stelle(g[0] * 2 + 1, g[2]);
        }
        pruefeAblauf(k, plan);
        pruefe(k.starte(null), "Kessel startet nicht: " + k.hindernis());
        pruefe(k.lager().getStackInSlot(2).isEmpty(), "Gabe nicht verbraucht");
        pruefeAblauf(k, plan);
        // Aufheizen 20 s, die lange Gabe kocht 300 s, die kurze kommt fuer die letzten 60 s dazu, dann 22 s Abkuehlen auf 78 Grad
        gleich(List.of(260, 342, 20), k.ablauf().stream().map(Sudkessel.Schritt::sekunde).toList(), "Zeitpunkte");
        vorgespult(h, k, 0.65);
        gleich(3, k.kocht(2).getCount(), "Bild der Gabe nach dem Laden");
        pruefe(k.restBis(260) == 0 && k.restBis(342) > 0, "Rest bis 260 s: " + k.restBis(260) + ", bis 342 s: " + k.restBis(342));
        // Von Hand dazu: gehoert zu keinem Platz
        pruefe(k.wirfHinein(new ItemStack(Items.SUGAR), 1), "Zugabe von Hand abgelehnt");
        gleich(-1, k.ablauf().getLast().platz(), "Platz der Zugabe von Hand");
        h.succeed();
    }

    private static void pruefeAblauf(final Sudkessel k, final int[][] plan)
    {
        final List<Sudkessel.Schritt> l = k.ablauf();
        final Kesselplan v = k.verlauf();
        gleich(plan.length, l.size(), "Schritte");
        for (int i = 0; i < plan.length; i++)
        {
            gleich(plan[i][0], l.get(i).platz(), "Platz " + i);
            pruefe(Math.abs(v.temperatur(l.get(i).sekunde()) - plan[i][1]) < 0.5, "Temperatur bei Gabe " + i + ": " + v.temperatur(l.get(i).sekunde()));
        }
        final Gabe erste = l.getFirst().gabe();
        final Posten was = erste.posten();
        gleich(1, was.menge(), "Menge der ersten Gabe");
    }
}
