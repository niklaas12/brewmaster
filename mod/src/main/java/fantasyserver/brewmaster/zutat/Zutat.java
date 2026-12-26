package fantasyserver.brewmaster.zutat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * Eine Zutat, die keine anbaubare Sorte aus Botanik ist (Datapack: {@code data/<ns>/brewmaster/zutat}). Soll ihre Pflanze im Zuchtrahmen einen
 * Einschlag geben, gehoert dazu eine {@link fantasyserver.botanik.sorte.Fremdpflanze} mit der Kennung {@code <ns>:zutat/<name>}.
 *
 * @param gegenstaende Items oder #Tags. Fehlende Mods schaden nicht
 * @param klasse       Gueteklasse 1 bis 3. Was wild waechst, ist einfach, Honig ist gute Ware
 */
public record Zutat(List<String> gegenstaende, int klasse, Profil profil)
{
    public static final Codec<Zutat> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().fieldOf("gegenstaende").forGetter(Zutat::gegenstaende),
            Codec.intRange(1, 3).optionalFieldOf("klasse", 1).forGetter(Zutat::klasse),
            Profil.CODEC.fieldOf("profil").forGetter(Zutat::profil)
    ).apply(i, Zutat::new));
}
