package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Perlage;
import fantasyserver.brewmaster.gebraeu.Sektrechner;
import fantasyserver.brewmaster.gebraeu.Weinwerte;
import fantasyserver.brewmaster.geraet.GeraetMenu;
import fantasyserver.brewmaster.geraet.Ruettelpult;
import fantasyserver.brewmaster.geraet.RuettelpultBlock;
import fantasyserver.brewmaster.getraenk.BierItem;
import fantasyserver.brewmaster.getraenk.Trunk;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.hefe.Hefestamm;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Pakete;
import fantasyserver.botanik.klima.Klima;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static fantasyserver.brewmaster.test.TestHilfe.daten;
import static fantasyserver.brewmaster.test.TestHilfe.gleich;
import static fantasyserver.brewmaster.test.TestHilfe.klick;
import static fantasyserver.brewmaster.test.TestHilfe.platz;
import static fantasyserver.brewmaster.test.TestHilfe.pruefe;
import static fantasyserver.brewmaster.test.TestHilfe.spieler;
import static fantasyserver.brewmaster.test.TestHilfe.stelle;
import static fantasyserver.brewmaster.test.TestHilfe.weg;

/** Flaschengaerung und Ruettelpult. */
@GameTestHolder(Brewmaster.MOD_ID)
@PrefixGameTestTemplate(false)
public class SektTests
{
    private static final String TEMPLATE = "leer";
    private static final ResourceLocation SEKTHEFE = Brewmaster.id("sekthefe");

    private static Gebraeu wein(final GameTestHelper h, final String name)
    {
        return Meisterbiere.weine().get(name).braue(daten(h));
    }

    private static Gebraeu sekt(final GameTestHelper h, final Gebraeu g, final int zucker, final int geruettelt, final double tage)
    {
        final Mischung.Daten d = daten(h);
        return Sektrechner.fertig(g, zucker, d.hefen().get(SEKTHEFE), 1, geruettelt, tage, d.stile());
    }

    private static Gebraeu mitGuete(final Gebraeu g, final int guete)
    {
        return new Gebraeu(g.art(), g.aromen(), g.alkohol(), g.ebc(), g.bitter(), guete, g.eigenheit(), g.stil(), g.auffaellig(), g.name(), g.braumeister(), g.brautag(), g.reifetage(), g.wein());
    }

    private static ItemStack hefe(final String stamm)
    {
        return Hefen.stack(new Hefeprobe(Brewmaster.id(stamm), 1), 1);
    }

    /** Offenes Pult mit so vielen Flaschen, Zucker und Sekthefe. */
    private static Ruettelpult pult(final GameTestHelper h, final BlockPos p, final Gebraeu g, final int zahl)
    {
        final Ruettelpult r = stelle(h, p, Inhalt.RUETTELPULT.get());
        for (int i = 0; i < zahl; i++)
        {
            r.lager().setStackInSlot(i, BierItem.mit(g));
        }
        r.lager().setStackInSlot(Ruettelpult.ZUCKER, new ItemStack(Items.SUGAR, 16));
        r.lager().setStackInSlot(Ruettelpult.HEFE, hefe("sekthefe"));
        return r;
    }

    @GameTest(template = TEMPLATE)
    public static void sektRechnung(final GameTestHelper h)
    {
        final Gebraeu g = mitGuete(wein(h, "weisswein"), 70);
        final Hefestamm hefe = daten(h).hefen().get(SEKTHEFE);
        final float druck = Sektrechner.druck(g, 24);
        pruefe(druck >= 6 && druck < Sektrechner.GRENZE && !Sektrechner.platzt(g, 24), "Druck bei 24 g: " + druck);
        pruefe(Sektrechner.platzt(g, Sektrechner.HOECHSTER_ZUCKER), "40 g muessen platzen");
        pruefe(Sektrechner.still(wein(h, "cidre"), 0) || Sektrechner.druck(wein(h, "cidre"), 0) < 2, "Trockenes perlt ohne Zucker");
        final float mehr = Sektrechner.alkohol(g, 24) - g.alkohol();
        pruefe(mehr >= 1.1 && mehr < 1.8, "Alkohol dazu: " + mehr);
        pruefe(Sektrechner.druck(wein(h, "auslese"), 10) > Sektrechner.druck(g, 10) + 1, "Suesser Wein bringt keinen Druck mit");
        pruefe(Sektrechner.schafft(hefe, g, 24) && !Sektrechner.schafft(daten(h).hefen().get(Brewmaster.id("untergaerig")), g, 24), "Alkoholgrenze der Hefe");
        gleich(3, Sektrechner.stueck(12, 24), "Zucker fuer 12 Flaschen");
        gleich(1, Sektrechner.stueck(1, 2), "Zucker fuer eine Flasche");
        gleich(0, Sektrechner.stueck(12, 0), "Kein Zucker");
        pruefe(Sektrechner.gaertage(hefe, 14) == 2 && Sektrechner.gaertage(hefe, 35) == 4, "Gaerdauer");

        final int best = sekt(h, g, 24, 4, 10).guete();
        gleich(g.guete() + 6, best, "Am Hoehepunkt");
        // Ein maessiger Wein bleibt unter Stufe III, ein grosser darf weiter steigen
        gleich(Gebraeu.MEISTERLICH - 1, sekt(h, mitGuete(g, 84), 24, 4, 10).guete(), "Grenze zu Stufe III");
        gleich(91, sekt(h, mitGuete(g, 85), 24, 4, 10).guete(), "Grosser Wein");
        gleich(56, sekt(h, mitGuete(g, 50), 24, 4, 10).guete(), "Mittlerer Wein");
        gleich(100, sekt(h, mitGuete(g, 98), 24, 4, 10).guete(), "Hoechste Guete");
        pruefe(sekt(h, g, 24, 4, 0).guete() < g.guete() && sekt(h, g, 24, 4, 30).guete() < best, "Zu frueh oder zu spaet kostet nichts");
        pruefe(sekt(h, g, 24, 0, 10).guete() <= best - 11 && sekt(h, g, 24, 2, 10).guete() < best, "Trueber Sekt verliert keine Guete");
        gleich(g.guete(), sekt(h, g, 14, 0, 2).guete(), "Pet-Nat verliert nichts");
        pruefe(sekt(h, g, 14, 0, 6).guete() < g.guete(), "Trueb und alt ist kein Pet-Nat mehr");
        final Gebraeu s = sekt(h, g, 24, 4, 10);
        pruefe(s.aromen().wert(fantasyserver.brewmaster.gebraeu.Aroma.MALZIG) > g.aromen().wert(fantasyserver.brewmaster.gebraeu.Aroma.MALZIG) + 4, "Kein Brioche: " + s.aromen());
        pruefe(Math.abs(s.aromen().summe() - 100) < 1, "Aromen in Prozent: " + s.aromen());
        pruefe(!Sektrechner.geeignet(s) && Sektrechner.geeignet(g) && !Sektrechner.geeignet(Meisterbiere.alle().get("pils").braue(daten(h))), "Was ins Pult darf");
        // Speichern: Sekt bleibt Sekt, alte Flaschen ohne Angabe bleiben still
        gleich(s, Gebraeu.CODEC.parse(NbtOps.INSTANCE, Gebraeu.CODEC.encodeStart(NbtOps.INSTANCE, s).getOrThrow()).getOrThrow(), "Gespeichert");
        final CompoundTag alt = (CompoundTag) Weinwerte.CODEC.encodeStart(NbtOps.INSTANCE, g.wein()).getOrThrow();
        pruefe(!alt.contains("perlage") && !Weinwerte.CODEC.parse(NbtOps.INSTANCE, alt).getOrThrow().perlage().da(), "Stiller Wein: " + alt);
        h.succeed();
    }

    /** Aus jedem Wein und jedem Met wird ein Sekt mit eigenem Namen, und still bleibt kein Sektstil. */
    @GameTest(template = TEMPLATE)
    public static void sektStile(final GameTestHelper h)
    {
        final Mischung.Daten d = daten(h);
        final Map<String, Mischung> alle = new java.util.LinkedHashMap<>(Meisterbiere.weine());
        alle.putAll(Meisterbiere.mete());
        alle.forEach((n, m) -> {
            final Gebraeu g = m.braue(d);
            pruefe(!d.stile().get(g.stil().orElseThrow()).perlt(), n + " ist still schon Sekt: " + g.stil());
            final Gebraeu s = sekt(h, g, 4, 4, 5);
            pruefe(s.stil().isPresent() && d.stile().get(s.stil().get()).perlt(), n + " ergibt " + s.stil());
            gleich(g.stil(), s.wein().perlage().grund(), "Grundwein");
        });
        final Map<String, String> erwartet = Map.of("weisswein", "sekt", "rose", "rosesekt", "rotwein", "rotsekt", "riesling", "rieslingsekt", "muskateller", "muskatsekt", "riesling_eiswein", "eissekt", "cidre", "perlcidre",
                "kirschwein", "beerensekt", "met", "perlmet");
        erwartet.forEach((n, stil) -> gleich(Optional.of(Brewmaster.id(stil)), sekt(h, alle.get(n).braue(d), 4, 4, 5).stil(), n));
        gleich(Optional.of(Brewmaster.id("cremant")), sekt(h, wein(h, "riesling"), 24, 4, 9).stil(), "Lange auf der Hefe");
        gleich(Optional.of(Brewmaster.id("petnat")), sekt(h, wein(h, "riesling"), 12, 0, 1).stil(), "Jung und trueb");
        final Gebraeu ender = new Gebraeu("wein", wein(h, "rotwein").aromen(), 12, 6, 10, 60, Optional.of("chorus"), Optional.of(Brewmaster.id("enderwein")), Optional.empty(), "Mein Name", "Test", 3, 4);
        final Gebraeu e = sekt(h, ender, 24, 4, 9);
        gleich(Optional.of(Brewmaster.id("endersekt")), e.stil(), "Enderwein");
        pruefe(e.name().equals("Mein Name") && e.braumeister().equals("Test") && e.reifetage() == 4 && e.eigenheit().equals(Optional.of("chorus")), "Name, Winzer oder Eigenheit verloren: " + e);
        h.succeed();
    }

    /** Der ganze Weg: einlegen, verkorken, ruetteln, liegen lassen, degorgieren, trinken. */
    @GameTest(template = TEMPLATE)
    public static void vomWeinZumSekt(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 170);
        Klima.erzwinge("fruehling");
        final ServerPlayer s = spieler(h, p);
        final Gebraeu g = mitGuete(wein(h, "weisswein"), 70);
        final Ruettelpult r = stelle(h, p, Inhalt.RUETTELPULT.get());
        gleich("flaschen", r.hindernis(), "Leeres Pult");
        klick(s, p, BierItem.mit(g).copyWithCount(16));
        gleich(15, s.getMainHandItem().getCount(), "Ein Klick, eine Flasche");
        s.setShiftKeyDown(true);
        klick(s, p, s.getMainHandItem());
        s.setShiftKeyDown(false);
        gleich(4, s.getMainHandItem().getCount(), "Geduckt so viele wie passen");
        gleich(12, r.flaschen().size(), "Flaschen im Pult");
        gleich(12, h.getLevel().getBlockState(p).getValue(RuettelpultBlock.FLASCHEN), "Sichtbare Flaschen");
        pruefe(!r.lager().isItemValid(0, new ItemStack(Inhalt.FLASCHE.get())) && !r.lager().isItemValid(0, BierItem.mit(Meisterbiere.alle().get("pils").braue(daten(h)))), "Leere Flasche oder Bier im Pult");
        pruefe(r.lager().isItemValid(Ruettelpult.ZUCKER, new ItemStack(Items.SUGAR)) && r.lager().isItemValid(Ruettelpult.ZUCKER, new ItemStack(Items.HONEY_BOTTLE))
                && !r.lager().isItemValid(Ruettelpult.ZUCKER, new ItemStack(Items.APPLE)), "Was als Zucker gilt");
        gleich("zucker", r.hindernis(), "Ohne Zucker");
        r.lager().setStackInSlot(Ruettelpult.ZUCKER, new ItemStack(Items.SUGAR, 5));
        gleich("hefe", r.hindernis(), "Ohne Hefe");
        r.lager().setStackInSlot(Ruettelpult.HEFE, hefe("untergaerig"));
        gleich("hefe_schwach", r.hindernis(), "Bierhefe schafft den Alkohol nicht");
        r.lager().setStackInSlot(Ruettelpult.HEFE, hefe("sekthefe"));
        r.stelle(0, 0);
        pruefe(Sektrechner.still(g, 0) == "zu_still".equals(r.hindernis()), "Zu wenig Zucker: " + r.hindernis());
        r.stelle(0, 24);
        pruefe(r.starte(s) && r.zu() && r.laeuft(), "Startet nicht: " + r.hindernis());
        gleich(2, r.lager().getStackInSlot(Ruettelpult.ZUCKER).getCount(), "Uebriger Zucker");
        pruefe(r.lager().getStackInSlot(Ruettelpult.HEFE).isEmpty(), "Hefe nicht verbraucht");
        pruefe(r.lager().extractItem(0, 1, false).isEmpty() && r.anschluss().extractItem(0, 1, false).isEmpty() && r.flaschen().size() == 12, "Verkorkte Flasche laesst sich herausnehmen");
        r.stelle(0, 2);
        gleich(24, r.regler(0), "Regler nach dem Verkorken");
        leereHand(s, p, true);
        gleich(12, r.flaschen().size(), "Degorgieren waehrend der Gaerung");

        // Abbauen und wieder aufstellen: alles bleibt in den Flaschen
        final List<ItemStack> beute = Block.getDrops(h.getLevel().getBlockState(p), h.getLevel(), p, r);
        pruefe(beute.size() == 1 && beute.getFirst().has(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA), "Beute: " + beute);
        final Ruettelpult kopie = (Ruettelpult) BlockEntity.loadStatic(p, r.getBlockState(), r.saveWithFullMetadata(h.getLevel().registryAccess()), h.getLevel().registryAccess());
        pruefe(kopie.zu() && kopie.flaschen().equals(r.flaschen()) && kopie.dauer() == r.dauer(), "Nach dem Laden veraendert");

        r.fertig();
        pruefe(r.zu() && !r.laeuft() && r.flaschen().size() == 12 && r.faellig(), "Nach der Gaerung");
        leereHand(s, p, false);
        gleich(1, r.geruettelt(), "Rechtsklick ruettelt");
        pruefe(s.containerMenu == s.inventoryMenu, "Beim Ruetteln oeffnet sich das Menue");
        gleich("geruettelt", r.hindernis(), "Zweimal am Tag");
        for (int i = 2; i <= 4; i++)
        {
            r.altere(1);
            leereHand(s, p, false);
            gleich(i, r.geruettelt(), "Geruettelt");
        }
        r.altere(1);
        gleich("klar", r.hindernis(), "Ausgeruettelt");
        h.getLevel().getServer().getCommands().performPrefixedCommand(s.createCommandSourceStack().withPermission(2), "brewmaster reife " + p.getX() + " " + p.getY() + " " + p.getZ() + " 6");
        pruefe(Math.abs(r.tage() - 10) < 0.1, "Tage auf der Hefe: " + r.tage());
        gleich(15, h.getLevel().getBlockState(p).getAnalogOutputSignal(h.getLevel(), p), "Komparator");

        leereHand(s, p, true);
        gleich(11, r.flaschen().size(), "Eine Flasche degorgiert");
        ItemStack sekt = ItemStack.EMPTY;
        for (final ItemStack i : s.getInventory().items)
        {
            sekt = i.is(Inhalt.FLASCHE.get()) ? i.copy() : sekt;
        }
        final Gebraeu x = sekt.get(Inhalt.GEBRAEU.get());
        pruefe(x != null && x.wein().perlage().da() && x.guete() == g.guete() + 6 && !x.wein().perlage().trueb(), "Sekt: " + x);
        pruefe(Wissen.von(s).stile().contains(x.stil().orElseThrow()), "Stil nicht im Braubuch");
        Pakete.waehle(s, new Pakete.Geraetewahl(Pakete.Geraetewahl.KNOPF, Ruettelpult.DEGORGIEREN, ""));
        gleich(11, r.flaschen().size(), "Knopf ohne offenes Menue");
        s.openMenu(r, p);
        final GeraetMenu menue = (GeraetMenu) s.containerMenu;
        menue.clicked(0, 0, ClickType.QUICK_MOVE, s);
        menue.clicked(1, 0, ClickType.PICKUP, s);
        menue.clicked(2, 3, ClickType.SWAP, s);
        pruefe(r.flaschen().size() == 11 && menue.getCarried().isEmpty(), "Flasche aus dem Menue genommen");
        Pakete.waehle(s, new Pakete.Geraetewahl(Pakete.Geraetewahl.KNOPF, Ruettelpult.DEGORGIEREN, ""));
        pruefe(r.flaschen().isEmpty() && !r.zu() && r.hindernis().equals("flaschen"), "Pult nicht leer");
        gleich(0, h.getLevel().getBlockState(p).getValue(RuettelpultBlock.FLASCHEN), "Sichtbare Flaschen am Ende");
        gleich(12, s.getInventory().items.stream().filter(i -> i.is(Inhalt.FLASCHE.get()) && i.get(Inhalt.GEBRAEU.get()).equals(x)).mapToInt(ItemStack::getCount).sum(), "Flaschen Sekt");
        s.closeContainer();

        final var wirkungen = Trunk.wirkungen(h.getLevel().registryAccess(), x);
        final var party = wirkungen.stream().filter(e -> e.getEffect().unwrapKey().orElseThrow().location().getPath().equals("partystarter")).findFirst();
        pruefe(party.isPresent() && party.get().getAmplifier() == 0 && party.get().getDuration() <= 20 * 60 * 2, "Partystarter: " + wirkungen);
        pruefe(Trunk.wirkungen(h.getLevel().registryAccess(), g).stream().noneMatch(e -> e.is(party.get().getEffect())), "Stiller Wein sprueht Funken");
        sekt.finishUsingItem(h.getLevel(), s);
        pruefe(s.hasEffect(party.get().getEffect()), "Wirkung fehlt");
        Klima.erzwinge(null);
        weg(h, s);
        h.succeed();
    }

    /** Rechtsklick mit leerer Hand, wahlweise geduckt. */
    private static void leereHand(final ServerPlayer s, final BlockPos p, final boolean geduckt)
    {
        final ItemStack vorher = s.getMainHandItem().copy();
        s.setShiftKeyDown(geduckt);
        klick(s, p, ItemStack.EMPTY);
        s.setShiftKeyDown(false);
        if (s.getMainHandItem().isEmpty() && !vorher.is(Inhalt.FLASCHE.get()))
        {
            s.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, vorher);
        }
    }

    /** Zu viel Druck: Nur die betroffenen Flaschen platzen, niemand kommt zu Schaden. */
    @GameTest(template = TEMPLATE)
    public static void flaschenPlatzen(final GameTestHelper h)
    {
        final BlockPos p = platz(h, 190);
        final ServerPlayer s = spieler(h, p);
        final Ruettelpult r = pult(h, p, wein(h, "cidre"), 3);
        r.lager().setStackInSlot(3, BierItem.mit(wein(h, "auslese")));
        r.lager().setStackInSlot(4, BierItem.mit(wein(h, "auslese")));
        r.stelle(0, 26);
        gleich(2, r.platzen(), "Warnung");
        pruefe(r.starte(s), "Startet nicht: " + r.hindernis());
        r.fertig();
        gleich(3, r.flaschen().size(), "Uebrige Flaschen");
        pruefe(r.zu() && s.getHealth() == s.getMaxHealth(), "Pult offen oder Spieler verletzt");
        final Ruettelpult alle = pult(h, p.above(3), wein(h, "auslese"), 2);
        alle.stelle(0, 40);
        pruefe(alle.starte(s), "Startet nicht: " + alle.hindernis());
        alle.fertig();
        pruefe(!alle.zu() && alle.flaschen().isEmpty() && "flaschen".equals(alle.hindernis()), "Pult ohne Flaschen bleibt verkorkt");
        weg(h, s);
        h.succeed();
    }

    /** Carry On hebt mit derselben Geste Bloecke auf und muss Pult und Pumpe in Ruhe lassen. */
    @GameTest(template = TEMPLATE)
    public static void carryOnLaesstStehen(final GameTestHelper h)
    {
        final TagKey<Block> t = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("carryon", "block_blacklist"));
        pruefe(Inhalt.RUETTELPULT.get().defaultBlockState().is(t) && Inhalt.PUMPE.get().defaultBlockState().is(t), "Tag fehlt");
        pruefe(Perlage.KEINE.trueb() && !Perlage.KEINE.da(), "Ohne Perlage");
        h.succeed();
    }
}
