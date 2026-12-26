package fantasyserver.brewmaster.geraet;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.brewmaster.Config;
import fantasyserver.brewmaster.gebraeu.Braurechner;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.hefe.Hefestamm;
import fantasyserver.brewmaster.getraenk.BierItem;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.botanik.klima.Klima;
import fantasyserver.brewmaster.zutat.Profil;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Laesst Bier, Wein und Schnaps reifen und schenkt sie aus. Die Guete steigt bis zu einem Hoehepunkt und faellt danach langsam. */
public class Reifefass extends GeraetBlockEntity
{
    public static final int ZUGEBEN = 1;
    private static final int HOLZ = 0;
    private static final int TAG = 24000;
    private static final int NAMENSLAENGE = 40;
    private static final int HOECHSTENS = 6;

    /** Eine kalte Gabe und wann sie ins Fass kam. */
    private record Zugabe(Posten posten, long zeit, double volumen)
    {
        private static final Codec<Zugabe> CODEC = RecordCodecBuilder.create(i -> i.group(
                Posten.CODEC.fieldOf("posten").forGetter(Zugabe::posten),
                Codec.LONG.fieldOf("zeit").forGetter(Zugabe::zeit),
                Codec.DOUBLE.optionalFieldOf("volumen", 1.0).forGetter(Zugabe::volumen)
        ).apply(i, Zugabe::new));
    }

    private List<Zugabe> zugaben = new ArrayList<>();
    private Optional<ResourceLocation> holz = Optional.empty();
    private long holzZeit;
    private String name = "";

    public Reifefass(final BlockPos pos, final BlockState state)
    {
        super(Inhalt.REIFEFASS_BE.get(), GeraetArt.REIFEFASS, pos, state);
    }

    @Override
    protected boolean nimmtPhase(final Sud s)
    {
        return s.phase() >= Sud.VERGOREN;
    }

    /** Das Fass reift von selbst, der Knopf gibt nur zu, was in den Plaetzen liegt. */
    @Override
    public String hindernis()
    {
        if (sud == null)
        {
            return "jungbier";
        }
        final boolean frischesHolz = !lager.getStackInSlot(HOLZ).isEmpty();
        final boolean gabe = !leer(HOLZ + 1, lager.getSlots());
        if (frischesHolz && holz.isEmpty() || gabe && zugaben.size() < HOECHSTENS)
        {
            return null;
        }
        return gabe ? "zugaben_voll" : frischesHolz ? "holz_da" : "zugabe";
    }

    @Override
    protected boolean aktiv()
    {
        return sud != null;
    }

    /** Hier ginge etwas verloren, wenn der Sud zurueck in die Kanne kaeme. */
    public boolean reift()
    {
        return sud != null && (tage() >= 1 || holz.isPresent() || !zugaben.isEmpty());
    }

    /**
     * Nachfuellen: Frischer Sud verduennt, was im Fass schon da ist. Alter und Holz mischen sich nach Menge, und eine Gabe, die fuer einen
     * Krug gedacht war, wuerzt nicht das ganze Fass.
     */
    @Override
    public void fuelle(final Sud s, final int zahl, final String wer)
    {
        final int nachher = Math.min(fassung(), portionen + zahl);
        if (sud != null && portionen > 0 && nachher > portionen)
        {
            final double anteil = portionen / (double) nachher;
            final long jetzt = level.getGameTime();
            beginn = jetzt - Math.round((jetzt - beginn) * anteil);
            holzZeit = jetzt - Math.round((jetzt - holzZeit) * anteil);
            zugaben.replaceAll(z -> new Zugabe(z.posten(), z.zeit(), z.volumen() / anteil));
        }
        super.fuelle(s, zahl, wer);
    }

    @Override
    protected void beginne()
    {
        final ItemStack h = lager.getStackInSlot(HOLZ);
        if (!h.isEmpty() && holz.isEmpty())
        {
            holz = holzart(h);
            holzZeit = level.getGameTime();
            lager.extractItem(HOLZ, 1, false);
        }
        for (int i = 1; i < lager.getSlots() && zugaben.size() < HOECHSTENS; i++)
        {
            final Posten p = verbrauche(i);
            if (p != null)
            {
                zugaben.add(new Zugabe(p, level.getGameTime(), volumen()));
            }
        }
    }

    @Override
    protected void vollende()
    {
    }

    @Override
    public boolean laeuft()
    {
        return false;
    }

    private Optional<ResourceLocation> holzart(final ItemStack h)
    {
        return zutaten().ware(h).map(w -> w.quelle()).filter(q -> zutaten().profil(q).filter(p -> p.gruppe().equals("holz")).isPresent())
                .or(() -> Optional.of(fantasyserver.brewmaster.Brewmaster.id("zutat/holz_eiche")));
    }

    @Override
    protected void neuGefuellt()
    {
        beginn = level.getGameTime();
        zugaben = new ArrayList<>();
        holz = Optional.empty();
        name = sud.rezept().name();
        zeige(true);
    }

    @Override
    public void leere()
    {
        beginn = -1;
        name = "";
        super.leere();
        zeige(false);
    }

    private double tageSeit(final long zeit)
    {
        return level == null ? 0 : Math.max(0, level.getGameTime() - zeit) / (double) Config.ticks(TAG);
    }

    public double tage()
    {
        return sud == null ? 0 : tageSeit(beginn);
    }

    public String name()
    {
        return name;
    }

    public Optional<ResourceLocation> holz()
    {
        return holz;
    }

    /** Fuer den Befehl: so tun, als laege das Bier schon laenger. */
    public void altere(final double tage)
    {
        final long t = (long) (tage * Config.ticks(TAG));
        beginn -= t;
        holzZeit -= t;
        zugaben.replaceAll(z -> new Zugabe(z.posten(), z.zeit() - t, z.volumen()));
        geaendert();
    }

    @Override
    public void benenne(final String n)
    {
        final String sauber = n.replaceAll("[\\p{Cntrl}\u00A7]", "").strip();
        name = sauber.length() > NAMENSLAENGE ? sauber.substring(0, NAMENSLAENGE) : sauber;
        geaendert();
    }

    /** Hoehepunkt der Reife in Spieltagen. */
    public double hoehepunkt()
    {
        final Map<ResourceLocation, Hefestamm> h = Register.alle(level.registryAccess(), Register.HEFE);
        return sud == null ? 1 : Braurechner.hoehepunkt(sud, sud.rezept().hefen().stream().map(h::get).filter(Objects::nonNull).toList());
    }

    /** Der Sud mit allem, was im Fass dazukam. */
    private Sud gereift()
    {
        Sud s = sud;
        final List<Posten> kalt = new ArrayList<>();
        for (final Zugabe z : zugaben)
        {
            s = Braurechner.kalteGabe(s, zutaten().verarbeitet(z.posten().ware()).profil(), z.posten().ware().klasse(), z.posten().menge() / z.volumen(), tageSeit(z.zeit()));
            kalt.add(genormt(z.posten(), z.volumen()));
        }
        if (holz.isPresent())
        {
            final Profil p = zutaten().profil(holz.get()).orElse(null);
            if (p != null)
            {
                s = Braurechner.holz(s, p, tageSeit(holzZeit));
            }
        }
        return s.mitRezept(s.rezept().mitReife(holz, (int) tage(), kalt).mitName(name, braumeister));
    }

    /** Das Bier, wie es jetzt aus dem Hahn kaeme. */
    @javax.annotation.Nullable
    public Gebraeu probe()
    {
        if (sud == null || level == null)
        {
            return null;
        }
        final Sud s = gereift();
        final Zutaten z = zutaten();
        final Map<ResourceLocation, Profil> profile = new HashMap<>();
        s.rezept().zutaten().forEach(p -> {
            z.profil(p.ware().quelle()).ifPresent(x -> profile.put(p.ware().quelle(), x));
            p.ware().einschlag().ifPresent(e -> z.profil(e).ifPresent(x -> profile.put(e, x)));
        });
        return Braurechner.fertig(s, Braurechner.reifebonus(tage(), hoehepunkt(), s.art()), (int) tage(), (int) (level.getDayTime() / TAG), Klima.jahr(level), profile,
                Register.alle(level.registryAccess(), Register.STIL));
    }

    public Rezept rezept()
    {
        return sud == null ? Rezept.LEER : gereift().rezept();
    }

    /** Zapft Kruege oder Flaschen, hoechstens einen Stapel. */
    public ItemStack zapfe(final int gewuenscht)
    {
        final Gebraeu g = probe();
        if (g == null || gewuenscht <= 0)
        {
            return ItemStack.EMPTY;
        }
        final ItemStack krug = new ItemStack(BierItem.von(g));
        final int zahl = Math.min(Math.min(gewuenscht, portionen), krug.getMaxStackSize());
        krug.setCount(zahl);
        krug.set(Inhalt.GEBRAEU.get(), g);
        portionen -= zahl;
        if (portionen <= 0)
        {
            leere();
        }
        else
        {
            geaendert();
        }
        return krug;
    }

    @Override
    public void knopf(final int nummer, final ServerPlayer wer)
    {
        if (nummer == ZUGEBEN)
        {
            starte(null);
        }
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.saveAdditional(tag, reg);
        Zugabe.CODEC.listOf().encodeStart(NbtOps.INSTANCE, zugaben).ifSuccess(t -> tag.put("zugaben", t));
        holz.ifPresent(h -> tag.putString("holz", h.toString()));
        tag.putLong("holzzeit", holzZeit);
        tag.putString("name", name);
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.loadAdditional(tag, reg);
        zugaben = new ArrayList<>(tag.contains("zugaben") ? Zugabe.CODEC.listOf().parse(NbtOps.INSTANCE, tag.get("zugaben")).result().orElse(List.of()) : List.of());
        holz = tag.contains("holz") ? Optional.ofNullable(ResourceLocation.tryParse(tag.getString("holz"))) : Optional.empty();
        holzZeit = tag.getLong("holzzeit");
        name = tag.getString("name");
    }
}
