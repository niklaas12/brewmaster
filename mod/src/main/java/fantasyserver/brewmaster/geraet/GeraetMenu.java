package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Menue aller Geraete. Plaetze kommen aus der {@link GeraetArt}, alle Werte liest das Bild direkt vom Geraet. */
public class GeraetMenu extends AbstractContainerMenu
{
    /** Breite und Hoehe des Bildes. Breiter als eine Truhe, damit alle Texte in voller Schriftgroesse passen. */
    public static final int BREITE = 240;
    public static final int HOEHE = 210;
    public static final int INVENTAR_X = 39;
    public static final int INVENTAR_Y = 128;

    private final GeraetBlockEntity geraet;

    public GeraetMenu(final int id, final Inventory inv, final RegistryFriendlyByteBuf daten)
    {
        this(id, inv, lies(inv, daten.readBlockPos()));
    }

    private static GeraetBlockEntity lies(final Inventory inv, final BlockPos pos)
    {
        if (inv.player.level().getBlockEntity(pos) instanceof GeraetBlockEntity g)
        {
            return g;
        }
        throw new IllegalStateException("Kein Geraet bei " + pos);
    }

    public GeraetMenu(final int id, final Inventory inv, final GeraetBlockEntity geraet)
    {
        super(Inhalt.GERAET_MENU.get(), id);
        this.geraet = geraet;
        for (int i = 0; i < geraet.art().plaetze().size(); i++)
        {
            final GeraetArt.Platz p = geraet.art().plaetze().get(i);
            addSlot(new SlotItemHandler(geraet.lager(), i, p.x(), p.y()));
        }
        for (int z = 0; z < 3; z++)
        {
            for (int s = 0; s < 9; s++)
            {
                addSlot(new Slot(inv, 9 + z * 9 + s, INVENTAR_X + s * 18, INVENTAR_Y + z * 18));
            }
        }
        for (int s = 0; s < 9; s++)
        {
            addSlot(new Slot(inv, s, INVENTAR_X + s * 18, INVENTAR_Y + 58));
        }
    }

    public GeraetBlockEntity geraet()
    {
        return geraet;
    }

    @Override
    public boolean stillValid(final Player player)
    {
        // Beim Grossgeraet zaehlt der Abstand zur Mitte des Wuerfels, der Kern liegt unten im Inneren
        return geraet.getLevel() != null && !geraet.isRemoved() && geraet.getLevel().getBlockEntity(geraet.getBlockPos()) == geraet
                && player.canInteractWithBlock(geraet.gross() ? geraet.getBlockPos().above() : geraet.getBlockPos(), geraet.gross() ? 6 : 4);
    }

    @Override
    public ItemStack quickMoveStack(final Player player, final int index)
    {
        final Slot slot = slots.get(index);
        if (!slot.hasItem())
        {
            return ItemStack.EMPTY;
        }
        final ItemStack s = slot.getItem();
        final ItemStack vorher = s.copy();
        final int eigene = geraet.art().plaetze().size();
        if (index < eigene ? !moveItemStackTo(s, eigene, slots.size(), true) : !moveItemStackTo(s, 0, eigene, false))
        {
            return ItemStack.EMPTY;
        }
        if (s.isEmpty())
        {
            slot.setByPlayer(ItemStack.EMPTY);
        }
        else
        {
            slot.setChanged();
        }
        slot.onTake(player, s);
        return vorher;
    }
}
