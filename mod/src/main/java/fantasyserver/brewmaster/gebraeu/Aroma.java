package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.StringRepresentable;

/** Die neun Geschmacksrichtungen. Die Reihenfolge ist Teil des Netzwerkformats von {@link Aromen}. */
public enum Aroma implements StringRepresentable
{
    MALZIG(0xC98B3C),
    SUESS(0xE8A0B4),
    BITTER(0x6E9B4F),
    ROESTIG(0x6B4630),
    RAUCHIG(0x8A8A92),
    FRUCHTIG(0xD9553F),
    BLUMIG(0xB48BD6),
    WUERZIG(0xD07A2C),
    SAUER(0xC9CF3E);

    public static final Codec<Aroma> CODEC = StringRepresentable.fromEnum(Aroma::values);
    public static final int ANZAHL = values().length;

    private final String id = name().toLowerCase(java.util.Locale.ROOT);
    private final int farbe;

    Aroma(final int farbe)
    {
        this.farbe = farbe;
    }

    public int farbe()
    {
        return farbe;
    }

    public MutableComponent text()
    {
        return Component.translatable("aroma.brewmaster." + id);
    }

    @Override
    public String getSerializedName()
    {
        return id;
    }
}
