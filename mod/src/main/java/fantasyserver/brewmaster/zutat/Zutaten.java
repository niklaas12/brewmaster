package fantasyserver.brewmaster.zutat;

import com.mojang.serialization.Codec;
import fantasyserver.botanik.Botanik;
import fantasyserver.botanik.sorte.Guete;
import fantasyserver.botanik.sorte.Sorten;
import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.gebraeu.Darrrechner;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.botanik.sorte.Sorte;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Findet zu jedem Item seine Zutat. Eine Zutat heisst ueber ihren Schluessel: {@code botanik:sorte/gerste}, {@code brewmaster:zutat/kuerbis}
 * oder {@code minecraft:item/bread} fuer Abgeleitetes. Unter diesem Schluessel steht sie in Rezepten, Etiketten und im Braubuch.
 */
public final class Zutaten
{
    public static final String ZUTAT = "zutat/";
    public static final String ITEM = "item/";

    /** Schluessel aus Dateien. Bis 0.4 gehoerten die Sorten dem Braumeister: Alte Getraenke und Rezepte nennen sie noch so. */
    public static final Codec<ResourceLocation> SCHLUESSEL = ResourceLocation.CODEC.xmap(k -> k.getNamespace().equals(Brewmaster.MOD_ID) && k.getPath().startsWith(Sorten.SORTE)
            ? Botanik.id(k.getPath()) : k, k -> k);

    private final Map<ResourceLocation, Sorte> sorten;
    private final Map<ResourceLocation, Profil> profile;
    private final Map<ResourceLocation, Zutat> zutaten;
    private final Map<Item, ResourceLocation> direkt = new HashMap<>();
    private final Map<String, ResourceLocation> tags = new java.util.LinkedHashMap<>();
    private final Map<ResourceLocation, Optional<Profil>> abgeleitet = new HashMap<>();

    /** Was ein Item ohne eigene Datenkomponente ist. Trichter und Tooltips fragen das staendig. */
    private final Map<Item, Optional<Ware>> waren = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<Ware, Darrrechner.Ergebnis> verarbeitet = new java.util.concurrent.ConcurrentHashMap<>();
    private static final int HOECHSTENS = 1024;
    /** Ein Verzeichnis je Seite: Im Einzelspieler laufen Client und Server im selben Prozess. */
    private static volatile Map<Object, Zutaten> gemerkt = Map.of();

    private Zutaten(final HolderLookup.Provider zugriff)
    {
        sorten = Sorten.von(zugriff).sorten();
        profile = Register.alle(zugriff, Register.BRAUPROFIL);
        zutaten = Register.alle(zugriff, Register.ZUTAT);
        sorten.forEach((id, s) -> {
            eintragen(Sorten.sorte(id), List.of(s.ernte().toString()));
            eintragen(Sorten.sorte(id), s.gegenstaende());
        });
        zutaten.forEach((id, z) -> eintragen(id.withPrefix(ZUTAT), z.gegenstaende()));
    }

    private void eintragen(final ResourceLocation key, final List<String> gegenstaende)
    {
        for (final String g : gegenstaende)
        {
            if (g.startsWith("#"))
            {
                tags.putIfAbsent(g.substring(1), key);
            }
            else
            {
                BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(g)).ifPresent(i -> direkt.putIfAbsent(i, key));
            }
        }
    }

    public static Zutaten von(final HolderLookup.Provider zugriff)
    {
        final Object schluessel = zugriff.lookup(Register.SORTE).<Object>map(l -> l).orElse(zugriff);
        final Zutaten z = gemerkt.get(schluessel);
        if (z != null)
        {
            return z;
        }
        synchronized (Zutaten.class)
        {
            final Map<Object, Zutaten> neu = new java.util.IdentityHashMap<>();
            // Hoechstens zwei behalten, sonst sammeln sich alte Welten an
            gemerkt.entrySet().stream().limit(1).forEach(e -> neu.put(e.getKey(), e.getValue()));
            final Zutaten frisch = new Zutaten(zugriff);
            neu.put(schluessel, frisch);
            gemerkt = neu;
            return frisch;
        }
    }

    /** Nach dem Laden neuer Tags gelten die abgeleiteten Profile nicht mehr. */
    public static void vergessen()
    {
        gemerkt = Map.of();
        Register.vergessen();
    }

    public Map<ResourceLocation, Sorte> sorten()
    {
        return sorten;
    }

    public Map<ResourceLocation, Zutat> zutaten()
    {
        return zutaten;
    }

    /** Was dieses Item als Zutat ist, oder leer, wenn man damit nicht brauen kann. */
    public Optional<Ware> ware(final ItemStack stack)
    {
        if (stack.isEmpty())
        {
            return Optional.empty();
        }
        final Ware w = stack.get(Inhalt.WARE.get());
        if (w != null)
        {
            return Optional.of(w);
        }
        if (stack.is(fantasyserver.botanik.inhalt.Inhalt.SAATGUT.get()))
        {
            return Optional.empty();
        }
        final Optional<Ware> grund = waren.computeIfAbsent(stack.getItem(), i -> grundware(new ItemStack(i)));
        final Guete g = stack.get(fantasyserver.botanik.inhalt.Inhalt.GUETE.get());
        return g == null ? grund : grund.map(x -> new Ware(x.quelle(), Math.max(x.klasse(), g.klasse()), g.einschlag(), 0, Optional.empty(), g.lese()));
    }

    private Optional<Ware> grundware(final ItemStack stack)
    {
        final ResourceLocation d = direkt.get(stack.getItem());
        if (d != null)
        {
            return Optional.of(grundware(d));
        }
        for (final Map.Entry<String, ResourceLocation> e : tags.entrySet())
        {
            if (Ableitung.tag(stack, e.getKey()))
            {
                return Optional.of(grundware(e.getValue()));
            }
        }
        final ResourceLocation key = BuiltInRegistries.ITEM.getKey(stack.getItem()).withPrefix(ITEM);
        return profil(key).map(p -> Ware.roh(key));
    }

    /** Unverarbeitete Ware in der Klasse, die diese Zutat von Natur aus hat. */
    private Ware grundware(final ResourceLocation key)
    {
        final Zutat z = key.getPath().startsWith(ZUTAT) ? zutaten.get(key.withPath(p -> p.substring(ZUTAT.length()))) : null;
        return new Ware(key, z == null ? 1 : z.klasse(), Optional.empty(), 0, Optional.empty());
    }

    /** Grundprofil einer Zutat. */
    public Optional<Profil> profil(final ResourceLocation key)
    {
        final String pfad = key.getPath();
        final Optional<ResourceLocation> sorte = Sorten.alsSorte(key);
        if (sorte.isPresent())
        {
            final Profil p = profile.get(sorte.get());
            return p != null ? Optional.of(p) : ausErnte(sorte.get());
        }
        if (pfad.startsWith(ZUTAT))
        {
            return Optional.ofNullable(zutaten.get(key.withPath(pfad.substring(ZUTAT.length())))).map(Zutat::profil);
        }
        if (pfad.startsWith(ITEM))
        {
            synchronized (abgeleitet)
            {
                return abgeleitet.computeIfAbsent(key, k -> BuiltInRegistries.ITEM.getOptional(k.withPath(pfad.substring(ITEM.length()))).flatMap(Ableitung::profil));
            }
        }
        return Optional.empty();
    }

    /** Eine Sorte ohne eigenes Brauprofil, etwa aus einem anderen Datapack, schmeckt wie ihre Ernte. */
    private Optional<Profil> ausErnte(final ResourceLocation sorte)
    {
        final Sorte s = sorten.get(sorte);
        if (s == null)
        {
            return Optional.empty();
        }
        synchronized (abgeleitet)
        {
            return abgeleitet.computeIfAbsent(Sorten.sorte(sorte), k -> Sorten.ernte(s).flatMap(Ableitung::profil));
        }
    }

    /** Profil nach Klasse, Einschlag, Keimen und Darren. */
    public Darrrechner.Ergebnis verarbeitet(final Ware w)
    {
        final Darrrechner.Ergebnis da = verarbeitet.get(w);
        if (da != null)
        {
            return da;
        }
        final Darrrechner.Ergebnis neu = verarbeite(w);
        if (verarbeitet.size() >= HOECHSTENS)
        {
            verarbeitet.clear();
        }
        verarbeitet.put(w, neu);
        return neu;
    }

    private Darrrechner.Ergebnis verarbeite(final Ware w)
    {
        Profil p = profil(w.quelle()).orElse(UNBEKANNT);
        if (w.einschlag().isPresent())
        {
            final Optional<Profil> anderer = profil(w.einschlag().get());
            p = anderer.isPresent() ? p.mitEinschlag(anderer.get()) : p;
        }
        p = p.mitKlasse(w.klasse()).mitLese(w.lese());
        if (w.roestung().isPresent())
        {
            return Darrrechner.roeste(p, w.keim(), w.roestung().get());
        }
        return w.keim() > 0 ? Darrrechner.gruen(p, w.keim()) : new Darrrechner.Ergebnis(p, 0, 0, 0);
    }

    /** Fuer Rezepte mit Zutaten aus einem Mod, der nicht mehr da ist. */
    private static final Profil UNBEKANNT = new Profil("wild", fantasyserver.brewmaster.gebraeu.Aromen.LEER, 0, 0, 0, 3, 0, 0, 0, Optional.empty());

    /** Anzeigename einer Zutat. */
    public static MutableComponent name(final ResourceLocation key)
    {
        final String pfad = key.getPath();
        final Optional<ResourceLocation> sorte = Sorten.alsSorte(key);
        if (sorte.isPresent())
        {
            return Sorten.sortenname(sorte.get());
        }
        if (pfad.startsWith(ZUTAT))
        {
            final String z = pfad.substring(ZUTAT.length());
            return Component.translatableWithFallback("zutat." + key.getNamespace() + "." + z, z);
        }
        return Component.translatable(BuiltInRegistries.ITEM.get(key.withPath(pfad.substring(Math.min(pfad.length(), ITEM.length())))).getDescriptionId());
    }

    /** Name samt Einschlag, z. B. "Gerste mit Kuerbis-Einschlag". */
    public static MutableComponent name(final Ware w)
    {
        return w.einschlag().map(e -> Component.translatable("ware.brewmaster.einschlag", name(w.quelle()), name(e))).orElseGet(() -> name(w.quelle()));
    }
}
