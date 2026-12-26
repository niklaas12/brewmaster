package fantasyserver.brewmaster.client;

import fantasyserver.botanik.Botanik;
import fantasyserver.botanik.sorte.Sorten;
import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.gebraeu.Darrrechner;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.geraet.Anzeige;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.getraenk.BierBlockEntity;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.hefe.Hefestamm;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.brewmaster.zutat.Ware;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import javax.annotation.Nullable;

/** Nur auf dem Client: Bildschirme, Farben von Malz, Hefe und Bier. */
@Mod(value = Brewmaster.MOD_ID, dist = Dist.CLIENT)
public final class BrewmasterClient
{
    private static final int WEISS = 0xFFFFFFFF;
    private static final int GRUEN = 0x6FA83A;
    private static final int LEER = 0x2C1C12;
    private static final int WASSER = 0x3F76E4;
    private static final int WEIN = 0x7A1E38;
    public BrewmasterClient(final IEventBus bus)
    {
        bus.addListener((RegisterMenuScreensEvent e) -> e.register(Inhalt.GERAET_MENU.get(), GeraetScreen::new));
        bus.addListener(BrewmasterClient::bloecke);
        bus.addListener(BrewmasterClient::gegenstaende);
        bus.addListener(AnlageBilder::modelle);
        bus.addListener(AnlageBilder::zeichner);
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(BrewmasterClient::formen));
        NeoForge.EVENT_BUS.addListener(BrewmasterClient::ernte);
    }

    @Nullable
    private static HolderLookup.Provider register()
    {
        final Minecraft mc = Minecraft.getInstance();
        return mc.level == null ? null : mc.level.registryAccess();
    }

    private static int deckend(final int rgb)
    {
        return 0xFF000000 | rgb;
    }

    // ---------------------------------------------------------------------------------------------------- Bloecke

    private static void bloecke(final RegisterColorHandlersEvent.Block e)
    {
        e.register((s, l, p, i) -> i >= 0 && l != null && p != null && l.getBlockEntity(p) instanceof BierBlockEntity b && i < b.kruege().size() ? bier(b.kruege().get(i)) : WEISS, Inhalt.BIERKRUG.get());
        // Weinregale von Vinery zeichnen den Block ohne Welt, dort gilt eine uebliche Weinfarbe
        e.register((s, l, p, i) -> i < 0 ? WEISS : l != null && p != null && l.getBlockEntity(p) instanceof BierBlockEntity b && i < b.kruege().size() ? bier(b.kruege().get(i)) : deckend(WEIN),
                Inhalt.WEINFLASCHE.get(), Inhalt.SCHNAPSBLOCK.get());
        e.register((s, l, p, i) -> {
            final var f = i >= 0 && l != null && p != null && l.getBlockEntity(p) instanceof fantasyserver.brewmaster.geraet.Ruettelpult r ? r.flaschen() : java.util.List.<Gebraeu>of();
            return i < 0 ? WEISS : i < f.size() ? deckend(f.get(i).rgb()) : deckend(WEIN);
        }, Inhalt.RUETTELPULT.get());
        e.register(BrewmasterClient::geraet, Inhalt.MAISCHBOTTICH.get(), Inhalt.SUDKESSEL.get(), Inhalt.GAERBOTTICH.get(), Inhalt.KELTER.get(), Inhalt.BRENNBLASE.get());
    }

    /** Fluessigkeit im Geraet: Sud in seiner Farbe, Wasser oder dunkler Boden. */
    private static int geraet(final BlockState s, @Nullable final BlockAndTintGetter l, @Nullable final BlockPos p, final int i)
    {
        if (i != 0)
        {
            return WEISS;
        }
        if (l == null || p == null || !(l.getBlockEntity(p) instanceof GeraetBlockEntity g))
        {
            return deckend(LEER);
        }
        return deckend(g.sud() != null ? g.sud().rgb() : g.wasser() > 0 ? WASSER : LEER);
    }

    // ---------------------------------------------------------------------------------------------------- Gegenstaende

    private static int bier(final ItemStack s)
    {
        final Gebraeu g = s.get(Inhalt.GEBRAEU.get());
        return deckend(g != null ? g.rgb() : s.is(Inhalt.SCHNAPS.get()) ? fantasyserver.brewmaster.gebraeu.Brennwerte.rgb(2, 0) : s.is(Inhalt.FLASCHE.get()) ? WEIN : Darrrechner.rgb(12));
    }

    private static void gegenstaende(final RegisterColorHandlersEvent.Item e)
    {
        e.register((s, i) -> i == 0 ? malz(s) : WEISS, Inhalt.GRUENMALZ.get(), Inhalt.MALZ.get(), Inhalt.ROESTGUT.get());
        e.register((s, i) -> i == 1 ? hefe(s) : WEISS, Inhalt.HEFE.get());
        e.register((s, i) -> {
            final Sud x = s.get(Inhalt.SUD.get());
            return i == 1 ? deckend(x == null ? LEER : x.rgb()) : WEISS;
        }, Inhalt.SUDKANNE.get());
        e.register((s, i) -> i == 1 ? bier(s) : WEISS, Inhalt.BIER.get(), Inhalt.FLASCHE.get(), Inhalt.SCHNAPS.get());
        e.register((s, i) -> i == 0 ? deckend(0xD9CC7A) : WEISS, Inhalt.RUETTELPULT.get());
        e.register((s, i) -> i == 0 ? deckend(LEER) : WEISS, Inhalt.MAISCHBOTTICH.get(), Inhalt.SUDKESSEL.get(), Inhalt.GAERBOTTICH.get(), Inhalt.KELTER.get(), Inhalt.BRENNBLASE.get());
    }

    private static int malz(final ItemStack s)
    {
        final Ware w = s.get(Inhalt.WARE.get());
        final HolderLookup.Provider r = register();
        if (w == null || r == null)
        {
            return deckend(0xE8D08A);
        }
        final int farbe = Darrrechner.rgb(Zutaten.von(r).verarbeitet(w).profil().ebc() * 0.6);
        // Gruenmalz ist noch nicht gedarrt und schimmert gruen
        return deckend(w.roestung().isEmpty() ? Darrrechner.misch(farbe, GRUEN, 0.35) : farbe);
    }

    private static int hefe(final ItemStack s)
    {
        final Hefeprobe h = s.get(Inhalt.HEFEPROBE.get());
        final HolderLookup.Provider r = register();
        final Hefestamm x = h == null || r == null ? null : Register.alle(r, Register.HEFE).get(h.stamm());
        return x == null ? WEISS : deckend(x.farbe());
    }

    private static void formen()
    {
        ItemProperties.register(Inhalt.FLASCHE.get(), Brewmaster.id("perlt"), (s, l, e, z) -> s.has(Inhalt.GEBRAEU.get()) && s.get(Inhalt.GEBRAEU.get()).wein().perlage().da() ? 1 : 0);
        ItemProperties.register(Inhalt.SUDKANNE.get(), Brewmaster.id("voll"), (s, l, e, z) -> s.has(Inhalt.SUD.get()) ? 1 : 0);
        ItemProperties.register(Inhalt.REZEPTKARTE.get(), Brewmaster.id("voll"), (s, l, e, z) -> s.has(Inhalt.REZEPT.get()) ? 1 : 0);
    }

    /** Unter der Ernte aus Botanik steht, was sie im Sud bewirkt. Gekaufte Ware bleibt ohne Zusatz. */
    private static void ernte(final ItemTooltipEvent e)
    {
        final ItemStack s = e.getItemStack();
        final HolderLookup.Provider r = register();
        if (r == null || s.has(Inhalt.WARE.get()) || !s.has(fantasyserver.botanik.inhalt.Inhalt.GUETE.get()) && !BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals(Botanik.MOD_ID))
        {
            return;
        }
        final Zutaten z = Zutaten.von(r);
        z.ware(s).filter(w -> Sorten.alsSorte(w.quelle()).isPresent()).map(z::verarbeitet).ifPresent(x -> {
            e.getToolTip().add(Anzeige.farbe(x.profil().ebc()));
            e.getToolTip().add(Anzeige.aromen(x.profil().aromen().prozent(), 3));
        });
    }
}
