package fantasyserver.brewmaster.hefe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.brewmaster.gebraeu.Aromen;

import java.util.List;
import java.util.Optional;

/**
 * Ein Hefestamm (Datapack: {@code data/<ns>/brewmaster/hefe}).
 *
 * @param minTemperatur unteres Ende des Fensters in Grad
 * @param maxTemperatur oberes Ende
 * @param vergaerung    welchen Teil des vergaerbaren Zuckers er umsetzt
 * @param alkoholgrenze ab hier stellt er die Arbeit ein, in Volumenprozent
 * @param tage          Gaerdauer in Spieltagen, wenn die Temperatur passt
 * @param reifung       verlaengert die Zeit bis zum Hoehepunkt im Reifefass
 * @param gegenstand    Item eines anderen Mods, das als dieser Stamm zaehlt
 * @param fund          wo er sich im Fangglas ansiedelt
 */
public record Hefestamm(int minTemperatur, int maxTemperatur, float vergaerung, float alkoholgrenze, float tage, float reifung, Aromen aromen, int farbe,
                        Optional<String> gegenstand, Optional<Fund> fund)
{
    public static final Codec<Hefestamm> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.fieldOf("min_temperatur").forGetter(Hefestamm::minTemperatur),
            Codec.INT.fieldOf("max_temperatur").forGetter(Hefestamm::maxTemperatur),
            Codec.FLOAT.fieldOf("vergaerung").forGetter(Hefestamm::vergaerung),
            Codec.FLOAT.fieldOf("alkoholgrenze").forGetter(Hefestamm::alkoholgrenze),
            Codec.FLOAT.fieldOf("tage").forGetter(Hefestamm::tage),
            Codec.FLOAT.optionalFieldOf("reifung", 1F).forGetter(Hefestamm::reifung),
            Aromen.CODEC.fieldOf("aromen").forGetter(Hefestamm::aromen),
            Codec.INT.optionalFieldOf("farbe", 0xE8D9B0).forGetter(Hefestamm::farbe),
            Codec.STRING.optionalFieldOf("gegenstand").forGetter(Hefestamm::gegenstand),
            Fund.CODEC.optionalFieldOf("fund").forGetter(Hefestamm::fund)
    ).apply(i, Hefestamm::new));

    /**
     * Umgebung, in der der Stamm lebt.
     *
     * @param minTemperatur Temperatur am Ort des Glases, von
     * @param maxTemperatur bis
     * @param hoehle        true = nur ohne Himmel, false = nur unter freiem Himmel, leer = egal
     * @param naehe         Bloecke oder #Tags, von denen einer in 4 Bloecken Umkreis steht (leer = egal)
     * @param gewicht       Vorrang, wenn mehrere Staemme passen
     */
    public record Fund(int minTemperatur, int maxTemperatur, Optional<Boolean> hoehle, List<String> naehe, int gewicht)
    {
        public static final Codec<Fund> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.INT.optionalFieldOf("min_temperatur", -50).forGetter(Fund::minTemperatur),
                Codec.INT.optionalFieldOf("max_temperatur", 60).forGetter(Fund::maxTemperatur),
                Codec.BOOL.optionalFieldOf("hoehle").forGetter(Fund::hoehle),
                Codec.STRING.listOf().optionalFieldOf("naehe", List.of()).forGetter(Fund::naehe),
                Codec.INT.optionalFieldOf("gewicht", 10).forGetter(Fund::gewicht)
        ).apply(i, Fund::new));
    }
}
