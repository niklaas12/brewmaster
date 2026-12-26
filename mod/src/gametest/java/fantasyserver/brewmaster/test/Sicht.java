package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.client.BuchScreen;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.geraet.GeraetBlock;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.geraet.Reifefass;
import fantasyserver.brewmaster.getraenk.BierBlock;
import fantasyserver.brewmaster.getraenk.BierBlockEntity;
import fantasyserver.brewmaster.hefe.FangglasBlock;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.botanik.Botanik;
import fantasyserver.botanik.sorte.Erbgut;
import fantasyserver.botanik.sorte.Gruppe;
import fantasyserver.botanik.sorte.Sorte;
import fantasyserver.botanik.zucht.ErbgutBlockEntity;
import fantasyserver.botanik.zucht.HopfenBlock;
import fantasyserver.botanik.zucht.PflanzeBlock;
import fantasyserver.botanik.zucht.ZuchtrahmenBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * Sichtpruefung: baut in einer eigenen flachen Welt Geraete und Felder auf, oeffnet alle Bildschirme und legt Bilder unter run-client/screenshots ab.
 * Laeuft nur mit {@code -Psicht=1} (werkzeuge/sicht.sh) und unsichtbar.
 */
@EventBusSubscriber(modid = Brewmaster.MOD_ID, value = Dist.CLIENT)
public final class Sicht
{
    private static final boolean AN = !System.getProperty("brewmaster.sicht", "").isEmpty();
    private static final int Y = -60;
    private static final int NOTBREMSE = 20 * 200;

    private record Schritt(int warten, Runnable tun)
    {
    }

    private static final ArrayDeque<Schritt> PLAN = new ArrayDeque<>();
    private static boolean welt;
    private static boolean geplant;
    private static int warten;
    private static int alter;

    private Sicht()
    {
    }

    @SubscribeEvent
    public static void tick(final ClientTickEvent.Post e)
    {
        if (!AN)
        {
            return;
        }
        final Minecraft mc = Minecraft.getInstance();
        if (++alter > NOTBREMSE)
        {
            System.out.println("SICHT: Notbremse");
            mc.stop();
            return;
        }
        if (!welt)
        {
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null)
            {
                welt = true;
                final GameRules r = new GameRules();
                r.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
                r.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
                r.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
                mc.createWorldOpenFlows().createFreshLevel("sicht", new LevelSettings("sicht", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, r, WorldDataConfiguration.DEFAULT),
                        new WorldOptions(42, false, false), reg -> reg.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), mc.screen);
            }
            return;
        }
        if (mc.player == null || mc.level == null)
        {
            return;
        }
        if (!geplant)
        {
            geplant = true;
            plane(mc);
        }
        if (--warten > 0)
        {
            return;
        }
        final Schritt s = PLAN.poll();
        if (s == null)
        {
            System.out.println("SICHT: fertig");
            mc.stop();
            return;
        }
        try
        {
            s.tun().run();
        }
        catch (final RuntimeException x)
        {
            System.out.println("SICHT: Fehler " + x);
            x.printStackTrace();
        }
        warten = s.warten();
    }

    // ---------------------------------------------------------------------------------------------------- Ablauf

    private static void dann(final int warten, final Runnable r)
    {
        PLAN.add(new Schritt(warten, r));
    }

    private static void server(final int warten, final BiConsumer<ServerLevel, ServerPlayer> r)
    {
        dann(warten, () -> {
            final var s = Minecraft.getInstance().getSingleplayerServer();
            s.execute(() -> r.accept(s.overworld(), s.getPlayerList().getPlayers().getFirst()));
        });
    }

    private static void bild(final String name)
    {
        dann(2, () -> Screenshot.grab(Minecraft.getInstance().gameDirectory, name + ".png", Minecraft.getInstance().getMainRenderTarget(), c -> {
        }));
    }

    private static void maus(final double x, final double y)
    {
        final Minecraft mc = Minecraft.getInstance();
        setze("xpos", x * mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth());
        setze("ypos", y * mc.getWindow().getScreenHeight() / mc.getWindow().getGuiScaledHeight());
    }

    private static void setze(final String feld, final double wert)
    {
        try
        {
            final Field f = net.minecraft.client.MouseHandler.class.getDeclaredField(feld);
            f.setAccessible(true);
            f.setDouble(Minecraft.getInstance().mouseHandler, wert);
        }
        catch (final ReflectiveOperationException e)
        {
            throw new IllegalStateException(e);
        }
    }

    private static void bereit(final Vec3 ort, final int hoechstens)
    {
        dann(1, () -> warteAuf(ort, hoechstens));
    }

    /** Wartet, bis der Spieler angekommen und die Umgebung fertig gezeichnet ist, statt immer gleich lang. */
    private static void warteAuf(final Vec3 ort, final int hoechstens)
    {
        final Minecraft mc = Minecraft.getInstance();
        if (hoechstens > 0 && (mc.player.position().distanceTo(ort) > 0.6 || !mc.levelRenderer.hasRenderedAllSections()))
        {
            PLAN.addFirst(new Schritt(1, () -> warteAuf(ort, hoechstens - 1)));
        }
        else if (hoechstens <= 0)
        {
            System.out.println("SICHT: Umgebung nicht fertig bei " + ort);
        }
    }

    private static void hin(final double x, final double y, final double z, final float dreh, final float neigung, final boolean anzeige)
    {
        // Mit Anzeige laenger: Jade fragt den Server erst nach
        server(anzeige ? 12 : 6, (l, p) -> {
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(l, x, y, z, dreh, neigung);
        });
        bereit(new Vec3(x, y, z), 40);
        dann(anzeige ? 6 : 1, () -> Minecraft.getInstance().options.hideGui = !anzeige);
    }

    private static void plane(final Minecraft mc)
    {
        fantasyserver.brewmaster.client.Zeichner.pruefer = (t, f) -> {
            if (f < 0.8)
            {
                VERKLEINERT.merge(t, f, Math::min);
            }
        };
        if (System.getProperty("brewmaster.sicht").equals("herbarium"))
        {
            herbarium(mc);
            return;
        }
        server(5, (l, p) -> l.setDayTime(6000));
        server(30, Sicht::baue);
        server(30, (l, p) -> SichtAnlage.baue(l));
        hin(6.5, Y + 0.6, 5.5, 180, 22, false);
        bild("welt_geraete");
        hin(2.5, Y + 0.4, 3, 180, 26, false);
        bild("welt_geraete_links");
        hin(9.5, Y + 0.4, 3, 180, 26, false);
        bild("welt_geraete_rechts");
        hin(31.5, Y + 3, 5.5, 180, 32, false);
        bild("welt_felder");
        hin(18.5, Y + 0.2, 2.6, 180, 38, false);
        bild("welt_kruege");
        hin(14.5, Y + 0.8, -3.2, 180, 26, false);
        bild("welt_flaschen");
        hin(10.5, Y + 0.8, -3.2, 180, 26, false);
        bild("welt_schnaps");
        hin(-15, Y + 0.8, 3.4, 180, 24, false);
        bild("welt_brennblase");
        hin(102.5, Y + 3.5, 5, 180, 28, false);
        dann(40, () -> {
        });
        bild("anlage_kelter");
        hin(108.5, Y + 3, 4.8, 180, 22, false);
        bild("anlage_brennblase");
        hin(73.5, Y + 5, 15, 180, 24, false);
        bild("anlage_ganz");
        hin(94.5, Y + 4.5, 5.5, 180, 38, false);
        bild("anlage_ruehren");
        dann(6, () -> {
        });
        bild("anlage_ruehren_2");
        hin(70.5, Y + 2.2, 5.5, 160, 22, false);
        bild("anlage_kessel");
        hin(66.5, Y + 1.5, 4, 180, 28, false);
        bild("anlage_pumpe");
        dann(6, () -> {
        });
        bild("anlage_pumpe_2");
        hin(67.9, Y + 0.2, 2.1, 146, 32, false);
        bild("anlage_pumpe_nah");
        hin(68.6, Y + 0.6, -1.3, 137, 24, false);
        bild("anlage_getriebe");
        dann(6, () -> {
        });
        bild("anlage_getriebe_2");
        hin(81, Y + 1.5, 6.5, 180, 8, false);
        bild("anlage_keller");
        hin(68.5, Y + 3.5, -11, 15, 18, false);
        bild("anlage_antrieb");
        hin(66.5, Y, 3.2, 180, 20, true);
        bild("jade_pumpe");
        for (final int x : new int[]{62, 78, 103, 108})
        {
            final BlockPos ort = new BlockPos(x, Y + 1, 1);
            hin(x + 0.5, Y, 3.5, 180, 0, true);
            server(12, (l, p) -> l.getBlockState(ort).useWithoutItem(l, p, new BlockHitResult(Vec3.atCenterOf(ort), Direction.SOUTH, ort, false)));
            dann(3, () -> maus(0, 0));
            bild("menue_gross_" + x);
            dann(5, () -> mc.player.closeContainer());
        }
        final String[] namen = {"malztenne", "darre", "maischbottich", "sudkessel", "gaerbottich", "reifefass", "kelter", "weinfass"};
        for (int i = 0; i < namen.length; i++)
        {
            final BlockPos ort = new BlockPos(i * 2, Y, 0);
            hin(i * 2 + 0.5, Y, 2.5, 180, 40, true);
            if (i == 3 || i == 5 || i == 6)
            {
                bild("jade_" + namen[i]);
            }
            server(12, (l, p) -> l.getBlockState(ort).useWithoutItem(l, p, new BlockHitResult(Vec3.atCenterOf(ort), Direction.SOUTH, ort, false)));
            dann(3, () -> maus(0, 0));
            bild("menue_" + namen[i]);
            if (i == 3)
            {
                // Hinweise auf der Kurve und auf einer Gabe, die schon kocht
                dann(3, () -> imMenue(8 + 1 + 5, 96));
                bild("kessel_strich");
                dann(3, () -> imMenue(8 + 40, 96));
                bild("kessel_kurve");
                dann(3, () -> imMenue(16 + 27 + 8, 27));
                bild("kessel_gabe");
            }
            if (i == 7)
            {
                dann(3, () -> maus(mc.getWindow().getGuiScaledWidth() / 2.0 - 54, mc.getWindow().getGuiScaledHeight() / 2.0 + 31));
                bild("etikett_wein");
            }
            if (i == 5)
            {
                // Krug im Inventar zeigen: Etikett
                dann(3, () -> maus(mc.getWindow().getGuiScaledWidth() / 2.0 - 72, mc.getWindow().getGuiScaledHeight() / 2.0 + 31));
                bild("etikett");
            }
            dann(5, () -> mc.player.closeContainer());
        }
        // Ruettelpulte: offen mit Warnung, gaert, liegt auf der Hefe
        hin(-9.5, Y + 0.8, 3.4, 180, 24, false);
        bild("welt_pulte");
        hin(-10.5, Y + 0.3, 1.9, 200, 24, false);
        bild("welt_pult_nah");
        for (final int x : new int[]{-8, -10, -12})
        {
            final BlockPos ort = new BlockPos(x, Y, 0);
            hin(x + 0.5, Y, 2.5, 180, 40, true);
            bild("jade_pult_" + -x);
            server(12, (l, p) -> p.openMenu((GeraetBlockEntity) l.getBlockEntity(ort), ort));
            dann(3, () -> maus(0, 0));
            bild("menue_pult_" + -x);
            if (x == -12)
            {
                dann(3, () -> maus(mc.getWindow().getGuiScaledWidth() / 2.0 - 18, mc.getWindow().getGuiScaledHeight() / 2.0 + 31));
                bild("etikett_sekt");
            }
            dann(5, () -> mc.player.closeContainer());
        }
        for (final int x : new int[]{-14, -16})
        {
            final BlockPos ort = new BlockPos(x, Y, 0);
            hin(x + 0.5, Y, 2.5, 180, 40, true);
            server(12, (l, p) -> p.openMenu((GeraetBlockEntity) l.getBlockEntity(ort), ort));
            dann(3, () -> maus(0, 0));
            bild(x == -14 ? "menue_brennblase" : "menue_schnapsfass");
            if (x == -16)
            {
                dann(3, () -> maus(mc.getWindow().getGuiScaledWidth() / 2.0, mc.getWindow().getGuiScaledHeight() / 2.0 + 31));
                bild("etikett_schnaps");
            }
            dann(5, () -> mc.player.closeContainer());
        }
        for (final int x : new int[]{-2, -4})
        {
            final BlockPos ort = new BlockPos(x, Y, 0);
            hin(x + 0.5, Y, 2.5, 180, 40, true);
            server(12, (l, p) -> l.getBlockState(ort).useWithoutItem(l, p, new BlockHitResult(Vec3.atCenterOf(ort), Direction.SOUTH, ort, false)));
            dann(3, () -> maus(0, 0));
            bild(x == -2 ? "menue_honigwasser" : "menue_met_hungrig");
            if (x == -4)
            {
                dann(3, () -> maus(mc.getWindow().getGuiScaledWidth() / 2.0 - 36, mc.getWindow().getGuiScaledHeight() / 2.0 + 31));
                bild("etikett_met");
            }
            dann(5, () -> mc.player.closeContainer());
        }
        hin(30.5, Y, 1.8, 180, 45, true);
        bild("jade_pflanze");
        server(4, (l, p) -> fantasyserver.botanik.klima.Klima.erzwinge("herbst"));
        hin(38.5, Y, 1.8, 180, 30, true);
        bild("jade_rebe");
        hin(42.5, Y, 1.8, 180, 45, true);
        bild("jade_feldfrucht");
        server(4, (l, p) -> fantasyserver.botanik.klima.Klima.erzwinge(null));
        dann(3, () -> maus(0, 0));
        final Wissen halb = wissen(mc, true);
        final Wissen alles = wissen(mc, false);
        dann(4, () -> mc.setScreen(new BuchScreen(halb)));
        for (int k = 0; k < 6; k++)
        {
            final int kapitel = k;
            dann(3, () -> kapitel(kapitel));
            dann(3, () -> zeile(kapitel == 0 ? 5 : kapitel == 1 ? 3 : 1, kapitel == 1 || kapitel == 4));
            bild("buch_" + (k + 1));
        }
        dann(4, () -> mc.setScreen(new BuchScreen(alles)));
        dann(3, () -> kapitel(1));
        dann(3, () -> zeile(2, true));
        bild("buch_sorten_alles");
        // Filter und Suche
        dann(3, () -> kapitel(4));
        dann(3, () -> klick(14 + 20 * 2 + 8, 12 + 18 + 8));
        dann(3, () -> zeile(1, true));
        bild("buch_filter");
        dann(3, () -> tippe("apfel"));
        bild("buch_suche_nichts");
        dann(3, () -> klick(14 + 8, 12 + 18 + 8));
        bild("buch_suche");
        dann(3, () -> tippe("xyz"));
        bild("buch_suche_leer");
        dann(3, () -> kapitel(0));
        for (final int thema : new int[]{12, 13, 14, 15, 16, 17, 18})
        {
            dann(3, () -> {
                for (int i = 0; i < 6; i++)
                {
                    mc.screen.mouseScrolled(mc.screen.width / 2.0 - 160, mc.screen.height / 2.0, 0, -1);
                }
            });
            // Ganz unten in der Liste stehen die letzten Themen
            dann(3, () -> zeile(thema - 7, false));
            bild("buch_wein_" + (thema + 1));
        }
        // Groesste Schrift, und ein so schmales Fenster, wie Minecraft gerade noch zulaesst
        groesse(3);
        bild("buch_gross");
        dann(4, () -> {
            mc.getWindow().setGuiScale(4);
            mc.setScreen(new BuchScreen(alles));
            kapitelSchmal(4);
        });
        bild("buch_schmal");
        groesse(3);
        dann(4, () -> mc.setScreen(null));
        hin(6.5, Y, 2.5, 180, 40, true);
        final BlockPos kessel = new BlockPos(6, Y, 0);
        server(12, (l, p) -> p.openMenu((GeraetBlockEntity) l.getBlockEntity(kessel), kessel));
        dann(3, () -> maus(0, 0));
        bild("kessel_gross");
        dann(5, () -> mc.player.closeContainer());
        groesse(2);
        // Leere Geraete ohne Feuer: Jedes sagt, was ihm fehlt
        for (int i = 0; i < LEER.size(); i++)
        {
            final BlockPos ort = new BlockPos(i * 2, Y, -30);
            hin(i * 2 + 0.5, Y, -27.5, 180, 40, true);
            server(12, (l, p) -> p.openMenu((GeraetBlockEntity) l.getBlockEntity(ort), ort));
            dann(3, () -> maus(0, 0));
            bild("leer_" + i);
            if (LEER.get(i).get() == Inhalt.REIFEFASS.get())
            {
                dann(3, () -> imMenue(50, 105));
                bild("leer_grund");
            }
            dann(5, () -> mc.player.closeContainer());
        }
        dann(1, () -> KNOEPFE.forEach((gruende, breite) -> {
            for (final String g : gruende.split(" "))
            {
                fantasyserver.brewmaster.client.Zeichner.pruefer.accept("Knopf " + g, Math.min(1, breite / (double) mc.font.width(fantasyserver.brewmaster.client.GeraetScreen.grund(g, breite))));
            }
        }));
        // Was verkleinert werden musste
        dann(1, () -> {
            fantasyserver.brewmaster.client.Zeichner.pruefer = null;
            VERKLEINERT.forEach((t, f) -> System.out.println("SICHT: Schrift " + Math.round(f * 100) + " %: " + t));
        });
        dann(4, () -> mc.setScreen(null));
        if (ModList.get().isLoaded("jei"))
        {
            for (final String s : List.of("geraete", "wein", "kreuzung", "zutat"))
            {
                dann(8, () -> SichtJei.zeige(s));
                bild("jei_" + s);
            }
        }
        dann(4, () -> mc.setScreen(null));
        server(8, (l, p) -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(Inhalt.BIENENFREUND, 6000, 1));
            int i = 0;
            for (final ItemStack s : dinge(l))
            {
                if (i < 36)
                {
                    p.getInventory().setItem(i++, s);
                }
            }
        });
        dann(6, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        dann(3, () -> maus(0, 0));
        bild("gegenstaende");
        dann(4, () -> mc.setScreen(null));
        // Saatgut der Feldfruechte, die Maus steht auf der ersten Tuete
        server(8, (l, p) -> {
            p.getInventory().clearContent();
            int i = 0;
            for (final ResourceLocation id : Register.alle(l.registryAccess(), fantasyserver.botanik.inhalt.Register.FELDFRUCHT).keySet())
            {
                p.getInventory().setItem(i++, PflanzeBlock.saat(feldsaat(id), 5));
            }
        });
        dann(6, () -> mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        dann(3, () -> maus(mc.getWindow().getGuiScaledWidth() / 2.0 - 72, mc.getWindow().getGuiScaledHeight() / 2.0 + 67));
        bild("saatgut_feld");
        dann(4, () -> mc.setScreen(null));
    }

    private static final List<java.util.function.Supplier<? extends Block>> LEER = List.of(Inhalt.MALZTENNE, Inhalt.DARRE, Inhalt.MAISCHBOTTICH, Inhalt.KELTER, Inhalt.SUDKESSEL, Inhalt.GAERBOTTICH, Inhalt.REIFEFASS,
            Inhalt.RUETTELPULT, Inhalt.BRENNBLASE);
    /** Gruende, die auf dem Startknopf stehen koennen, und wie viel Platz sie dort haben. */
    private static final Map<String, Integer> KNOEPFE = Map.of("korn wasser", 190, "brennstoff roestgut", 154, "schuettung voll waerme wasser obst", 140, "vergoren wuerze", 126,
            "flaschen geruettelt hefe hefe_schwach klar zu_still zucker", 102, "gekocht waerme wuerze holz_da jungbier zugabe zugaben_voll alkohol gebrannt kuehlwasser vergorenes zu_wenig", 80);
    private static final Map<String, Double> VERKLEINERT = new java.util.TreeMap<>();

    private static void groesse(final int stufe)
    {
        dann(4, () -> {
            Minecraft.getInstance().options.guiScale().set(stufe);
            Minecraft.getInstance().resizeDisplay();
        });
    }

    private static int buchhoehe()
    {
        return Math.min(BuchScreen.HOEHE, Minecraft.getInstance().screen.height - 21);
    }

    /** Klick ins Braubuch, gemessen von seiner linken oberen Ecke. */
    private static void klick(final double x, final double y)
    {
        final Minecraft mc = Minecraft.getInstance();
        mc.screen.mouseClicked((mc.screen.width - BuchScreen.BREITE) / 2.0 + x, (mc.screen.height - buchhoehe()) / 2 + 7 + y, 0);
    }

    private static void kapitel(final int nummer)
    {
        klick(24 + nummer * (BuchScreen.BREITE / 6), -8);
    }

    private static void kapitelSchmal(final int nummer)
    {
        final Minecraft mc = Minecraft.getInstance();
        final int breite = mc.screen.width - 8;
        final int hoehe = mc.screen.height - 21;
        mc.screen.mouseClicked(4 + 20 + nummer * (breite / 6), (mc.screen.height - hoehe) / 2 + 7 - 8, 0);
    }

    private static void zeile(final int nummer, final boolean filter)
    {
        klick(60, (filter ? 52 : 30) + 5 + 14 * nummer);
    }

    /** Leert das Suchfeld und tippt, ohne es vorher anzuklicken. */
    private static void tippe(final String text)
    {
        final Minecraft mc = Minecraft.getInstance();
        // Das erste Zeichen holt das Suchfeld, erst dann loescht die Ruecktaste
        mc.screen.charTyped('x', 0);
        for (int i = 0; i < 20; i++)
        {
            mc.screen.keyPressed(259, 0, 0);
        }
        text.chars().forEach(c -> mc.screen.charTyped((char) c, 0));
    }

    /** Maus im Geraetemenue, gemessen von seiner linken oberen Ecke. */
    private static void imMenue(final double x, final double y)
    {
        final Minecraft mc = Minecraft.getInstance();
        maus((mc.screen.width - fantasyserver.brewmaster.geraet.GeraetMenu.BREITE) / 2.0 + x, (mc.screen.height - fantasyserver.brewmaster.geraet.GeraetMenu.HOEHE) / 2.0 + y);
    }

    /** Nur das Herbarium von Botanik: jede Familie, jede Art von Seite, schmales Fenster und grosse Schrift. */
    private static void herbarium(final Minecraft mc)
    {
        fantasyserver.botanik.client.HerbariumScreen.pruefer = (t, f) -> VERKLEINERT.merge(t, f, Math::min);
        final var alle = fantasyserver.botanik.herbarium.Seiten.von(mc.level.registryAccess());
        // Erst wenn die Welt steht
        dann(40, () -> {
        });
        dann(4, () -> mc.setScreen(herbar(1)));
        dann(3, () -> maus(0, 0));
        blatt("a_titel", null);
        blatt("a_inhalt", Botanik.id("inhalt"));
        for (final String s : List.of("familie/korbbluetler", "familie/feldfruechte", "pflanze", "feld/karotte", "sorte/riesling", "sorte/gerste", "sorte/zitronenmelisse"))
        {
            if (s.equals("pflanze"))
            {
                // Vier Pflanzen mit steigendem Wissen
                alle.kapitel().get(1).seiten().stream().limit(4).forEach(x -> blatt("a_" + x.id().getPath(), x.key()));
            }
            else
            {
                blatt("a_" + s.replace('/', '_'), Botanik.id(s.startsWith("familie/") ? s.substring(8) : s));
            }
        }
        dann(4, () -> mc.setScreen(herbar(0)));
        blatt("b_titel_gold", null);
        for (final var k : alle.kapitel())
        {
            blatt("b_" + k.id().getPath(), k.id());
            blatt("c_" + k.id().getPath(), k.seiten().get(k.seiten().size() / 2).key());
        }
        groesse(3);
        dann(4, () -> mc.setScreen(herbar(0)));
        blatt("d_gross", alle.kapitel().getFirst().id());
        dann(4, () -> {
            mc.getWindow().setGuiScale(4);
            mc.setScreen(herbar(0));
        });
        blatt("d_schmal", alle.kapitel().getFirst().id());
        blatt("d_schmal_seite", alle.kapitel().getFirst().seiten().getFirst().key());
        blatt("d_schmal_inhalt", Botanik.id("inhalt"));
        dann(1, () -> VERKLEINERT.forEach((t, f) -> System.out.println("SICHT: Schrift " + Math.round(f * 100) + " %: " + t)));
    }

    private static void blatt(final String name, final ResourceLocation ziel)
    {
        if (ziel != null)
        {
            dann(2, () -> ((fantasyserver.botanik.client.HerbariumScreen) Minecraft.getInstance().screen).zeige(ziel));
        }
        bild(name);
    }

    /** @param lueckig 0: alles bekannt, 1: reihum unbekannt, entdeckt, gepresst, erforscht */
    private static fantasyserver.botanik.client.HerbariumScreen herbar(final int lueckig)
    {
        final Map<ResourceLocation, Integer> m = new java.util.HashMap<>();
        int i = 0;
        for (final var k : fantasyserver.botanik.herbarium.Seiten.von(Minecraft.getInstance().level.registryAccess()).kapitel())
        {
            for (final var s : k.seiten())
            {
                m.put(s.key(), lueckig == 0 ? 7 : new int[]{0, 1, 3, 7}[i++ % 4]);
            }
        }
        return new fantasyserver.botanik.client.HerbariumScreen(new fantasyserver.botanik.herbarium.Herbariumwissen(m), java.util.Optional.of(Botanik.id("titel")));
    }

    private static Wissen wissen(final Minecraft mc, final boolean halb)
    {
        final var reg = mc.level.registryAccess();
        return new Wissen(teil(Register.alle(reg, Register.SORTE), halb), teil(Register.alle(reg, Register.HEFE), halb),
                teil(Register.alle(reg, Register.ZUTAT), halb).stream().map(i -> i.withPrefix("zutat/")).toList(), teil(Register.alle(reg, Register.STIL), halb), List.of(sud(reg, "ipa").rezept().mitName("Sommerabend", "Niemand"), Meisterbiere.weine().get("barrique").vergoren(daten(reg)).rezept()));
    }

    private static List<ResourceLocation> teil(final Map<ResourceLocation, ?> m, final boolean halb)
    {
        final List<ResourceLocation> l = new ArrayList<>();
        int i = 0;
        for (final ResourceLocation r : m.keySet())
        {
            if (!halb || i++ % 2 == 0)
            {
                l.add(r);
            }
        }
        return l;
    }

    private static Sud sud(final net.minecraft.core.RegistryAccess reg, final String bier)
    {
        return Meisterbiere.alle().get(bier).vergoren(daten(reg));
    }

    private static Mischung.Daten daten(final net.minecraft.core.RegistryAccess reg)
    {
        return Mischung.Daten.aus(Register.alle(reg, Register.BRAUPROFIL), Register.alle(reg, Register.ZUTAT), Register.alle(reg, Register.HEFE), Register.alle(reg, Register.STIL));
    }

    // ---------------------------------------------------------------------------------------------------- Aufbau

    private static GeraetBlockEntity geraet(final ServerLevel l, final int x, final Block b)
    {
        final BlockPos p = new BlockPos(x, Y, 0);
        l.setBlock(p.below(), (b == Inhalt.RUETTELPULT.get() ? Blocks.STONE_BRICKS : Blocks.CAMPFIRE).defaultBlockState(), 3);
        l.setBlock(p, b.defaultBlockState().setValue(GeraetBlock.RICHTUNG, Direction.SOUTH), 3);
        return (GeraetBlockEntity) l.getBlockEntity(p);
    }

    private static ItemStack ware(final net.minecraft.world.level.ItemLike i, final fantasyserver.brewmaster.zutat.Ware w, final int zahl)
    {
        final ItemStack s = new ItemStack(i, zahl);
        s.set(Inhalt.WARE.get(), w);
        return s;
    }

    private static ItemStack bier(final ServerLevel l, final String name)
    {
        final ItemStack s = new ItemStack(Inhalt.BIER.get());
        s.set(Inhalt.GEBRAEU.get(), Meisterbiere.alle().get(name).braue(daten(l.registryAccess())));
        return s;
    }

    private static ItemStack wein(final ServerLevel l, final String name)
    {
        return fantasyserver.brewmaster.getraenk.BierItem.mit(Meisterbiere.weine().get(name).braue(daten(l.registryAccess())));
    }

    private static ItemStack sekt(final ServerLevel l, final String name)
    {
        final Mischung.Daten d = daten(l.registryAccess());
        return fantasyserver.brewmaster.getraenk.BierItem.mit(fantasyserver.brewmaster.gebraeu.Sektrechner.fertig(Meisterbiere.weine().get(name).braue(d), 24, d.hefen().get(Brewmaster.id("sekthefe")), 1, 4, 7,
                d.stile()));
    }

    /** Ruettelpult mit diesen Weinen. */
    private static fantasyserver.brewmaster.geraet.Ruettelpult pult(final ServerLevel l, final int x, final int zucker, final String... weine)
    {
        final var r = (fantasyserver.brewmaster.geraet.Ruettelpult) geraet(l, x, Inhalt.RUETTELPULT.get());
        for (int i = 0; i < weine.length; i++)
        {
            r.lager().setStackInSlot(i, wein(l, weine[i]));
        }
        r.lager().setStackInSlot(fantasyserver.brewmaster.geraet.Ruettelpult.ZUCKER, new ItemStack(Items.SUGAR, 8));
        r.lager().setStackInSlot(fantasyserver.brewmaster.geraet.Ruettelpult.HEFE, Hefen.stack(new Hefeprobe(Brewmaster.id("sekthefe"), 1), 2));
        r.stelle(0, zucker);
        return r;
    }

    private static List<ItemStack> dinge(final ServerLevel l)
    {
        final List<ItemStack> d = new ArrayList<>();
        for (final String s : List.of("roggen", "hirse", "cascade", "schafgarbe", "wacholder", "ingwer", "himbeere", "holunder"))
        {
            d.add(PflanzeBlock.saat(Erbgut.standard(Botanik.id(s)), 5));
            d.add(PflanzeBlock.ernte(l.registryAccess(), Erbgut.standard(Botanik.id(s)), 5));
        }
        final Erbgut riesling = new Erbgut(Botanik.id("riesling"), java.util.Optional.empty(), 6, 6, 6, 6);
        for (final fantasyserver.botanik.sorte.Lese x : fantasyserver.botanik.sorte.Lese.values())
        {
            d.add(PflanzeBlock.ernte(l.registryAccess(), riesling, x, 5));
        }
        d.add(ware(Inhalt.GRUENMALZ.get(), Mischung.roh("sorte/gerste", 2).gekeimt(240), 9));
        for (final int t : new int[]{80, 130, 160, 210})
        {
            d.add(ware(Inhalt.MALZ.get(), Mischung.malz("gerste", 2, t, 420), 9));
        }
        d.add(Hefen.stack(new Hefeprobe(Brewmaster.id("klosterhefe"), 3), 1));
        d.add(bier(l, "pils"));
        d.add(bier(l, "stout"));
        d.add(wein(l, "rotwein"));
        d.add(wein(l, "weisswein"));
        d.add(wein(l, "rose"));
        d.add(sekt(l, "riesling"));
        d.add(new ItemStack(Inhalt.SUDKANNE.get()));
        d.add(new ItemStack(Inhalt.KUEHLAUFSATZ.get()));
        d.add(new ItemStack(Inhalt.HEIZAUFSATZ.get()));
        d.add(new ItemStack(Inhalt.REZEPTKARTE.get()));
        d.add(new ItemStack(Inhalt.BRAUBUCH.get()));
        for (final Block b : List.<Block>of(Inhalt.KESSELBLECH.get(), Inhalt.ROHR.get(), Inhalt.VENTIL.get(), Inhalt.PUMPE.get(), Inhalt.WELLE.get(), Inhalt.GETRIEBE.get(), Inhalt.WASSERRAD.get(), Inhalt.STIRLINGMOTOR.get()))
        {
            d.addFirst(new ItemStack(b));
        }
        for (final Block b : List.<Block>of(fantasyserver.botanik.inhalt.Inhalt.ZUCHTRAHMEN.get(), Inhalt.MALZTENNE.get(), Inhalt.DARRE.get(), Inhalt.MAISCHBOTTICH.get(), Inhalt.SUDKESSEL.get(), Inhalt.GAERBOTTICH.get(), Inhalt.REIFEFASS.get(), Inhalt.KELTER.get(), Inhalt.RUETTELPULT.get(), Inhalt.FANGGLAS.get()))
        {
            d.addFirst(new ItemStack(b));
        }
        return d;
    }

    private static void baue(final ServerLevel l, final ServerPlayer p)
    {
        final var reg = l.registryAccess();
        final GeraetBlockEntity tenne = geraet(l, 0, Inhalt.MALZTENNE.get());
        tenne.lager().setStackInSlot(0, new ItemStack(Items.WHEAT, 32));
        tenne.fuelleWasser();
        tenne.starte(p);
        final GeraetBlockEntity darre = geraet(l, 2, Inhalt.DARRE.get());
        darre.lager().setStackInSlot(0, ware(Inhalt.GRUENMALZ.get(), Mischung.roh("sorte/gerste", 2).gekeimt(240), 20));
        darre.lager().setStackInSlot(1, new ItemStack(Items.COAL, 8));
        darre.stelle(0, 142);
        darre.stelle(1, 450);
        final GeraetBlockEntity maische = geraet(l, 4, Inhalt.MAISCHBOTTICH.get());
        maische.lager().setStackInSlot(0, ware(Inhalt.MALZ.get(), Mischung.malz("gerste", 2, 85, 300), 14));
        maische.lager().setStackInSlot(1, ware(Inhalt.MALZ.get(), Mischung.malz("gerste", 2, 200, 420), 3));
        maische.lager().setStackInSlot(2, new ItemStack(Items.PUMPKIN, 4));
        maische.fuelleWasser();
        final Sud wuerze = Meisterbiere.alle().get("helles").vergoren(daten(reg));
        final GeraetBlockEntity kessel = geraet(l, 6, Inhalt.SUDKESSEL.get());
        kessel.giesseEin(new Sud(Sud.WUERZE, 12, 0.7F, wuerze.aromen(), 0, 11, 60, 0, 0, 0, wuerze.rezept()), 8, p);
        kessel.lager().setStackInSlot(0, PflanzeBlock.ernte(l.registryAccess(), Erbgut.standard(Botanik.id("cascade")), 6));
        kessel.lager().setStackInSlot(1, PflanzeBlock.ernte(l.registryAccess(), Erbgut.standard(Botanik.id("cascade")), 8));
        kessel.lager().setStackInSlot(2, new ItemStack(Items.HONEY_BOTTLE, 2));
        kessel.stelle(0, 100);
        kessel.stelle(1, 300);
        kessel.stelle(2, 78);
        kessel.stelle(3, 120);
        kessel.starte(p);
        final GeraetBlockEntity gaer = geraet(l, 8, Inhalt.GAERBOTTICH.get());
        gaer.giesseEin(new Sud(Sud.WUERZE, 12, 0.7F, wuerze.aromen(), 20, 11, 60, 0, 0, 0, wuerze.rezept()), 8, p);
        gaer.lager().setStackInSlot(0, Hefen.stack(new Hefeprobe(Brewmaster.id("weizenhefe"), 3), 1));
        gaer.lager().setStackInSlot(6, PflanzeBlock.ernte(l.registryAccess(), Erbgut.standard(Botanik.id("himbeere")), 5));
        gaer.lager().setStackInSlot(8, new ItemStack(Inhalt.KUEHLAUFSATZ.get()));
        final Reifefass fass = (Reifefass) geraet(l, 10, Inhalt.REIFEFASS.get());
        fass.giesseEin(sud(reg, "ipa"), 8, p);
        fass.lager().setStackInSlot(0, new ItemStack(Items.CHERRY_LOG));
        fass.benenne("Sommerabend");
        p.getInventory().setItem(9, bier(l, "ipa"));
        p.getInventory().setItem(10, wein(l, "barrique"));
        p.getInventory().setItem(11, fantasyserver.brewmaster.getraenk.BierItem.mit(Meisterbiere.mete().get("melomel").braue(daten(reg))));
        p.getInventory().setItem(12, sekt(l, "riesling"));
        p.getInventory().setItem(13, fantasyserver.brewmaster.getraenk.BierItem.mit(Meisterbiere.braende().get("gin").braue(daten(reg))));
        pult(l, -8, 26, "weisswein", "weisswein", "riesling", "rose", "auslese");
        pult(l, -10, 24, "weisswein", "weisswein", "weisswein", "rose", "rose", "rose", "rotwein", "rotwein", "rotwein").starte(p);
        final var liegt = pult(l, -12, 24, "weisswein", "riesling", "rose", "rotwein", "cidre", "kirschwein", "weisswein", "riesling", "rose", "rotwein", "cidre", "kirschwein");
        liegt.starte(p);
        liegt.fertig();
        for (int i = 0; i < 2; i++)
        {
            liegt.starte(p);
            liegt.altere(1.6);
        }
        final GeraetBlockEntity honig = geraet(l, -2, Inhalt.MAISCHBOTTICH.get());
        honig.fuelleWasser();
        honig.lager().setStackInSlot(0, new ItemStack(Items.HONEY_BOTTLE, 16));
        final GeraetBlockEntity met = geraet(l, -4, Inhalt.GAERBOTTICH.get());
        met.giesseEin(fantasyserver.brewmaster.gebraeu.Braurechner.maische(List.of(new fantasyserver.brewmaster.gebraeu.Braurechner.Schuettung(Mischung.verarbeitet(daten(reg), Mischung.roh("zutat/honig", 2)), 2, 16)), 60, 480), 8, p);
        met.lager().setStackInSlot(0, Hefen.stack(new Hefeprobe(Brewmaster.id("weinhefe"), 2), 1));
        met.lager().setStackInSlot(8, new ItemStack(Inhalt.HEIZAUFSATZ.get()));
        met.stelle(0, 30);
        final GeraetBlockEntity kelter = geraet(l, 12, Inhalt.KELTER.get());
        kelter.lager().setStackInSlot(0, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ResourceLocation.parse("vinery:red_grape")), 22));
        kelter.lager().setStackInSlot(1, new ItemStack(Items.SWEET_BERRIES, 6));
        final Reifefass weinfass = (Reifefass) geraet(l, 14, Inhalt.REIFEFASS.get());
        weinfass.giesseEin(Meisterbiere.weine().get("rotwein").vergoren(daten(reg)), 8, p);
        weinfass.altere(6);
        // Flaschen auf Holz und im Weinregal, abseits hinter den Geraeten
        for (int i = 0; i < 3; i++)
        {
            final BlockPos k = new BlockPos(13 + i, Y, -6);
            l.setBlock(k, Blocks.OAK_PLANKS.defaultBlockState(), 3);
            l.setBlock(k.above(), Inhalt.WEINFLASCHE.get().defaultBlockState().setValue(BierBlock.KRUEGE, i + 1).setValue(BierBlock.RICHTUNG, Direction.SOUTH), 3);
            for (final String s : List.of("rotwein", "weisswein", "rose").subList(0, i + 1))
            {
                ((BierBlockEntity) l.getBlockEntity(k.above())).stelle(wein(l, s));
            }
        }
        final GeraetBlockEntity brennt = geraet(l, -14, Inhalt.BRENNBLASE.get());
        l.setBlock(new BlockPos(-14, Y - 1, 0), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        brennt.giesseEin(Meisterbiere.weine().get("weisswein").vergoren(daten(reg)), 8, p);
        brennt.fuelleWasser();
        final Reifefass schnapsfass = (Reifefass) geraet(l, -16, Inhalt.REIFEFASS.get());
        schnapsfass.giesseEin(Meisterbiere.braende().get("whisky").gebrannt(daten(reg)), 4, p);
        schnapsfass.lager().setStackInSlot(0, new ItemStack(Items.OAK_LOG));
        schnapsfass.starte(p);
        schnapsfass.altere(17);
        for (int i = 0; i < 3; i++)
        {
            final BlockPos k = new BlockPos(9 + i, Y, -6);
            l.setBlock(k, Blocks.OAK_PLANKS.defaultBlockState(), 3);
            l.setBlock(k.above(), Inhalt.SCHNAPSBLOCK.get().defaultBlockState().setValue(BierBlock.KRUEGE, i + 1).setValue(BierBlock.RICHTUNG, Direction.SOUTH), 3);
            for (final String s : List.of("gin", "whisky", "fruchtlikoer").subList(0, i + 1))
            {
                ((BierBlockEntity) l.getBlockEntity(k.above())).stelle(fantasyserver.brewmaster.getraenk.BierItem.mit(Meisterbiere.braende().get(s).braue(daten(reg))));
            }
        }
        final BlockPos regal = new BlockPos(16, Y, -6);
        l.setBlock(regal, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(ResourceLocation.parse("vinery:oak_wine_rack_small")).defaultBlockState().setValue(GeraetBlock.RICHTUNG, Direction.SOUTH), 3);
        for (int i = 0; i < 4; i++)
        {
            ((net.satisfy.foundation.storage.StorageBlockEntity) l.getBlockEntity(regal)).setStack(i, wein(l, "rotwein"));
        }

        for (int i = 0; i < 3; i++)
        {
            final BlockPos k = new BlockPos(16 + i, Y, 0);
            l.setBlock(k, Blocks.OAK_PLANKS.defaultBlockState(), 3);
            l.setBlock(k.above(), Inhalt.BIERKRUG.get().defaultBlockState().setValue(BierBlock.KRUEGE, i + 1).setValue(BierBlock.RICHTUNG, Direction.SOUTH), 3);
            final BierBlockEntity b = (BierBlockEntity) l.getBlockEntity(k.above());
            for (final String s : List.of("stout", "helles", "ipa").subList(0, i + 1))
            {
                b.stelle(bier(l, s));
            }
            l.setBlock(new BlockPos(20 + i, Y, 0), Inhalt.FANGGLAS.get().defaultBlockState().setValue(FangglasBlock.STAND, i + 1), 3);
        }
        for (int i = 0; i < LEER.size(); i++)
        {
            l.setBlock(new BlockPos(i * 2, Y, -30), LEER.get(i).get().defaultBlockState().setValue(GeraetBlock.RICHTUNG, Direction.SOUTH), 3);
        }
        felder(l);
    }

    private static Erbgut feldsaat(final ResourceLocation id)
    {
        return new Erbgut(id, java.util.Optional.empty(), 7, 9, 3, 3, true);
    }

    private static void felder(final ServerLevel l)
    {
        final BlockPos karotte = new BlockPos(42, Y, 0);
        l.setBlock(karotte.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7), 2);
        l.setBlock(karotte, ((CropBlock) Blocks.CARROTS).getStateForAge(7), 2);
        fantasyserver.botanik.feld.Erbgutkarte.setze(l, karotte, feldsaat(Botanik.id("karotte")));
        final Map<ResourceLocation, Sorte> alle = Register.alle(l.registryAccess(), Register.SORTE);
        int spalte = 24;
        for (final String s : List.of("weizen", "roggen", "schwarzgerste", "hafer", "mais", "hirse", "schafgarbe", "wacholder", "ingwer", "himbeere", "holunder", "cascade", "saazer", "spaetburgunder", "riesling"))
        {
            for (int reihe = 0; reihe < 3; reihe++)
            {
                pflanze(l, new BlockPos(spalte, Y, -reihe * 2), Botanik.id(s), alle.get(Botanik.id(s)), new int[]{7, 5, 2}[reihe]);
            }
            spalte++;
        }
        for (int i = 0; i < 9; i++)
        {
            final String w = List.of("hirse", "buchweizen", "koriander", "wacholder", "gagel", "schafgarbe", "waldmeister", "ingwer", "holunder").get(i);
            l.setBlock(new BlockPos(24 + i, Y, -7), net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(Botanik.id("wild_" + w)).defaultBlockState(), 2);
        }
        for (int i = 0; i < 4; i++)
        {
            final BlockPos r = new BlockPos(33 + i, Y, -7);
            l.setBlock(r, fantasyserver.botanik.inhalt.Inhalt.ZUCHTRAHMEN.get().defaultBlockState().setValue(ZuchtrahmenBlock.STAND, i), 2);
            ((ErbgutBlockEntity) l.getBlockEntity(r)).setze(i == 0 ? null : Erbgut.standard(Botanik.id("roggen")));
        }
    }

    private static void pflanze(final ServerLevel l, final BlockPos p, final ResourceLocation id, final Sorte s, final int alter)
    {
        final PflanzeBlock b = fantasyserver.botanik.inhalt.Inhalt.pflanze(s.gruppe());
        l.setBlock(p.below(), Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7), 2);
        final BlockState st = b.gesaet(s).setValue(CropBlock.AGE, alter);
        l.setBlock(p, st, 2);
        ((ErbgutBlockEntity) l.getBlockEntity(p)).setze(Erbgut.standard(id));
        if (s.gruppe() == Gruppe.HOPFEN || s.gruppe() == Gruppe.TRAUBE)
        {
            l.setBlock(p.above(), st.setValue(HopfenBlock.SEIL, true), 2);
            ((ErbgutBlockEntity) l.getBlockEntity(p.above())).setze(Erbgut.standard(id));
        }
    }
}
