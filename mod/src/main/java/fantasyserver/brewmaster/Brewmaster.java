package fantasyserver.brewmaster;

import com.mojang.logging.LogUtils;
import fantasyserver.brewmaster.befehl.BrewmasterBefehl;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Pakete;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import org.slf4j.Logger;

/** Braumeister: freies Brauen mit eigenen Sorten, Malz, Hopfen und Hefe, aufgebaut auf den LetsDo-Mods. */
@Mod(Brewmaster.MOD_ID)
public final class Brewmaster
{
    public static final String MOD_ID = "brewmaster";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Brewmaster(final IEventBus modBus, final ModContainer container)
    {
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        Register.register(modBus);
        Inhalt.register(modBus);
        modBus.addListener(Pakete::register);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent e) -> Zutaten.vergessen());
        // Geducktes Klicken mit einem Gegenstand ueberspringt sonst den Block: So geht der ganze Stapel ins Geraet
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock e) -> {
            final var s = e.getLevel().getBlockState(e.getPos());
            if (e.getEntity().isSecondaryUseActive() && s.getBlock() instanceof fantasyserver.brewmaster.geraet.GeraetBlock b)
            {
                final var g = b.geraet(e.getLevel(), e.getPos(), s);
                if (g != null && b.wirktDirekt(e.getItemStack(), g))
                {
                    e.setUseBlock(net.neoforged.neoforge.common.util.TriState.TRUE);
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(fantasyserver.brewmaster.getraenk.Nachwirkung::bieneZielt);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent e) -> BrewmasterBefehl.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> Wissen.zieheUm(e.getEntity()));
        NeoForge.EVENT_BUS.addListener((ItemEntityPickupEvent.Post e) -> Wissen.aufgehoben(e.getPlayer(), e.getOriginalStack()));
    }

    public static ResourceLocation id(final String pfad)
    {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, pfad);
    }
}
