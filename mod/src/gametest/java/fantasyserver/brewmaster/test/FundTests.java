package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Aromen;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.geraet.Gaerbottich;
import fantasyserver.brewmaster.geraet.Reifefass;
import fantasyserver.brewmaster.geraet.SudkanneItem;
import fantasyserver.brewmaster.geraet.Sudkessel;
import fantasyserver.brewmaster.getraenk.Trunk;
import fantasyserver.brewmaster.hefe.FangglasBlock;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Pakete;
import fantasyserver.brewmaster.inhalt.Register;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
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

/** Fehler, die bei der Durchsicht aufgefallen sind und nicht wiederkommen sollen. */
@GameTestHolder(Brewmaster.MOD_ID)
@PrefixGameTestTemplate(false)
public class FundTests
{
    private static final String TEMPLATE = "leer";

    private static Sud sud(final int phase)
    {
        return new Sud(phase, 12, 0.7F, Aromen.von(Aroma.MALZIG, 10), 10, 8, 60, 0, 0, 0, Rezept.LEER);
    }

    private static ItemStack kanne(final int zahl)
    {
        final ItemStack s = new ItemStack(Inhalt.SUDKANNE.get(), zahl);
        SudkanneItem.fuelle(s, sud(Sud.WUERZE), 8);
        return s;
    }

    /** Volle Kannen stapeln nicht, und aus einem alten Stapel geht beim Ausgiessen nur eine leer. */
    @GameTest(template = TEMPLATE)
    public static void sudkannenVerlierenNichts(final GameTestHelper h)
    {
        gleich(1, kanne(1).getMaxStackSize(), "Stapelgroesse voller Kannen");
        pruefe(new ItemStack(Inhalt.SUDKANNE.get()).getMaxStackSize() > 1, "Leere Kannen stapeln nicht mehr");
        final BlockPos p = platz(h, 180);
        final ServerPlayer s = spieler(h, p);
        final Sudkessel k = stelle(h, p, Inhalt.SUDKESSEL.get());
        klick(s, p, kanne(3));
        gleich(8, k.portionen(), "Kruege im Kessel");
        int voll = 0;
        int leer = 0;
        for (final ItemStack i : s.getInventory().items)
        {
            voll += SudkanneItem.voll(i) ? i.getCount() * SudkanneItem.portionen(i) : 0;
            leer += SudkanneItem.leer(i) ? i.getCount() : 0;
        }
        gleich(16, voll, "Kruege in den uebrigen Kannen");
        gleich(1, leer, "Leere Kannen");
        weg(h, s);
        h.succeed();
    }

    /** Geducktes Klicken erreicht das Geraet: alle Kruege auf einmal zapfen, den ganzen Stapel in den Kessel werfen. */
    @GameTest(template = TEMPLATE)
    public static void geducktGanzerStapel(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 190);
        final ServerPlayer s = spieler(h, p);
        s.setShiftKeyDown(true);
        final Reifefass f = stelle(h, p, Inhalt.REIFEFASS.get());
        f.fuelle(sud(Sud.VERGOREN), 8, "Braumeisterin");
        klick(s, p, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("brewery", "beer_mug")), 5));
        gleich(3, f.portionen(), "Kruege im Fass");
        pruefe(s.getMainHandItem().is(Inhalt.BIER.get()) && s.getMainHandItem().getCount() == 5, "Gezapft: " + s.getMainHandItem());
        // Zugeben durch jemand anderen aendert den Braumeister nicht
        f.lager().setStackInSlot(1, new ItemStack(Items.APPLE));
        s.openMenu(f, p);
        Pakete.waehle(s, new Pakete.Geraetewahl(Pakete.Geraetewahl.START, 0, ""));
        pruefe(f.lager().getStackInSlot(1).isEmpty(), "Zugabe nicht angenommen");
        gleich("Braumeisterin", f.braumeister(), "Braumeister nach fremder Zugabe");
        s.closeContainer();

        h.getLevel().setBlock(p.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        final Sudkessel k = stelle(h, p, Inhalt.SUDKESSEL.get());
        k.fuelle(sud(Sud.WUERZE), 8, "Test");
        pruefe(k.starte(s), "Kessel startet nicht: " + k.hindernis());
        klick(s, p, new ItemStack(Items.APPLE, 7));
        gleich(7, k.gaben().getLast().posten().menge(), "Ganzer Stapel im Kessel");
        weg(h, s);
        h.succeed();
    }

    /** Der Spieler war lange weg, die Uhr lief weiter: Das naechste Bier loest das alte trotzdem ab. */
    @GameTest(template = TEMPLATE)
    public static void bierLoestAuchNachPauseAb(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 180).east(4);
        final ServerPlayer s = spieler(h, p);
        final var genaehrt = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.parse("farm_and_charm:sustenance")).orElseThrow();
        Trunk.trinke(s, new Gebraeu("bier", Aromen.von(Aroma.MALZIG, 100), 0, 12, 20, 60, Optional.empty(), Optional.empty(), Optional.empty(), "", "", 0, 0));
        final MobEffectInstance da = s.getEffect(genaehrt);
        s.removeEffect(genaehrt);
        s.addEffect(new MobEffectInstance(genaehrt, da.getDuration() / 2, da.getAmplifier()));
        Trunk.trinke(s, new Gebraeu("bier", Aromen.von(Aroma.SAUER, 100), 0, 12, 20, 60, Optional.empty(), Optional.empty(), Optional.empty(), "", "", 0, 0));
        pruefe(!s.hasEffect(genaehrt), "Zwei Biere wirken zugleich");

        // Kreativ trinken fuellt das Inventar nicht mit leeren Kruegen
        s.setGameMode(GameType.CREATIVE);
        s.getInventory().clearContent();
        final ItemStack bier = new ItemStack(Inhalt.BIER.get(), 4);
        for (int i = 0; i < 3; i++)
        {
            bier.finishUsingItem(h.getLevel(), s);
        }
        pruefe(s.getInventory().items.stream().mapToInt(ItemStack::getCount).sum() <= 1, "Leere Kruege im Kreativmodus");
        weg(h, s);
        h.succeed();
    }

    /** Ohne Boden faellt das Fangglas, und fertige Hefe geht beim Abbau nicht verloren. */
    @GameTest(template = TEMPLATE)
    public static void fangglasFaellt(final GameTestHelper h)
    {
        final ServerLevel l = h.getLevel();
        final BlockPos p = platz(h, 190).east(4);
        l.setBlock(p.below(), Blocks.STONE.defaultBlockState(), 3);
        l.setBlock(p, Inhalt.FANGGLAS.get().defaultBlockState().setValue(FangglasBlock.STAND, 3), 3);
        l.setBlock(p.below(), Blocks.AIR.defaultBlockState(), 3);
        pruefe(l.getBlockState(p).isAir(), "Fangglas schwebt");
        final List<ItemStack> beute = net.minecraft.world.level.block.Block.getDrops(Inhalt.FANGGLAS.get().defaultBlockState().setValue(FangglasBlock.STAND, 3), l, p, null);
        pruefe(beute.stream().anyMatch(i -> i.is(Inhalt.HEFE.get())) && beute.stream().anyMatch(i -> i.is(Inhalt.FANGGLAS.get().asItem())), "Beute: " + beute);
        l.getEntitiesOfClass(ItemEntity.class, new AABB(p).inflate(4)).forEach(ItemEntity::discard);
        h.succeed();
    }

    /** Der Aufsatz verschiebt die Umgebung um bis zu 30 Grad, ohne ihn bewirkt der Regler nichts. */
    @GameTest(template = TEMPLATE)
    public static void aufsatzVerschiebtTemperatur(final GameTestHelper h)
    {
        final Gaerbottich g = stelle(h, platz(h, 180).west(4), Inhalt.GAERBOTTICH.get());
        final int luft = g.umgebung();
        g.stelle(0, 99);
        gleich(30, g.regler(0), "Hoechster Wert des Reglers");
        gleich(0, g.aufsatz(), "Aufsatz im leeren Platz");
        gleich(Math.max(1, Math.min(50, luft)), g.temperatur(), "Regler ohne Aufsatz");
        g.lager().setStackInSlot(8, new ItemStack(Inhalt.HEIZAUFSATZ.get()));
        gleich(Math.max(1, Math.min(50, luft + 30)), g.temperatur(), "Mit Heizaufsatz");
        g.stelle(0, 7);
        gleich(Math.max(1, Math.min(50, luft + 7)), g.temperatur(), "Mit Heizaufsatz auf 7");
        g.lager().setStackInSlot(8, new ItemStack(Inhalt.KUEHLAUFSATZ.get()));
        gleich(Math.max(1, Math.min(50, luft - 7)), g.temperatur(), "Mit Kuehlaufsatz auf 7");
        gleich(luft, g.umgebung(), "Umgebung mit Aufsatz");
        h.succeed();
    }

    /** Der Client bekommt die Raumtemperatur vom Server, gemerkte Verzeichnisse sind dieselben und unveraenderlich. */
    @GameTest(template = TEMPLATE)
    public static void abgleichUndZwischenspeicher(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 180).west(4);
        final Gaerbottich g = stelle(h, p, Inhalt.GAERBOTTICH.get());
        final var reg = h.getLevel().registryAccess();
        gleich(g.umgebung(), g.getUpdateTag(reg).getInt("raum"), "Raumtemperatur im Abgleich");
        pruefe(Register.alle(reg, Register.SORTE) == Register.alle(reg, Register.SORTE), "Sorten werden jedes Mal neu geordnet");
        try
        {
            Register.alle(reg, Register.SORTE).clear();
            pruefe(false, "Gemerkte Sorten lassen sich aendern");
        }
        catch (final UnsupportedOperationException e)
        {
            h.succeed();
        }
    }
}
