package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * Was die zweite Gaerung in der Flasche hinterlaesst.
 *
 * @param druck Kohlensaeure in bar, 0 = stiller Wein
 * @param klar  wie viel Hefe geruettelt und entfernt ist, in Prozent
 * @param tage  Spieltage auf der Hefe
 * @param grund Stil des Weins, aus dem er wurde
 */
public record Perlage(float druck, int klar, int tage, Optional<ResourceLocation> grund)
{
    public static final Perlage KEINE = new Perlage(0, 0, 0, Optional.empty());
    public static final Codec<Perlage> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.FLOAT.fieldOf("druck").forGetter(Perlage::druck),
            Codec.INT.optionalFieldOf("klar", 0).forGetter(Perlage::klar),
            Codec.INT.optionalFieldOf("tage", 0).forGetter(Perlage::tage),
            ResourceLocation.CODEC.optionalFieldOf("grund").forGetter(Perlage::grund)
    ).apply(i, Perlage::new));

    public boolean da()
    {
        return druck > 0;
    }

    public boolean trueb()
    {
        return klar < 100;
    }
}
