package fantasyserver.brewmaster.inhalt;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.gebraeu.Stil;
import fantasyserver.brewmaster.getraenk.Wirkung;
import fantasyserver.brewmaster.hefe.Hefestamm;
import fantasyserver.botanik.sorte.Sorte;
import fantasyserver.brewmaster.zutat.Profil;
import fantasyserver.brewmaster.zutat.Zutat;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

import java.util.LinkedHashMap;
import java.util.Map;

/** Die Daten des Mods als Datapack-Registries. Der Server schickt sie den Spielern beim Verbinden. */
public final class Register
{
    /** Sorten und Kreuzungen kommen aus Botanik. */
    public static final ResourceKey<Registry<Sorte>> SORTE = fantasyserver.botanik.inhalt.Register.SORTE;
    public static final ResourceKey<Registry<Sorte.Kreuzung>> KREUZUNG = fantasyserver.botanik.inhalt.Register.KREUZUNG;
    /** Was eine Sorte im Sud bewirkt, unter der Kennung der Sorte. */
    public static final ResourceKey<Registry<Profil>> BRAUPROFIL = schluessel("brauprofil");
    public static final ResourceKey<Registry<Zutat>> ZUTAT = schluessel("zutat");
    public static final ResourceKey<Registry<Hefestamm>> HEFE = schluessel("hefe");
    public static final ResourceKey<Registry<Stil>> STIL = schluessel("stil");
    public static final ResourceKey<Registry<Wirkung>> WIRKUNG = schluessel("wirkung");

    private Register()
    {
    }

    private static <T> ResourceKey<Registry<T>> schluessel(final String pfad)
    {
        return ResourceKey.createRegistryKey(Brewmaster.id(pfad));
    }

    public static void register(final IEventBus modBus)
    {
        modBus.addListener((DataPackRegistryEvent.NewRegistry e) -> {
            e.dataPackRegistry(BRAUPROFIL, Profil.CODEC, Profil.CODEC);
            e.dataPackRegistry(ZUTAT, Zutat.CODEC, Zutat.CODEC);
            e.dataPackRegistry(HEFE, Hefestamm.CODEC, Hefestamm.CODEC);
            e.dataPackRegistry(STIL, Stil.CODEC, Stil.CODEC);
            e.dataPackRegistry(WIRKUNG, Wirkung.CODEC, Wirkung.CODEC);
        });
    }

    /** Einmal geordnet, dann gemerkt. Haengt am Verzeichnis selbst und verschwindet mit der Welt. */
    private static final Map<Object, Map<ResourceLocation, ?>> GEMERKT = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    public static void vergessen()
    {
        GEMERKT.clear();
    }

    /** Alle Eintraege, nach Schluessel geordnet: So ist das Ergebnis auf jedem Rechner gleich. Nicht veraenderbar. */
    @SuppressWarnings("unchecked")
    public static <T> Map<ResourceLocation, T> alle(final HolderLookup.Provider zugriff, final ResourceKey<Registry<T>> key)
    {
        final HolderLookup.RegistryLookup<T> l = zugriff.lookup(key).orElse(null);
        if (l == null)
        {
            return Map.of();
        }
        final Map<ResourceLocation, ?> da = GEMERKT.get(l);
        if (da != null)
        {
            return (Map<ResourceLocation, T>) da;
        }
        final Map<ResourceLocation, T> m = new LinkedHashMap<>();
        l.listElements().sorted((a, b) -> a.key().location().compareTo(b.key().location())).forEach(h -> m.put(h.key().location(), h.value()));
        final Map<ResourceLocation, T> fertig = java.util.Collections.unmodifiableMap(m);
        if (!m.isEmpty())
        {
            GEMERKT.put(l, fertig);
        }
        return fertig;
    }
}
