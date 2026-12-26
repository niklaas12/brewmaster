package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.Config;
import fantasyserver.brewmaster.gebraeu.Braurechner;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.hefe.Hefestamm;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.botanik.klima.Klima;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Vergaert die Wuerze mit bis zu drei Hefestaemmen und gibt die Hefe eine Generation aelter zurueck. */
public class Gaerbottich extends GeraetBlockEntity
{
    private static final int HEFEN = 3;
    private static final int KALT = 6;
    private static final int KALTE = 2;
    private static final int AUFSATZ = 8;
    private static final int TAG = 24000;

    private List<Hefeprobe> aktiv = new ArrayList<>();
    /** So viel Hefe je Stamm ist im laufenden Sud. */
    private int hefezahl = 1;
    /** Nur auf dem Client: Raumtemperatur laut Server. */
    private int raum = 15;

    public Gaerbottich(final BlockPos pos, final BlockState state)
    {
        super(Inhalt.GAERBOTTICH_BE.get(), GeraetArt.GAERBOTTICH, pos, state);
    }

    @Override
    protected boolean nimmtPhase(final Sud s)
    {
        return s.phase() < Sud.VERGOREN;
    }

    @Override
    public boolean abgabebereit()
    {
        return sud != null && !laeuft() && sud.phase() == Sud.VERGOREN;
    }

    /** So viel Hefe je Stamm braucht dieser Sud. Mit weniger gaert er laenger. */
    public int hefebedarf()
    {
        return Math.max(1, (int) Math.round(volumen()));
    }

    @Override
    public String hindernis()
    {
        return laeuft() ? "laeuft" : sud == null ? "wuerze" : sud.phase() >= Sud.VERGOREN ? "vergoren" : null;
    }

    /** Fehlt der Hefe im Met Nahrung? Zaehlt mit, was in den kalten Plaetzen liegt. */
    public boolean hungrig()
    {
        if (laeuft() || sud == null || sud.phase() >= Sud.VERGOREN)
        {
            return false;
        }
        Sud s = sud;
        for (int i = KALT; i < KALT + KALTE; i++)
        {
            final ItemStack stack = lager.getStackInSlot(i);
            final fantasyserver.brewmaster.zutat.Ware w = zutaten().ware(stack).orElse(null);
            if (w != null)
            {
                s = Braurechner.kalteGabe(s, zutaten().verarbeitet(w).profil(), w.klasse(), stack.getCount() / volumen(), 1);
            }
        }
        return Braurechner.hunger(s) > 0.05;
    }

    /** Raumtemperatur, verschoben durch Kuehl- oder Heizaufsatz. */
    public int temperatur()
    {
        return Math.max(1, Math.min(50, umgebung() + aufsatz() * regler[0]));
    }

    /** Temperatur am Standort ohne Aufsatz. */
    public int umgebung()
    {
        // Der Client kennt die Gelaendehoehe nicht genau genug und bekommt die Temperatur vom Server
        return level.isClientSide() ? raum : Klima.temperatur(level, worldPosition);
    }

    /** @return 1 mit Heizaufsatz, -1 mit Kuehlaufsatz, 0 ohne */
    public int aufsatz()
    {
        final ItemStack a = lager.getStackInSlot(AUFSATZ);
        return a.is(Inhalt.HEIZAUFSATZ.get()) ? 1 : a.is(Inhalt.KUEHLAUFSATZ.get()) ? -1 : 0;
    }

    /** Die Staemme in den Plaetzen. */
    public List<Hefeprobe> hefen()
    {
        if (laeuft())
        {
            return aktiv;
        }
        final List<Hefeprobe> l = new ArrayList<>();
        for (int i = 0; i < HEFEN; i++)
        {
            Hefen.probe(level.registryAccess(), lager.getStackInSlot(i)).ifPresent(l::add);
        }
        return l;
    }

    @Override
    protected void beginne()
    {
        final Map<ResourceLocation, Hefestamm> staemme = Register.alle(level.registryAccess(), Register.HEFE);
        final int t = temperatur();
        final double v = volumen();
        final int bedarf = hefebedarf();
        aktiv = new ArrayList<>(hefen());
        hefezahl = bedarf;
        for (int i = 0; i < HEFEN; i++)
        {
            final int da = lager.extractItem(i, bedarf, false).getCount();
            if (da > 0)
            {
                hefezahl = Math.min(hefezahl, da);
            }
        }
        final boolean spontan = aktiv.isEmpty();
        final List<Braurechner.Hefegabe> hefen = new ArrayList<>();
        (spontan ? List.of(new Hefeprobe(Hefen.WILD, 0)) : aktiv).forEach(h -> {
            if (staemme.containsKey(h.stamm()))
            {
                hefen.add(new Braurechner.Hefegabe(h.stamm(), staemme.get(h.stamm()), h.generation()));
            }
        });
        // Zu wenig Hefe fuer die Menge: Sie muss sich erst vermehren
        final double vermehren = Math.min(3, Math.sqrt(bedarf / (double) hefezahl));
        final double kalteTage = Braurechner.gaertage(hefen, t) * vermehren;

        Sud s = sud;
        final List<Posten> kalt = new ArrayList<>();
        for (int i = KALT; i < KALT + KALTE; i++)
        {
            final Posten p = verbrauche(i);
            if (p != null)
            {
                kalt.add(genormt(p, v));
                s = Braurechner.kalteGabe(s, zutaten().verarbeitet(p.ware()).profil(), p.ware().klasse(), p.menge() / v, kalteTage);
            }
        }
        // Was kalt dazukommt, macht die Hefe im Met schon satt
        final double tage = Braurechner.gaertage(s, hefen, t) * vermehren;
        final double strafe = (spontan ? 10 : 0) + Braurechner.kochfehler(s);
        sud = Braurechner.gaere(s.mitAbzug(strafe), hefen, t).sud();
        sud = sud.mitRezept(sud.rezept().mitGaerung(hefen.stream().map(Braurechner.Hefegabe::id).toList(), t, kalt));
        laufe(Config.ticks(tage * TAG));
    }

    @Override
    protected void vollende()
    {
        for (int i = 0; i < Math.min(HEFEN, aktiv.size()); i++)
        {
            final Hefeprobe h = aktiv.get(i);
            lege(HEFEN + i, Hefen.stack(new Hefeprobe(h.stamm(), h.generation() + 1), 2 * Math.max(1, hefezahl)));
        }
        aktiv = new ArrayList<>();
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.saveAdditional(tag, reg);
        Hefeprobe.CODEC.listOf().encodeStart(NbtOps.INSTANCE, aktiv).ifSuccess(t -> tag.put("aktiv", t));
        tag.putInt("hefezahl", hefezahl);
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.loadAdditional(tag, reg);
        aktiv = new ArrayList<>(tag.contains("aktiv") ? Hefeprobe.CODEC.listOf().parse(NbtOps.INSTANCE, tag.get("aktiv")).result().orElse(List.of()) : List.of());
        hefezahl = Math.max(1, tag.getInt("hefezahl"));
        raum = tag.contains("raum") ? tag.getInt("raum") : raum;
    }

    @Override
    public CompoundTag getUpdateTag(final HolderLookup.Provider reg)
    {
        final CompoundTag tag = super.getUpdateTag(reg);
        if (level != null)
        {
            tag.putInt("raum", Klima.temperatur(level, worldPosition));
        }
        return tag;
    }
}
