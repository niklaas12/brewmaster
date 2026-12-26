package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.Config;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.zutat.Roestung;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Darrt Malz und roestet alles andere: x Minuten bei y Grad, stufenlos. Holz macht Rauch, Kohle nicht. */
public class Darre extends GeraetBlockEntity
{
    private static final int GUT = 0;
    private static final int BRENNSTOFF = 1;
    private static final int AUSGABE = 2;

    private ItemStack arbeit = ItemStack.EMPTY;
    private int rezeptStelle;

    public Darre(final BlockPos pos, final BlockState state)
    {
        super(Inhalt.DARRE_BE.get(), GeraetArt.DARRE, pos, state);
    }

    /** Brennzeit in Ticks, die Temperatur und Dauer kosten. Eine Kohle reicht fuer helles Malz, starkes Roesten braucht mehrere. */
    public int bedarf()
    {
        return (int) (200 + regler[1] * 20 * 0.4 * regler[0] / 230.0);
    }

    /** Wie viele Stueck des Brennstoffs noetig sind, 0 ohne Brennstoff. */
    public int brennstoffbedarf()
    {
        final int je = lager.getStackInSlot(BRENNSTOFF).getBurnTime(null);
        return je <= 0 ? 0 : Math.max(1, (bedarf() + je - 1) / je);
    }

    public boolean raucht()
    {
        return lager.getStackInSlot(BRENNSTOFF).is(Inhalt.RAUCHHOLZ);
    }

    @Override
    public String hindernis()
    {
        if (laeuft())
        {
            return "laeuft";
        }
        if (lager.getStackInSlot(GUT).isEmpty())
        {
            return "roestgut";
        }
        final int noetig = brennstoffbedarf();
        return noetig <= 0 || lager.getStackInSlot(BRENNSTOFF).getCount() < noetig ? "brennstoff" : null;
    }

    @Override
    protected void beginne()
    {
        final Roestung r = new Roestung(regler[0], regler[1], raucht());
        final ItemStack holz = lager.getStackInSlot(BRENNSTOFF);
        final int noetig = brennstoffbedarf();
        rest(holz, noetig);
        lager.setStackInSlot(BRENNSTOFF, holz.copyWithCount(holz.getCount() - noetig));
        final Posten p = verbrauche(GUT);
        arbeit = new ItemStack(p.ware().keim() > 0 ? Inhalt.MALZ.get() : Inhalt.ROESTGUT.get(), p.menge());
        arbeit.set(Inhalt.WARE.get(), p.ware().geroestet(r));
        laufe(Config.ticks(regler[1] * 20.0));
    }

    @Override
    protected void vollende()
    {
        lege(AUSGABE, arbeit);
        arbeit = ItemStack.EMPTY;
    }

    /** Jeder Klick mit der Karte stellt die naechste Roestung aus dem Rezept ein. */
    @Override
    public boolean uebernimm(final Rezept r)
    {
        final List<Roestung> alle = r.zutaten().flatMap(p -> p.ware().roestung().stream()).distinct().toList();
        if (!alle.isEmpty())
        {
            final Roestung x = alle.get(rezeptStelle++ % alle.size());
            stelle(0, x.temperatur());
            stelle(1, x.sekunden());
        }
        return !alle.isEmpty();
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.saveAdditional(tag, reg);
        tag.put("arbeit", arbeit.saveOptional(reg));
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.loadAdditional(tag, reg);
        arbeit = ItemStack.parseOptional(reg, tag.getCompound("arbeit"));
    }
}
