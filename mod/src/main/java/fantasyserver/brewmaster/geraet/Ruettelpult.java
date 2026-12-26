package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.Config;
import fantasyserver.brewmaster.antrieb.Triebwerk;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.gebraeu.Braurechner;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Sektrechner;
import fantasyserver.brewmaster.getraenk.BierItem;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.hefe.Hefestamm;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.botanik.klima.Klima;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Macht aus Wein Sekt. Nach dem Verkorken gaeren die Flaschen ein zweites Mal, danach liegen sie auf der Hefe, bis jemand sie degorgiert.
 * Dazwischen will geruettelt werden, von Hand oder mit einer Welle.
 */
public class Ruettelpult extends GeraetBlockEntity
{
    public static final int DEGORGIEREN = 1;
    public static final int FLASCHEN = 12;
    public static final int ZUCKER = 12;
    public static final int HEFE = 13;
    private static final int TAG = 24000;
    /** Etwas weniger als ein Tag: Wer jeden Morgen vorbeischaut, kommt nie zu frueh. */
    private static final int RUETTELPAUSE = 18000;
    private static final int TAKT = 20;
    private static final int AUFFRISCHEN = 10;

    /** Verkorkt: Die Flaschen gaeren oder liegen auf der Hefe. */
    private boolean zu;
    private int zucker;
    private ResourceLocation hefe = Hefen.WILD;
    private float passt = 1;
    /** Ende der Gaerung in Spielzeit. */
    private long hefeSeit;
    private int geruettelt;
    private long letztes;
    private boolean kraft;
    /** Nur auf dem Client: Raumtemperatur laut Server. */
    private int raum = 15;
    private boolean neu = true;
    private int runde;

    public Ruettelpult(final BlockPos pos, final BlockState state)
    {
        super(Inhalt.RUETTELPULT_BE.get(), GeraetArt.RUETTELPULT, pos, state);
    }

    // ---------------------------------------------------------------------------------------------------- Zustand

    public boolean zu()
    {
        return zu;
    }

    public int geruettelt()
    {
        return geruettelt;
    }

    public boolean angetrieben()
    {
        return kraft;
    }

    /** Spieltage auf der Hefe. */
    public double tage()
    {
        return !zu || laeuft() || level == null ? 0 : Math.max(0, level.getGameTime() - hefeSeit) / (double) Config.ticks(TAG);
    }

    /** Die Flaschen im Pult, ohne die leeren Plaetze. */
    public List<Gebraeu> flaschen()
    {
        final List<Gebraeu> l = new ArrayList<>();
        for (int i = 0; i < FLASCHEN; i++)
        {
            final Gebraeu g = lager.getStackInSlot(i).get(Inhalt.GEBRAEU.get());
            if (g != null)
            {
                l.add(g);
            }
        }
        return l;
    }

    public int temperatur()
    {
        // Der Client kennt die Gelaendehoehe nicht genau genug und bekommt die Temperatur vom Server
        return level.isClientSide() ? raum : Klima.temperatur(level, worldPosition);
    }

    /** Der Stamm im Platz oder, wenn verkorkt, der in den Flaschen. */
    @Nullable
    public Hefestamm stamm()
    {
        final ResourceLocation id = zu ? hefe : Hefen.probe(level.registryAccess(), lager.getStackInSlot(HEFE)).map(Hefeprobe::stamm).orElse(null);
        return id == null ? null : Register.alle(level.registryAccess(), Register.HEFE).get(id);
    }

    /** Hoechster Druck aller Flaschen, wie die Einstellung ihn ergaebe oder ergeben hat. */
    public float druck()
    {
        return (float) flaschen().stream().mapToDouble(g -> Sektrechner.druck(g, zu ? zucker : regler[0])).max().orElse(0);
    }

    /** So viele Flaschen platzen. */
    public int platzen()
    {
        return (int) flaschen().stream().filter(g -> Sektrechner.platzt(g, zu ? zucker : regler[0])).count();
    }

    public int zuckerbedarf()
    {
        return Sektrechner.stueck(flaschen().size(), regler[0]);
    }

    /** Es ist wieder Zeit, und es ist noch Hefe zu loesen. */
    public boolean faellig()
    {
        return zu && !laeuft() && geruettelt < Sektrechner.RUETTELN && level.getGameTime() - letztes >= Config.ticks(RUETTELPAUSE);
    }

    @Override
    protected boolean gesperrt(final int slot)
    {
        return zu && slot < FLASCHEN;
    }

    @Override
    public boolean einstellbar()
    {
        return !zu;
    }

    @Override
    protected boolean passt(final int slot, final ItemStack stack)
    {
        return !gesperrt(slot) && super.passt(slot, stack);
    }

    @Override
    public boolean gefuellt()
    {
        return zu;
    }

    /** Fuer den Komparator: 1 bis 13 gaert, 14 liegt auf der Hefe, 15 klar und am Hoehepunkt. */
    @Override
    public int signal()
    {
        return laeuft() ? 1 + (int) (fortschritt() * 12) : !zu ? 0 : geruettelt >= Sektrechner.RUETTELN && tage() >= Sektrechner.HOEHEPUNKT ? 15 : 14;
    }

    // ---------------------------------------------------------------------------------------------------- Ablauf

    /** Vor dem Verkorken: was noch fehlt. Danach: warum gerade nicht geruettelt wird. */
    @Override
    public String hindernis()
    {
        if (laeuft())
        {
            return "laeuft";
        }
        if (zu)
        {
            return faellig() ? null : geruettelt >= Sektrechner.RUETTELN ? "klar" : "geruettelt";
        }
        final List<Gebraeu> l = flaschen();
        final Hefestamm h = stamm();
        return l.isEmpty() ? "flaschen" : l.stream().anyMatch(g -> Sektrechner.still(g, regler[0])) ? "zu_still" : lager.getStackInSlot(ZUCKER).getCount() < zuckerbedarf() ? "zucker"
                : h == null ? "hefe" : l.stream().anyMatch(g -> !Sektrechner.schafft(h, g, regler[0])) ? "hefe_schwach" : null;
    }

    @Override
    protected void beginne()
    {
        if (zu)
        {
            ruettle();
            return;
        }
        final Hefestamm h = stamm();
        final int bedarf = zuckerbedarf();
        hefe = Hefen.probe(level.registryAccess(), lager.getStackInSlot(HEFE)).orElseThrow().stamm();
        rest(lager.getStackInSlot(ZUCKER), bedarf);
        lager.extractItem(ZUCKER, bedarf, false);
        lager.extractItem(HEFE, 1, false);
        zucker = regler[0];
        passt = Braurechner.passt(h, temperatur());
        geruettelt = 0;
        zu = true;
        laufe(Config.ticks(Sektrechner.gaertage(h, temperatur()) * TAG));
    }

    /** Die Gaerung ist vorbei. Flaschen mit zu viel Druck haben es nicht ueberlebt. */
    @Override
    protected void vollende()
    {
        hefeSeit = Math.min(level.getGameTime(), beginn + dauer);
        letztes = hefeSeit - Config.ticks(RUETTELPAUSE);
        int weg = 0;
        for (int i = 0; i < FLASCHEN; i++)
        {
            final Gebraeu g = lager.getStackInSlot(i).get(Inhalt.GEBRAEU.get());
            if (g != null && Sektrechner.platzt(g, zucker))
            {
                lager.setStackInSlot(i, ItemStack.EMPTY);
                weg++;
            }
        }
        if (weg > 0)
        {
            level.playSound(null, worldPosition, SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1, 0.8F);
            level.playSound(null, worldPosition, SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.BLOCKS, 1, 0.7F);
            if (level instanceof ServerLevel s)
            {
                s.sendParticles(ParticleTypes.SPLASH, worldPosition.getX() + 0.5, worldPosition.getY() + 0.8, worldPosition.getZ() + 0.5, 20 * weg, 0.4, 0.3, 0.4, 0.1);
            }
        }
        if (flaschen().isEmpty())
        {
            zu = false;
        }
    }

    private void ruettle()
    {
        geruettelt++;
        letztes = level.getGameTime();
        level.playSound(null, worldPosition, SoundEvents.DECORATED_POT_INSERT, SoundSource.BLOCKS, 0.8F, 1.4F);
    }

    /** Vom Triebwerk: Dreht sich die Welle am Pult? */
    public void treibe(final boolean an)
    {
        if (an != kraft)
        {
            kraft = an;
            geaendert();
        }
    }

    static void tick(final Level level, final BlockPos pos, final BlockState state, final Ruettelpult r)
    {
        tick(level, pos, state, (GeraetBlockEntity) r);
        if (!r.neu && (level.getGameTime() + (pos.hashCode() & 0xFFFF)) % TAKT != 0)
        {
            return;
        }
        if (r.neu || ++r.runde >= AUFFRISCHEN)
        {
            r.neu = false;
            r.runde = 0;
            Triebwerk.aktualisiere(level, pos);
        }
        r.arbeite();
    }

    /** Ruettelt mit Antrieb von selbst, holt nach, was in nicht geladener Zeit anfiel, und haelt Bild und Komparator aktuell. */
    void arbeite()
    {
        while (kraft && faellig())
        {
            final long dran = letztes + Config.ticks(RUETTELPAUSE);
            ruettle();
            letztes = dran;
            geaendert();
        }
        final int n = flaschen().size();
        if (getBlockState().getValue(RuettelpultBlock.FLASCHEN) != n)
        {
            level.setBlock(worldPosition, getBlockState().setValue(RuettelpultBlock.FLASCHEN, n), Block.UPDATE_ALL);
        }
        signalisiere();
    }

    /** Fuer den Befehl: so tun, als stuenden die Flaschen schon laenger hier. */
    public void altere(final double tage)
    {
        final long t = (long) (tage * Config.ticks(TAG));
        if (laeuft())
        {
            beginn -= t;
        }
        else
        {
            hefeSeit -= t;
            letztes -= t;
        }
        geaendert();
    }

    // ---------------------------------------------------------------------------------------------------- Degorgieren

    /** Der Sekt aus dieser Flasche, wie er jetzt herauskaeme. */
    @Nullable
    public Gebraeu probe(final Gebraeu g)
    {
        final Hefestamm h = stamm();
        return h == null ? null : Sektrechner.fertig(g, zu ? zucker : regler[0], h, zu ? passt : Braurechner.passt(h, temperatur()), geruettelt, tage(),
                Register.alle(level.registryAccess(), Register.STIL));
    }

    /** Oeffnet die letzte oder alle Flaschen: Die Hefe schiesst heraus, der Sekt bleibt. */
    public List<ItemStack> degorgiere(final boolean alle)
    {
        final List<ItemStack> l = new ArrayList<>();
        if (!zu || laeuft())
        {
            return l;
        }
        for (int i = FLASCHEN - 1; i >= 0 && (alle || l.isEmpty()); i--)
        {
            final Gebraeu g = lager.getStackInSlot(i).get(Inhalt.GEBRAEU.get());
            if (g != null)
            {
                // Fehlt der Hefestamm inzwischen im Datapack, bleibt der Wein wenigstens Wein
                final Gebraeu sekt = probe(g);
                l.add(BierItem.mit(sekt == null ? g : sekt));
                lager.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
        if (flaschen().isEmpty())
        {
            zu = false;
            geruettelt = 0;
        }
        geaendert();
        arbeite();
        return l;
    }

    void degorgiere(final Player wer, final boolean alle)
    {
        final List<ItemStack> l = degorgiere(alle);
        if (l.isEmpty())
        {
            GeraetBlock.melde(wer, laeuft() ? "laeuft" : "nicht_zu");
            return;
        }
        for (final ItemStack s : l)
        {
            s.get(Inhalt.GEBRAEU.get()).stil().ifPresent(x -> Wissen.lerneStil(wer, x));
            wer.getInventory().placeItemBackInInventory(s);
        }
        level.playSound(null, worldPosition, SoundEvents.CHICKEN_EGG, SoundSource.BLOCKS, 1, 0.6F);
        if (level instanceof ServerLevel s)
        {
            s.sendParticles(ParticleTypes.CLOUD, worldPosition.getX() + 0.5, worldPosition.getY() + 1, worldPosition.getZ() + 0.5, 6, 0.15, 0.1, 0.15, 0.03);
        }
    }

    @Override
    public void knopf(final int nummer, final ServerPlayer wer)
    {
        if (nummer == DEGORGIEREN)
        {
            degorgiere(wer, true);
        }
    }

    // ---------------------------------------------------------------------------------------------------- Speichern

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.saveAdditional(tag, reg);
        tag.putBoolean("zu", zu);
        tag.putInt("zucker", zucker);
        tag.putString("hefe", hefe.toString());
        tag.putFloat("passt", passt);
        tag.putLong("hefeseit", hefeSeit);
        tag.putInt("geruettelt", geruettelt);
        tag.putLong("letztes", letztes);
        tag.putBoolean("kraft", kraft);
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.loadAdditional(tag, reg);
        zu = tag.getBoolean("zu");
        zucker = tag.getInt("zucker");
        final ResourceLocation h = ResourceLocation.tryParse(tag.getString("hefe"));
        hefe = h == null || h.getPath().isEmpty() ? Hefen.WILD : h;
        passt = tag.contains("passt") ? tag.getFloat("passt") : 1;
        hefeSeit = tag.getLong("hefeseit");
        geruettelt = tag.getInt("geruettelt");
        letztes = tag.getLong("letztes");
        kraft = tag.getBoolean("kraft");
        raum = tag.contains("raum") ? tag.getInt("raum") : raum;
    }

    @Override
    public CompoundTag getUpdateTag(final HolderLookup.Provider reg)
    {
        final CompoundTag t = super.getUpdateTag(reg);
        if (level != null)
        {
            t.putInt("raum", Klima.temperatur(level, worldPosition));
        }
        return t;
    }
}
