package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.anlage.GrossGeraetBlock;
import fantasyserver.brewmaster.gebraeu.Kelterrechner;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sektrechner;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.zutat.Ware;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Gemeinsames aller Geraete: Plaetze, Regler, Wasser, Sud und die Zeit. Gerechnet wird mit Beginn und Dauer in Spielzeit, so laeuft ein
 * Vorgang auch weiter, waehrend der Chunk nicht geladen ist.
 */
public abstract class GeraetBlockEntity extends BlockEntity implements MenuProvider
{
    public static final int WASSER_VOLL = 4;
    /** So viel mehr als ein einfaches Geraet fasst ein Grossgeraet. */
    public static final int GROSS = 8;

    protected final GeraetArt art;
    protected final ItemStackHandler lager;
    protected final int[] regler;
    /** Spielzeit, zu der der Vorgang begann, oder -1. */
    protected long beginn = -1;
    protected int dauer;
    protected int wasser;
    @Nullable
    protected Sud sud;
    protected int portionen;
    /** Der letzte Spieler am Geraet. Sein Name steht auf dem Etikett. */
    protected String braumeister = "";

    protected GeraetBlockEntity(final BlockEntityType<?> typ, final GeraetArt art, final BlockPos pos, final BlockState state)
    {
        super(typ, pos, state);
        this.art = art;
        regler = art.regler().stream().mapToInt(GeraetArt.Regler::start).toArray();
        lager = new ItemStackHandler(art.plaetze().size())
        {
            @Override
            protected void onContentsChanged(final int slot)
            {
                geaendert();
            }

            @Override
            public boolean isItemValid(final int slot, final ItemStack stack)
            {
                return passt(slot, stack);
            }

            @Override
            public int getSlotLimit(final int slot)
            {
                return art.plaetze().get(slot).rolle() == GeraetArt.Rolle.FLASCHE ? 1 : super.getSlotLimit(slot);
            }

            /** Verkorkte Flaschen lassen sich nicht einfach herausnehmen, auch nicht im Menue. */
            @Override
            public ItemStack extractItem(final int slot, final int zahl, final boolean probe)
            {
                return gesperrt(slot) ? ItemStack.EMPTY : super.extractItem(slot, zahl, probe);
            }
        };
    }

    /** Dieser Platz gehoert gerade zu einem Vorgang und gibt nichts her. */
    protected boolean gesperrt(final int slot)
    {
        return false;
    }

    /** Die Regler lassen sich verstellen. */
    public boolean einstellbar()
    {
        return !laeuft();
    }

    // ---------------------------------------------------------------------------------------------------- Zustand

    public GeraetArt art()
    {
        return art;
    }

    public ItemStackHandler lager()
    {
        return lager;
    }

    public int regler(final int i)
    {
        return regler[i];
    }

    public int wasser()
    {
        return wasser;
    }

    @Nullable
    public Sud sud()
    {
        return sud;
    }

    public int portionen()
    {
        return portionen;
    }

    public boolean laeuft()
    {
        return dauer > 0;
    }

    public long beginn()
    {
        return beginn;
    }

    public int dauer()
    {
        return dauer;
    }

    /** 0 bis 1. */
    public float fortschritt()
    {
        return !laeuft() || level == null ? 0 : Math.max(0, Math.min(1, (level.getGameTime() - beginn) / (float) dauer));
    }

    public int restsekunden()
    {
        return !laeuft() || level == null ? 0 : (int) Math.max(0, (beginn + dauer - level.getGameTime()) / 20);
    }

    /** Als Grossgeraet aus Kupferblech aufgebaut. */
    public boolean gross()
    {
        return getBlockState().getBlock() instanceof GrossGeraetBlock;
    }

    private float spiegel = -1;
    private float spiegelZeit;

    /** Nur fuer das Bild: Der gezeigte Stand naehert sich dem echten, statt zu springen. */
    public float gleite(final float ziel, final float zeit)
    {
        final float weg = zeit - spiegelZeit;
        spiegelZeit = zeit;
        spiegel = spiegel < 0 || weg < 0 || weg > 100 ? ziel : spiegel + (ziel - spiegel) * Math.min(1, weg * 0.08F);
        return spiegel;
    }

    /** So viele Kruege fasst das Geraet. */
    public int fassung()
    {
        return gross() ? Sud.KRUEGE * GROSS : Sud.KRUEGE;
    }

    /** Vielfaches eines einfachen Suds. Zutatenmengen beziehen sich darauf: Im vollen Grossgeraet braucht derselbe Geschmack das Achtfache. */
    public double volumen()
    {
        return Math.max(1, portionen) / (double) Sud.KRUEGE;
    }

    /** Menge je einfachem Sud, wie sie im Rezept steht. */
    protected static Posten genormt(final Posten p, final double volumen)
    {
        return volumen == 1 ? p : new Posten(p.ware(), Math.max(1, (int) Math.round(p.menge() / volumen)));
    }

    /** Wo Reste und Ueberzaehliges herausfallen: ueber dem Geraet, beim Grossgeraet vor der Front. */
    protected BlockPos auswurf()
    {
        return gross() ? worldPosition.relative(getBlockState().getValue(GeraetBlock.RICHTUNG), 2) : worldPosition.above();
    }

    /** Der Sud ist so weit, dass er in die Sudkanne kann. */
    public boolean sudFertig()
    {
        return sud != null && !laeuft();
    }

    // ---------------------------------------------------------------------------------------------------- Ablauf

    /** @return Schluessel des Grundes, warum es nicht losgehen kann, oder null */
    @Nullable
    public abstract String hindernis();

    /** Verbraucht die Zutaten und setzt den Vorgang in Gang. {@link #hindernis} ist vorher geprueft. */
    protected abstract void beginne();

    /** Die Zeit ist um. */
    protected abstract void vollende();

    /** Welche Phase das Geraet annimmt. */
    protected boolean nimmtPhase(final Sud s)
    {
        return false;
    }

    /** So viele Kruege dieses Suds passen noch hinein. Derselbe Sud laesst sich nachfuellen, ein anderer nicht dazumischen. */
    public int frei(final Sud s)
    {
        if (laeuft())
        {
            return 0;
        }
        if (sud == null)
        {
            return nimmtPhase(s) ? fassung() : 0;
        }
        return sud.equals(s) ? fassung() - portionen : 0;
    }

    /** Das Geraet hat seinen Schritt getan: Pumpen duerfen den Sud weiterfoerdern. */
    public boolean abgabebereit()
    {
        return false;
    }

    public final boolean starte(@Nullable final Player wer)
    {
        if (level == null || level.isClientSide() || hindernis() != null)
        {
            return false;
        }
        if (wer != null)
        {
            braumeister = wer.getGameProfile().getName();
        }
        beginne();
        geaendert();
        return true;
    }

    protected void laufe(final int ticks)
    {
        beginn = level.getGameTime();
        dauer = Math.max(1, ticks);
        zeige(true);
    }

    protected void zeige(final boolean an)
    {
        if (level == null)
        {
            return;
        }
        zeige(worldPosition, an);
        if (gross())
        {
            // Der Dampf steigt aus dem Teil oben in der Mitte
            zeige(worldPosition.offset(GrossGeraetBlock.versatz(GrossGeraetBlock.OBEN_MITTE, getBlockState().getValue(GeraetBlock.RICHTUNG))), an);
        }
    }

    private void zeige(final BlockPos p, final boolean an)
    {
        final BlockState s = level.getBlockState(p);
        if (s.is(getBlockState().getBlock()) && s.getValue(GeraetBlock.AN) != an)
        {
            level.setBlock(p, s.setValue(GeraetBlock.AN, an), Block.UPDATE_ALL);
        }
    }

    /** So soll der Block aussehen: Es arbeitet etwas darin. */
    protected boolean aktiv()
    {
        return laeuft();
    }

    /** Nach dem Aufstellen eines gefuellten Geraets stimmt das Bild des Blocks noch nicht. */
    public void frischeAuf()
    {
        if (level != null && !level.isClientSide())
        {
            zeige(aktiv());
        }
    }

    // ---------------------------------------------------------------------------------------------------- Komparator

    private static final int SIGNALTAKT = 20;
    private int gemeldet = -1;

    /** Komparator: 1 bis 14 Fortschritt, 15 = Sud fertig, 0 = leer. */
    public int signal()
    {
        return laeuft() ? 1 + (int) (fortschritt() * 13) : sud != null ? 15 : 0;
    }

    /** Sagt Komparatoren Bescheid, wenn sich das Signal geaendert hat. Beim Grossgeraet stehen sie an den aeusseren Bloecken. */
    protected void signalisiere()
    {
        if (level == null || level.isClientSide() || signal() == gemeldet)
        {
            return;
        }
        gemeldet = signal();
        final Block block = getBlockState().getBlock();
        if (gross())
        {
            for (int t = 0; t < GrossGeraetBlock.TEILE; t++)
            {
                level.updateNeighbourForOutputSignal(worldPosition.offset(GrossGeraetBlock.versatz(t, getBlockState().getValue(GeraetBlock.RICHTUNG))), block);
            }
        }
        else
        {
            level.updateNeighbourForOutputSignal(worldPosition, block);
        }
    }

    public static void tick(final Level level, final BlockPos pos, final BlockState state, final GeraetBlockEntity g)
    {
        if (g.laeuft() && level.getGameTime() >= g.beginn + g.dauer)
        {
            g.fertig();
        }
        else if (g.laeuft() && (level.getGameTime() + (pos.hashCode() & 0xFFFF)) % SIGNALTAKT == 0)
        {
            g.signalisiere();
        }
    }

    /** Beendet den Vorgang, auch vorzeitig durch den Befehl. */
    public void fertig()
    {
        if (laeuft())
        {
            vollende();
            beginn = -1;
            dauer = 0;
            zeige(false);
            geaendert();
        }
    }

    public void stelle(final int i, final int wert)
    {
        if (i >= 0 && i < regler.length && einstellbar())
        {
            regler[i] = art.regler().get(i).gueltig(wert);
            geaendert();
        }
    }

    /**
     * Traegt die Einstellungen eines Rezepts in die Regler ein.
     *
     * @return false, wenn das Rezept fuer dieses Geraet nichts enthaelt
     */
    public boolean uebernimm(final Rezept r)
    {
        return false;
    }

    /** Knopf mit eigener Bedeutung im Menue. */
    public void knopf(final int nummer, final ServerPlayer wer)
    {
    }

    public void benenne(final String name)
    {
    }

    public void giesseEin(final Sud s, final int zahl, final Player wer)
    {
        fuelle(s, zahl, wer.getGameProfile().getName());
    }

    /** Fuellt Sud ein oder nach. {@link #frei} ist vorher geprueft. */
    public void fuelle(final Sud s, final int zahl, final String wer)
    {
        if (sud == null)
        {
            sud = s;
            portionen = 0;
            braumeister = wer;
            neuGefuellt();
        }
        portionen = Math.min(fassung(), portionen + zahl);
        geaendert();
    }

    /** Ein neuer Sud ist im leeren Geraet angekommen. */
    protected void neuGefuellt()
    {
    }

    public String braumeister()
    {
        return braumeister;
    }

    public void entnimm(final int zahl)
    {
        portionen -= zahl;
        if (portionen <= 0)
        {
            leere();
        }
        else
        {
            geaendert();
        }
    }

    public void leere()
    {
        sud = null;
        portionen = 0;
        geaendert();
    }

    public boolean fuelleWasser()
    {
        if (!art.brauchtWasser() || wasser >= WASSER_VOLL)
        {
            return false;
        }
        // Ein Eimer reicht im einfachen Geraet fuer vier Sude, im Grossgeraet fuer einen
        wasser = gross() ? wasser + 1 : WASSER_VOLL;
        geaendert();
        return true;
    }

    // ---------------------------------------------------------------------------------------------------- Plaetze

    public Zutaten zutaten()
    {
        return Zutaten.von(level.registryAccess());
    }

    protected boolean passt(final int slot, final ItemStack stack)
    {
        if (level == null || slot < 0 || slot >= art.plaetze().size())
        {
            return false;
        }
        return switch (art.plaetze().get(slot).rolle())
        {
            case KORN -> zutaten().ware(stack).filter(this::keimfaehig).isPresent();
            case ROESTGUT -> zutaten().ware(stack).filter(w -> w.roestung().isEmpty() && !holz(w)).isPresent();
            case BRENNSTOFF -> stack.getBurnTime(null) > 0;
            case ZUTAT -> istGabe(stack);
            case OBST -> zutaten().ware(stack).filter(w -> w.roestung().isEmpty() && zutaten().profil(w.quelle()).filter(Kelterrechner::pressbar).isPresent()).isPresent();
            case HEFE -> Hefen.probe(level.registryAccess(), stack).isPresent();
            case AUFSATZ -> stack.is(Inhalt.KUEHLAUFSATZ.get()) || stack.is(Inhalt.HEIZAUFSATZ.get());
            case HOLZ -> stack.is(ItemTags.LOGS) || stack.is(ItemTags.PLANKS);
            case FLASCHE -> stack.has(Inhalt.GEBRAEU.get()) && Sektrechner.geeignet(stack.get(Inhalt.GEBRAEU.get()));
            case ZUCKER -> zutaten().ware(stack).filter(w -> zutaten().profil(w.quelle()).filter(p -> p.zucker() >= 0.5 && (p.gruppe().equals("suess") || p.gruppe().equals("honig"))).isPresent()).isPresent();
            case AUSGABE -> false;
        };
    }

    /** Taugt als Gabe. Was der Plan ablehnt, darf auch nicht von Hand hinein. */
    public boolean istGabe(final ItemStack stack)
    {
        return zutaten().ware(stack).filter(w -> !holz(w)).isPresent();
    }

    /** Holz gehoert nur ins Reifefass. */
    private boolean holz(final Ware w)
    {
        return zutaten().profil(w.quelle()).filter(p -> p.gruppe().equals("holz")).isPresent();
    }

    private boolean keimfaehig(final Ware w)
    {
        return w.keim() == 0 && w.roestung().isEmpty() && zutaten().profil(w.quelle()).filter(p -> p.gruppe().equals("getreide")).isPresent()
                && w.quelle().getPath().startsWith("sorte/");
    }

    /** Nimmt den ganzen Stapel aus einem Platz. Flaschen und Aehnliches bleiben als Rest und fallen neben das Geraet. */
    @Nullable
    protected Posten verbrauche(final int slot)
    {
        final ItemStack s = lager.getStackInSlot(slot);
        final Ware w = zutaten().ware(s).orElse(null);
        if (w == null)
        {
            return null;
        }
        final Posten p = new Posten(w, s.getCount());
        rest(s, s.getCount());
        lager.setStackInSlot(slot, ItemStack.EMPTY);
        return p;
    }

    protected void rest(final ItemStack s, final int zahl)
    {
        if (s.hasCraftingRemainingItem())
        {
            final ItemStack r = s.getCraftingRemainingItem();
            r.setCount(Math.min(r.getMaxStackSize(), zahl));
            Block.popResource(level, auswurf(), r);
            for (int uebrig = zahl - r.getCount(); uebrig > 0; uebrig -= r.getMaxStackSize())
            {
                Block.popResource(level, auswurf(), r.copyWithCount(Math.min(uebrig, r.getMaxStackSize())));
            }
        }
    }

    /** Legt in einen Ausgabeplatz, was hineinpasst. Der Rest faellt neben das Geraet, nichts geht verloren. */
    protected void lege(final int slot, final ItemStack s)
    {
        final ItemStack da = lager.getStackInSlot(slot);
        int rein = 0;
        if (da.isEmpty())
        {
            rein = s.getCount();
        }
        else if (ItemStack.isSameItemSameComponents(da, s))
        {
            rein = Math.min(s.getCount(), da.getMaxStackSize() - da.getCount());
        }
        if (rein > 0)
        {
            lager.setStackInSlot(slot, s.copyWithCount(da.getCount() + rein));
        }
        if (s.getCount() > rein)
        {
            Block.popResource(level, auswurf(), s.copyWithCount(s.getCount() - rein));
        }
    }

    protected boolean leer(final int von, final int bis)
    {
        for (int i = von; i < bis; i++)
        {
            if (!lager.getStackInSlot(i).isEmpty())
            {
                return false;
            }
        }
        return true;
    }

    /** Fuer Trichter: hinein nur in passende Plaetze, heraus nur Fertiges. */
    public IItemHandler anschluss()
    {
        return anschluss;
    }

    private final IItemHandler anschluss = new IItemHandler()
    {
        @Override
        public int getSlots()
        {
            return lager.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(final int slot)
        {
            return lager.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(final int slot, final ItemStack stack, final boolean probe)
        {
            return passt(slot, stack) ? lager.insertItem(slot, stack, probe) : stack;
        }

        @Override
        public ItemStack extractItem(final int slot, final int zahl, final boolean probe)
        {
            return art.plaetze().get(slot).rolle() == GeraetArt.Rolle.AUSGABE ? lager.extractItem(slot, zahl, probe) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(final int slot)
        {
            return lager.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(final int slot, final ItemStack stack)
        {
            return passt(slot, stack);
        }
    };

    // ---------------------------------------------------------------------------------------------------- Speichern

    protected void geaendert()
    {
        setChanged();
        if (level != null && !level.isClientSide())
        {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            signalisiere();
        }
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.saveAdditional(tag, reg);
        tag.put("lager", lager.serializeNBT(reg));
        tag.putIntArray("regler", regler);
        tag.putLong("beginn", beginn);
        tag.putInt("dauer", dauer);
        tag.putInt("wasser", wasser);
        tag.putInt("portionen", portionen);
        tag.putString("braumeister", braumeister);
        if (sud != null)
        {
            Sud.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, reg), sud).ifSuccess(t -> tag.put("sud", t));
        }
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.loadAdditional(tag, reg);
        final CompoundTag l = tag.getCompound("lager");
        // Die Zahl der Plaetze kommt immer aus der Geraeteart, nicht aus alten Speicherstaenden
        l.putInt("Size", art.plaetze().size());
        lager.deserializeNBT(reg, l);
        final int[] r = tag.getIntArray("regler");
        for (int i = 0; i < Math.min(r.length, regler.length); i++)
        {
            regler[i] = art.regler().get(i).gueltig(r[i]);
        }
        beginn = tag.contains("beginn") ? tag.getLong("beginn") : -1;
        dauer = tag.getInt("dauer");
        wasser = tag.getInt("wasser");
        portionen = tag.getInt("portionen");
        braumeister = tag.getString("braumeister");
        sud = tag.contains("sud") ? Sud.CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, reg), tag.get("sud")).result().orElse(null) : null;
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

    /** Enthaelt etwas, das beim Abbau im Geraet bleiben muss: Der Block faellt dann samt Inhalt. */
    public boolean gefuellt()
    {
        return laeuft() || sud != null;
    }

    /** Beim Zerlegen eines Grossgeraets bleibt nur, was in ein einfaches passt. */
    public void kuerze()
    {
        portionen = Math.min(portionen, Sud.KRUEGE);
    }

    public List<ItemStack> inhalt()
    {
        final List<ItemStack> l = new java.util.ArrayList<>();
        for (int i = 0; i < lager.getSlots(); i++)
        {
            if (!lager.getStackInSlot(i).isEmpty())
            {
                l.add(lager.getStackInSlot(i));
            }
        }
        return l;
    }

    // ---------------------------------------------------------------------------------------------------- Menue

    @Override
    public Component getDisplayName()
    {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(final int id, final Inventory inv, final Player player)
    {
        // Vor 0.4.4 umgestellte Faesser sehen noch leer aus
        frischeAuf();
        // Jahreszeit und Umgebung koennen sich seit dem letzten Abgleich geaendert haben
        geaendert();
        return new GeraetMenu(id, inv, this);
    }
}
