package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Braurechner;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.geraet.Gaerbottich;
import fantasyserver.brewmaster.geraet.GeraetBlock;
import fantasyserver.brewmaster.geraet.Maischbottich;
import fantasyserver.brewmaster.geraet.Reifefass;
import fantasyserver.brewmaster.geraet.SudkanneItem;
import fantasyserver.brewmaster.getraenk.Trunk;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.botanik.klima.Klima;
import fantasyserver.brewmaster.gebraeu.Herkunft;
import fantasyserver.brewmaster.getraenk.Nachwirkung;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;

import static fantasyserver.brewmaster.test.TestHilfe.daten;
import static fantasyserver.brewmaster.test.TestHilfe.gleich;
import static fantasyserver.brewmaster.test.TestHilfe.klick;
import static fantasyserver.brewmaster.test.TestHilfe.platz;
import static fantasyserver.brewmaster.test.TestHilfe.pruefe;
import static fantasyserver.brewmaster.test.TestHilfe.spieler;
import static fantasyserver.brewmaster.test.TestHilfe.stelle;
import static fantasyserver.brewmaster.test.TestHilfe.weg;

/** Met: Honig im Wasser, Nahrung fuer die Hefe, Stile und der Bienenfreund. */
@GameTestHolder(Brewmaster.MOD_ID)
@PrefixGameTestTemplate(false)
public class MetTests
{
    private static final String TEMPLATE = "leer";

    private static Sud honigwasser(final Mischung.Daten d, final int temperatur, final int sekunden)
    {
        return Braurechner.maische(List.of(new Braurechner.Schuettung(Mischung.verarbeitet(d, Mischung.roh("zutat/honig", 2)), 2, 16)), temperatur, sekunden);
    }

    /** Heiss loest sich Honig schneller, verliert aber Duft. Kochen klaert und kostet auch Duft. */
    @GameTest(template = TEMPLATE)
    public static void honigImWasser(final GameTestHelper h)
    {
        final Mischung.Daten d = daten(h);
        final Sud kuehl = honigwasser(d, 55, 240);
        final Sud heiss = honigwasser(d, 78, 240);
        gleich(Getraenkeart.MET, kuehl.art(), "Honig");
        pruefe(heiss.extrakt() > kuehl.extrakt() + 2, "Hitze loest nicht schneller: " + kuehl.extrakt() + " / " + heiss.extrakt());
        pruefe(honigwasser(d, 55, 600).extrakt() > kuehl.extrakt() + 2, "Zeit loest nicht mehr");
        pruefe(heiss.aromen().prozent().wert(Aroma.BLUMIG) < kuehl.aromen().prozent().wert(Aroma.BLUMIG) - 8, "Hitze kostet keinen Duft");
        final Sud gekocht = Braurechner.gekocht(kuehl);
        pruefe(gekocht.aromen().wert(Aroma.BLUMIG) < kuehl.aromen().wert(Aroma.BLUMIG) && gekocht.abzug() == kuehl.abzug(), "Kochen: " + gekocht);
        gleich(gekocht.aromen(), Braurechner.gekocht(gekocht).aromen(), "Zweimal kochen kostet zweimal Duft");
        gleich(0.0, Braurechner.kochfehler(kuehl) + Braurechner.kochfehler(gekocht), "Kochen ist beim Met freiwillig");
        final Mischung roh = Meisterbiere.mete().get("met");
        final int mehr = roh.kopie().gekocht().braue(d).guete() - roh.braue(d).guete();
        pruefe(mehr >= -3 && mehr <= 1, "Kochen aendert einen guten Met um " + mehr);
        final Mischung schwach = new Mischung().mit(Mischung.roh("zutat/honig", 2), 16).honigwasser(60, 8).hefe(20, 12, "methefe");
        pruefe(schwach.kopie().gekocht().braue(d).guete() > schwach.braue(d).guete(), "Kochen gleicht keine Fehler aus");
        // Vier Flaschen sind ein Block
        final Sud block = Braurechner.maische(List.of(new Braurechner.Schuettung(Mischung.verarbeitet(d, Mischung.roh("zutat/honigblock", 2)), 2, 4)), 60, 480);
        final Sud flaschen = honigwasser(d, 60, 480);
        pruefe(Math.abs(block.extrakt() - flaschen.extrakt()) < 0.2 && Math.abs(block.aromen().summe() - flaschen.aromen().summe()) < 0.2, "Honigblock: " + block + " statt " + flaschen);
        h.succeed();
    }

    /** Honig allein laesst die Hefe hungern. Etwas Obst, Malz oder Wabe hilft, bei Bier und Wein spielt es keine Rolle. */
    @GameTest(template = TEMPLATE)
    public static void hungrigeHefe(final GameTestHelper h)
    {
        final Mischung.Daten d = daten(h);
        gleich(1.0, Braurechner.hunger(honigwasser(d, 60, 480)), "Nur Honig");
        final Mischung pur = new Mischung().mit(Mischung.roh("zutat/honig", 2), 16).honigwasser(60, 8).hefe(20, 12, "methefe");
        final int hungrig = pur.braue(d).guete();
        for (final String s : List.of("zutat/honigwabe", "zutat/apfel", "sorte/himbeere"))
        {
            final int satt = pur.kopie().mit(Mischung.roh(s, 2), 3).braue(d).guete();
            pruefe(satt > hungrig + 5, s + " macht die Hefe nicht satt: " + hungrig + " -> " + satt);
            gleich("met", pur.kopie().mit(Mischung.roh(s, 2), 3).braue(d).art(), s);
            // Kalt schmeckt Obst staerker durch. Himbeeren verwischen dabei das Leitaroma und helfen deshalb weniger
            pruefe(pur.kopie().kalt(Mischung.roh(s, 2), 3).braue(d).guete() > hungrig + (s.endsWith("himbeere") ? 0 : 5), s + " hilft kalt nicht");
        }
        gleich(Optional.of(Brewmaster.id("met")), pur.kopie().kalt(Mischung.roh("sorte/weizen", 2), 3).braue(d).stil(), "Drei Koerner Weizen");
        pruefe(!pur.kopie().mit(Mischung.roh("zutat/apfel", 2), 3).braue(d).stil().equals(Optional.of(Brewmaster.id("cyser"))), "Drei Aepfel sind schon ein Apfelmet");
        final List<Braurechner.Hefegabe> hefe = List.of(new Braurechner.Hefegabe(Mischung.id("methefe"), d.hefen().get(Mischung.id("methefe")), 1));
        gleich(2 * Braurechner.gaertage(hefe, 20), Braurechner.gaertage(honigwasser(d, 60, 480), hefe, 20), "Gaerdauer der hungrigen Hefe");
        for (final Mischung m : List.of(Meisterbiere.alle().get("pils"), Meisterbiere.weine().get("rotwein")))
        {
            gleich(0.0, Braurechner.hunger(m.vergoren(d)), "Hunger ohne Honig");
        }
        final Sud alt = Meisterbiere.mete().get("melomel").vergoren(d);
        pruefe(alt.herkunft().nahrung() > 0, "Nahrung fehlt");
        gleich(alt.herkunft(), Herkunft.CODEC.parse(com.mojang.serialization.JsonOps.INSTANCE, Herkunft.CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE, alt.herkunft()).getOrThrow()).getOrThrow(), "Gespeicherte Herkunft");
        h.succeed();
    }

    @GameTest(template = TEMPLATE)
    public static void klassischeMete(final GameTestHelper h)
    {
        final Mischung.Daten d = daten(h);
        Meisterbiere.mete().forEach((stil, m) -> {
            final Gebraeu g = m.braue(d);
            gleich("met", g.art(), stil);
            gleich(stil, g.stil().map(ResourceLocation::getPath).orElse("-"), "Stil");
            pruefe(g.guete() >= 65 && g.guete() < 90, stil + " hat Guete " + g.guete());
            pruefe(g.alkohol() > 8 && g.alkohol() <= 15, stil + " hat " + g.alkohol() + " % Alkohol");
        });
        // Viel Malz ist wieder ein Bier, viel Obst ein Obstwein
        gleich("bier", new Mischung().mit(Mischung.roh("zutat/honig", 2), 6).mit(Mischung.malz("gerste", 2, 85, 300), 14).hefe(18, 4, "obergaerig").braue(d).art(), "Honigbier");
        gleich("obstwein", new Mischung().mit(Mischung.roh("zutat/honig", 2), 4).mit(Mischung.roh("zutat/apfel", 2), 40).honigwasser(60, 8).hefe(18, 6, "weinhefe").braue(d).art(), "Apfelwein mit Honig");
        h.succeed();
    }

    /** Von der Honigflasche bis zum Trunk, bedient wie im Spiel, ohne Sudkessel. */
    @GameTest(template = TEMPLATE)
    public static void vomHonigZurFlasche(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 180);
        final ServerPlayer s = spieler(h, p);
        Klima.erzwinge("fruehling");
        final Maischbottich maische = stelle(h, p, Inhalt.MAISCHBOTTICH.get());
        h.getLevel().setBlock(p.below(), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        maische.fuelleWasser();
        maische.lager().setStackInSlot(0, new ItemStack(Items.HONEY_BOTTLE, 16));
        maische.stelle(0, 60);
        maische.stelle(1, 480);
        final Sud vorschau = maische.vorschau();
        pruefe(maische.starte(s), "Maischbottich startet nicht: " + maische.hindernis());
        gleich(vorschau, maische.sud(), "Vorschau und Ergebnis");
        maische.fertig();
        pruefe(maische.sud().art() == Getraenkeart.MET && maische.sud().rohguete() == Braurechner.rohguete(2), "Honigwasser: " + maische.sud());
        klick(s, p, new ItemStack(Inhalt.SUDKANNE.get()));
        ItemStack voll = s.getMainHandItem().copy();
        pruefe(SudkanneItem.voll(voll), "Honigwasser nicht in der Kanne");
        h.getLevel().setBlock(p.below(), Blocks.STONE.defaultBlockState(), 3);

        final Gaerbottich gaer = stelle(h, p, Inhalt.GAERBOTTICH.get());
        klick(s, p, voll);
        gaer.lager().setStackInSlot(0, Hefen.stack(new Hefeprobe(Brewmaster.id("methefe"), 2), 1));
        pruefe(gaer.hungrig(), "Hungrige Hefe wird nicht gemeldet");
        gaer.lager().setStackInSlot(6, new ItemStack(Items.HONEYCOMB, 3));
        pruefe(!gaer.hungrig(), "Waben machen nicht satt");
        pruefe(gaer.starte(s), "Gaerbottich startet nicht: " + gaer.hindernis());
        gaer.fertig();
        klick(s, p, new ItemStack(Inhalt.SUDKANNE.get()));
        voll = s.getMainHandItem().copy();

        final Reifefass fass = stelle(h, p, Inhalt.REIFEFASS.get());
        klick(s, p, voll);
        pruefe(fass.hoehepunkt() >= 4 && fass.hoehepunkt() <= 24, "Hoehepunkt " + fass.hoehepunkt());
        fass.altere(fass.hoehepunkt());
        klick(s, p, new ItemStack(BuiltInRegistries.ITEM.get(GeraetBlock.KRUG)));
        pruefe(fass.portionen() == 8, "Met im Bierkrug");
        klick(s, p, new ItemStack(BuiltInRegistries.ITEM.get(GeraetBlock.FLASCHE)));
        final ItemStack met = s.getMainHandItem().copy();
        pruefe(met.is(Inhalt.FLASCHE.get()) && fass.portionen() == 7, "Kein Met gezapft: " + met);
        final Gebraeu g = met.get(Inhalt.GEBRAEU.get());
        pruefe(g.typ() == Getraenkeart.MET && g.stil().isPresent() && g.guete() >= 55 && g.alkohol() > 8, "Met: " + g);
        met.finishUsingItem(h.getLevel(), s);
        final List<MobEffectInstance> w = Trunk.wirkungen(h.getLevel().registryAccess(), g);
        pruefe(!w.isEmpty() && w.stream().allMatch(x -> s.hasEffect(x.getEffect())), "Wirkung fehlt: " + w);
        Klima.erzwinge(null);
        weg(h, s);
        h.succeed();
    }

    /** Bienen greifen den Freund nicht an, und bestaeubt wird nur, was wachsen kann. */
    @GameTest(template = TEMPLATE)
    public static void bienenfreund(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 190);
        final ServerPlayer s = spieler(h, p);
        s.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        final Bee biene = EntityType.BEE.create(h.getLevel());
        biene.setPos(p.getX() + 2.5, p.getY() + 1, p.getZ() + 0.5);
        biene.setNoAi(true);
        h.getLevel().addFreshEntity(biene);
        biene.setTarget(s);
        gleich(s, biene.getTarget(), "Ziel ohne Met");
        biene.setTarget(null);
        s.addEffect(new MobEffectInstance(Inhalt.BIENENFREUND, 1200));
        biene.setTarget(s);
        pruefe(biene.getTarget() == null, "Biene greift den Bienenfreund an");
        biene.discard();

        h.getLevel().setBlock(p.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7), 2);
        h.getLevel().setBlock(p, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 6), 2);
        pruefe(Nachwirkung.Bienenfreund.bestaeube(h.getLevel(), p), "Weizen waechst nicht");
        gleich(7, h.getLevel().getBlockState(p).getValue(CropBlock.AGE), "Alter des Weizens");
        pruefe(!Nachwirkung.Bienenfreund.bestaeube(h.getLevel(), p) && !Nachwirkung.Bienenfreund.bestaeube(h.getLevel(), p.above()), "Reifes oder Luft waechst");
        weg(h, s);
        h.succeed();
    }
}
