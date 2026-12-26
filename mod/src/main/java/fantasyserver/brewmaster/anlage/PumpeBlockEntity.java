package fantasyserver.brewmaster.anlage;

import fantasyserver.brewmaster.antrieb.Triebwerk;
import fantasyserver.brewmaster.geraet.Anzeige;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/** Schiebt jede Sekunde so viele Kruege weiter, wie Kraft ankommt. */
public class PumpeBlockEntity extends BlockEntity
{
    /** Mehr schafft eine Pumpe auch mit viel Kraft nicht. */
    public static final int HOECHSTENS = 8;
    /** Arbeit fuer eine Wasserfuellung, in Kruegen. */
    private static final int EIMER = 8;
    private static final int TAKT = 20;
    private static final int AUFFRISCHEN = 10;

    /** Kruege je Sekunde. */
    private float kraft;
    private float vorrat;
    /** Warum sie steht, oder leer, wenn sie foerdert. */
    private String grund = "kraft";
    private boolean neu = true;
    private int runde;

    public PumpeBlockEntity(final BlockPos pos, final BlockState state)
    {
        super(Inhalt.PUMPE_BE.get(), pos, state);
    }

    /** Vom Triebwerk: So viel Kraft kommt an. */
    public void treibe(final float k)
    {
        if (k != kraft)
        {
            kraft = k;
            melde();
        }
    }

    public float kraft()
    {
        return Math.min(HOECHSTENS, kraft);
    }

    public String grund()
    {
        return grund;
    }

    public Component auskunft()
    {
        return grund.isEmpty() ? Component.translatable("meldung.brewmaster.pumpe.foerdert", Anzeige.zahl(kraft())) : Component.translatable("meldung.brewmaster.pumpe." + grund);
    }

    static void tick(final Level level, final BlockPos pos, final BlockState state, final PumpeBlockEntity p)
    {
        if (p.neu || (level.getGameTime() + (pos.hashCode() & 0xFFFF)) % TAKT == 0)
        {
            if (p.neu || ++p.runde >= AUFFRISCHEN)
            {
                p.neu = false;
                p.runde = 0;
                Triebwerk.aktualisiere(level, pos);
            }
            p.arbeite(level, pos, level.getBlockState(pos));
        }
    }

    private void arbeite(final Level level, final BlockPos pos, final BlockState state)
    {
        final Direction vor = state.getValue(PumpeBlock.RICHTUNG);
        String warum = kraft <= 0 ? "kraft" : level.hasNeighborSignal(pos) ? "gesperrt" : "";
        Leitung.Fluss fluss = Leitung.Fluss.LEER;
        if (warum.isEmpty())
        {
            final Leitung ziel = Leitung.suche(level, pos, vor);
            final Leitung quelle = Leitung.suche(level, pos, vor.getOpposite());
            if (foerdereSud(quelle, ziel))
            {
                fluss = Leitung.Fluss.SUD;
            }
            else if (foerdereWasser(level, pos.relative(vor.getOpposite()), ziel))
            {
                fluss = Leitung.Fluss.WASSER;
            }
            else
            {
                vorrat = 0;
                warum = ziel.geraete().isEmpty() ? "ziel" : quelle.geraete().isEmpty() && !wasser(level, pos.relative(vor.getOpposite())) ? "quelle" : "wartet";
            }
            if (fluss != Leitung.Fluss.LEER || state.getValue(PumpeBlock.AN))
            {
                quelle.zeige(level, fluss);
                ziel.zeige(level, fluss);
            }
        }
        else if (state.getValue(PumpeBlock.AN))
        {
            Leitung.beruhige(level, pos);
        }
        final boolean an = fluss != Leitung.Fluss.LEER;
        if (state.getValue(PumpeBlock.AN) != an)
        {
            level.setBlock(pos, state.setValue(PumpeBlock.AN, an), Block.UPDATE_CLIENTS);
        }
        if (!warum.equals(grund))
        {
            grund = warum;
            melde();
        }
    }

    private boolean foerdereSud(final Leitung quelle, final Leitung ziel)
    {
        for (final GeraetBlockEntity q : quelle.geraete())
        {
            if (!q.abgabebereit())
            {
                continue;
            }
            for (final GeraetBlockEntity z : ziel.geraete())
            {
                final int frei = z == q ? 0 : z.frei(q.sud());
                if (frei > 0)
                {
                    vorrat += kraft();
                    final int zahl = Math.min((int) vorrat, Math.min(frei, q.portionen()));
                    if (zahl > 0)
                    {
                        vorrat -= zahl;
                        z.fuelle(q.sud(), zahl, q.braumeister());
                        q.entnimm(zahl);
                    }
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean wasser(final Level level, final BlockPos pos)
    {
        final FluidState f = level.isLoaded(pos) ? level.getFluidState(pos) : null;
        return f != null && f.is(FluidTags.WATER) && f.isSource();
    }

    private boolean foerdereWasser(final Level level, final BlockPos hinten, final Leitung ziel)
    {
        if (!wasser(level, hinten))
        {
            return false;
        }
        for (final GeraetBlockEntity z : ziel.geraete())
        {
            if (z.art().brauchtWasser() && z.wasser() < GeraetBlockEntity.WASSER_VOLL)
            {
                vorrat += kraft();
                if (vorrat >= EIMER)
                {
                    vorrat -= EIMER;
                    z.fuelleWasser();
                }
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------------------------------------------- Abgleich

    private void melde()
    {
        setChanged();
        if (level != null && !level.isClientSide())
        {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.saveAdditional(tag, reg);
        tag.putFloat("kraft", kraft);
        tag.putFloat("vorrat", vorrat);
        tag.putString("grund", grund);
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.loadAdditional(tag, reg);
        kraft = tag.getFloat("kraft");
        vorrat = tag.getFloat("vorrat");
        grund = tag.getString("grund");
    }

    @Override
    public CompoundTag getUpdateTag(final HolderLookup.Provider reg)
    {
        return saveCustomOnly(reg);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
