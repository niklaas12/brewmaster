package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.Config;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Laesst Getreide keimen. Laenger keimen gibt mehr Enzymkraft, zehrt aber vom Korn. */
public class Malztenne extends GeraetBlockEntity
{
    private ItemStack arbeit = ItemStack.EMPTY;
    private int rezeptStelle;

    public Malztenne(final BlockPos pos, final BlockState state)
    {
        super(Inhalt.MALZTENNE_BE.get(), GeraetArt.MALZTENNE, pos, state);
    }

    @Override
    public String hindernis()
    {
        return laeuft() ? "laeuft" : wasser <= 0 ? "wasser" : lager.getStackInSlot(0).isEmpty() ? "korn" : null;
    }

    @Override
    protected void beginne()
    {
        final Posten p = verbrauche(0);
        arbeit = new ItemStack(Inhalt.GRUENMALZ.get(), p.menge());
        arbeit.set(Inhalt.WARE.get(), p.ware().gekeimt(regler[0]));
        wasser--;
        laufe(Config.ticks(regler[0] * 20.0));
    }

    @Override
    protected void vollende()
    {
        lege(1, arbeit);
        arbeit = ItemStack.EMPTY;
    }

    /** Jeder Klick mit der Karte stellt die naechste Keimdauer aus dem Rezept ein. */
    @Override
    public boolean uebernimm(final Rezept r)
    {
        final List<Integer> alle = r.zutaten().map(p -> p.ware().keim()).filter(k -> k > 0).distinct().toList();
        if (!alle.isEmpty())
        {
            stelle(0, alle.get(rezeptStelle++ % alle.size()));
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
