package fantasyserver.brewmaster.geraet;

import com.mojang.serialization.Codec;
import fantasyserver.brewmaster.Config;
import fantasyserver.brewmaster.gebraeu.Braurechner;
import fantasyserver.brewmaster.gebraeu.Gabe;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.zutat.Ware;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Kocht die Wuerze. Jede Gabe kommt nach Plan bei ihrer Temperatur hinein. Wer waehrend des Kochens selbst etwas zugibt, bekommt die
 * Temperatur, die der Kessel gerade hat.
 */
public class Sudkessel extends GeraetBlockEntity
{
    private static final Codec<List<Gabe>> LISTE = Gabe.CODEC.listOf();
    private static final int HOECHSTENS = 16;

    private List<Gabe> gaben = new ArrayList<>();
    /** Was beim Start in den Plaetzen lag, nur fuer das Bild. Verbraucht ist es laengst. */
    private final NonNullList<ItemStack> kocht = NonNullList.withSize(GeraetArt.GABEN, ItemStack.EMPTY);

    public Sudkessel(final BlockPos pos, final BlockState state)
    {
        super(Inhalt.SUDKESSEL_BE.get(), GeraetArt.SUDKESSEL, pos, state);
    }

    @Override
    protected boolean nimmtPhase(final Sud s)
    {
        return s.phase() == Sud.WUERZE;
    }

    @Override
    public boolean abgabebereit()
    {
        return sud != null && !laeuft() && sud.phase() == Sud.GEKOCHT;
    }

    @Override
    public String hindernis()
    {
        return laeuft() ? "laeuft" : sud == null ? "wuerze" : sud.phase() != Sud.WUERZE ? "gekocht" : !Waerme.unter(this) ? "waerme" : null;
    }

    /** Die Gaben, wie sie gerade in den Plaetzen liegen, ohne sie zu verbrauchen. */
    public List<Gabe> plan()
    {
        final List<Gabe> l = new ArrayList<>();
        for (int i = 0; i < GeraetArt.GABEN; i++)
        {
            final int slot = i;
            zutaten().ware(lager.getStackInSlot(i)).ifPresent(w -> l.add(new Gabe(new Posten(w, lager.getStackInSlot(slot).getCount()), regler[slot * 2], regler[slot * 2 + 1])));
        }
        return l;
    }

    public List<Gabe> gaben()
    {
        return laeuft() ? gaben : plan();
    }

    /**
     * Eine Gabe im Verlauf.
     *
     * @param platz   Platz im Menue oder -1, wenn sie von Hand kam
     * @param sekunde wann sie nach Plan hineinkommt
     */
    public record Schritt(Gabe gabe, int platz, int sekunde)
    {
    }

    /** Alle Gaben mit ihrem Zeitpunkt, vor dem Start nach Plan und waehrend des Kochens wie gestartet. */
    public List<Schritt> ablauf()
    {
        final List<Gabe> alle = gaben();
        final int geplant = laeuft() ? geplanteGaben : alle.size();
        final Kesselplan p = new Kesselplan(alle.subList(0, Math.min(geplant, alle.size())));
        final List<Integer> plaetze = new ArrayList<>();
        for (int i = 0; i < GeraetArt.GABEN; i++)
        {
            if (laeuft() ? !kocht.get(i).isEmpty() : zutaten().ware(lager.getStackInSlot(i)).isPresent())
            {
                plaetze.add(i);
            }
        }
        final List<Schritt> l = new ArrayList<>();
        for (int i = 0; i < alle.size(); i++)
        {
            final Gabe g = alle.get(i);
            l.add(i < geplant ? new Schritt(g, i < plaetze.size() ? plaetze.get(i) : -1, p.zeitpunkt(g)) : new Schritt(g, -1, Math.max(0, p.dauer() - g.sekunden())));
        }
        return l;
    }

    /** Verlauf der Temperatur, ohne Zeitfaktor. */
    public Kesselplan verlauf()
    {
        return new Kesselplan(laeuft() ? geplant() : plan());
    }

    /** So viele Sekunden dauert es noch bis zu dieser Stelle des Plans, 0 wenn sie vorbei ist. */
    public int restBis(final int sekunde)
    {
        return (int) Math.ceil(Math.max(0, sekunde / (double) verlauf().dauer() - fortschritt()) * dauer / 20);
    }

    /** Was aus diesem Platz gerade im Kessel ist. */
    public ItemStack kocht(final int platz)
    {
        return laeuft() ? kocht.get(platz) : ItemStack.EMPTY;
    }

    /** Temperatur der Wuerze in diesem Augenblick. */
    public double temperatur()
    {
        if (!laeuft())
        {
            return 20;
        }
        // Mit Zeitfaktor laeuft der Plan gestreckt oder gestaucht ab
        final Kesselplan p = new Kesselplan(geplant());
        return p.temperatur(fortschritt() * p.dauer());
    }

    private int geplanteGaben;

    private List<Gabe> geplant()
    {
        return gaben.subList(0, Math.min(geplanteGaben, gaben.size()));
    }

    @Override
    protected void beginne()
    {
        gaben = new ArrayList<>(plan());
        geplanteGaben = gaben.size();
        for (int i = 0; i < GeraetArt.GABEN; i++)
        {
            final ItemStack s = lager.getStackInSlot(i);
            kocht.set(i, zutaten().ware(s).isPresent() ? s.copy() : ItemStack.EMPTY);
            verbrauche(i);
        }
        laufe(Config.ticks(new Kesselplan(gaben).dauer() * 20.0));
    }

    /** Zugabe von Hand waehrend des Kochens. */
    public boolean wirfHinein(final ItemStack stack, final int zahl)
    {
        final Ware w = zutaten().ware(stack).orElse(null);
        if (!laeuft() || w == null || gaben.size() >= HOECHSTENS)
        {
            return false;
        }
        final Kesselplan p = new Kesselplan(geplant());
        final int rest = (int) Math.max(10, Math.min(600, (1 - fortschritt()) * p.dauer()));
        final int t = (int) Math.round(temperatur());
        rest(stack, zahl);
        // Mehrere Klicks kurz nacheinander sind eine Gabe
        if (gaben.size() > geplanteGaben)
        {
            final Gabe letzte = gaben.getLast();
            if (letzte.posten().ware().equals(w) && Math.abs(letzte.temperatur() - t) <= 2 && Math.abs(letzte.sekunden() - rest) <= 10)
            {
                gaben.set(gaben.size() - 1, new Gabe(new Posten(w, letzte.posten().menge() + zahl), letzte.temperatur(), letzte.sekunden()));
                geaendert();
                return true;
            }
        }
        gaben.add(new Gabe(new Posten(w, zahl), t, rest));
        geaendert();
        return true;
    }

    @Override
    protected void vollende()
    {
        final double v = volumen();
        Sud s = Braurechner.gekocht(sud);
        for (final Gabe g : gaben)
        {
            s = Braurechner.gabe(s, zutaten().verarbeitet(g.posten().ware()).profil(), g.posten().ware().klasse(), g.posten().menge() / v, g.temperatur(), g.sekunden());
        }
        sud = s.mitRezept(s.rezept().mitGaben(gaben.stream().map(g -> new Gabe(genormt(g.posten(), v), g.temperatur(), g.sekunden())).toList()));
        gaben = new ArrayList<>();
        geplanteGaben = 0;
        kocht.clear();
    }

    @Override
    public boolean uebernimm(final Rezept r)
    {
        for (int i = 0; i < Math.min(GeraetArt.GABEN, r.gaben().size()); i++)
        {
            stelle(i * 2, r.gaben().get(i).temperatur());
            stelle(i * 2 + 1, r.gaben().get(i).sekunden());
        }
        return !r.gaben().isEmpty();
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.saveAdditional(tag, reg);
        LISTE.encodeStart(NbtOps.INSTANCE, gaben).ifSuccess(t -> tag.put("gaben", t));
        tag.putInt("geplant", geplanteGaben);
        tag.put("kocht", ContainerHelper.saveAllItems(new CompoundTag(), kocht, reg));
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.loadAdditional(tag, reg);
        gaben = new ArrayList<>(tag.contains("gaben") ? LISTE.parse(NbtOps.INSTANCE, tag.get("gaben")).result().orElse(List.of()) : List.of());
        geplanteGaben = tag.getInt("geplant");
        kocht.clear();
        ContainerHelper.loadAllItems(tag.getCompound("kocht"), kocht, reg);
    }
}
