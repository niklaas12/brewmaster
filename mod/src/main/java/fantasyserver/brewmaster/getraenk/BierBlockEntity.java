package fantasyserver.brewmaster.getraenk;

import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Merkt sich die abgestellten Kruege. */
public class BierBlockEntity extends BlockEntity
{
    private final List<ItemStack> kruege = new ArrayList<>();

    public BierBlockEntity(final BlockPos pos, final BlockState state)
    {
        super(Inhalt.BIER_BE.get(), pos, state);
    }

    public List<ItemStack> kruege()
    {
        return kruege;
    }

    public void stelle(final ItemStack krug)
    {
        kruege.add(krug.copyWithCount(1));
        geaendert();
    }

    public ItemStack nimm()
    {
        final ItemStack s = kruege.isEmpty() ? ItemStack.EMPTY : kruege.removeLast();
        geaendert();
        return s;
    }

    private void geaendert()
    {
        setChanged();
        if (level != null)
        {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_ALL);
        }
    }

    @Override
    protected void saveAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.saveAdditional(tag, reg);
        final ListTag l = new ListTag();
        kruege.forEach(k -> l.add(k.saveOptional(reg)));
        tag.put("kruege", l);
    }

    @Override
    protected void loadAdditional(final CompoundTag tag, final HolderLookup.Provider reg)
    {
        super.loadAdditional(tag, reg);
        kruege.clear();
        tag.getList("kruege", Tag.TAG_COMPOUND).forEach(t -> kruege.add(ItemStack.parseOptional(reg, (CompoundTag) t)));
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

    /** Nach neuen Daten neu zeichnen, die Farbe des Biers haengt daran. */
    @Override
    public void onDataPacket(final Connection net, final ClientboundBlockEntityDataPacket paket, final HolderLookup.Provider reg)
    {
        super.onDataPacket(net, paket, reg);
        if (level != null)
        {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_IMMEDIATE);
        }
    }
}
