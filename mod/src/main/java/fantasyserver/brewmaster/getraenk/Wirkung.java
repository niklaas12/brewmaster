package fantasyserver.brewmaster.getraenk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.brewmaster.gebraeu.Aroma;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Optional;

/**
 * Was ein Leitaroma oder eine Eigenheit beim Trinken bewirkt (Datapack: {@code data/<ns>/brewmaster/wirkung}).
 *
 * @param art       Getraenkeart, z. B. bier
 * @param aroma     Leitaroma, fuer das der Eintrag gilt
 * @param eigenheit oder die Eigenheit, fuer die er gilt
 */
public record Wirkung(String art, Optional<Aroma> aroma, Optional<String> eigenheit, List<Effekt> effekte)
{
    public static final Codec<Wirkung> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("art", "bier").forGetter(Wirkung::art),
            Aroma.CODEC.optionalFieldOf("aroma").forGetter(Wirkung::aroma),
            Codec.STRING.optionalFieldOf("eigenheit").forGetter(Wirkung::eigenheit),
            Effekt.CODEC.listOf().fieldOf("effekte").forGetter(Wirkung::effekte)
    ).apply(i, Wirkung::new));

    /**
     * @param effekt       Statuseffekt, auch aus anderen Mods. Fehlt der Mod, entfaellt er
     * @param hoechststufe hoechste Stufe (0 = I). Mehr als III gibt es nie
     * @param dauer        Anteil an der Dauer des Getraenks
     */
    public record Effekt(ResourceLocation effekt, int hoechststufe, float dauer)
    {
        public static final Codec<Effekt> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("effekt").forGetter(Effekt::effekt),
                Codec.intRange(0, 2).optionalFieldOf("hoechststufe", 2).forGetter(Effekt::hoechststufe),
                Codec.floatRange(0, 1).optionalFieldOf("dauer", 1F).forGetter(Effekt::dauer)
        ).apply(i, Effekt::new));
    }
}
