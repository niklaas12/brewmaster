package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Protokoll eines Suds mit allen Mengen, Temperaturen und Zeiten. Waechst von Geraet zu Geraet mit und steht auf der Rezeptkarte.
 *
 * @param schuettung was in den Maischbottich oder die Kelter kam
 * @param druck      Pressdruck der Kelter, 0 wenn gemaischt wurde
 * @param brand      Einstellungen der Brennblase
 */
public record Rezept(String name, String braumeister, List<Posten> schuettung, int maischTemperatur, int maischSekunden, List<Gabe> gaben,
                     List<ResourceLocation> hefen, int gaerTemperatur, List<Posten> kalt, Optional<ResourceLocation> holz, int reifetage, int standzeit, int druck, Brand brand)
{
    public static final Rezept LEER = new Rezept("", "", List.of(), 0, 0, List.of(), List.of(), 0, List.of(), Optional.empty(), 0, 0, 0, Brand.KEINER);
    public static final Codec<Rezept> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("name", "").forGetter(Rezept::name),
            Codec.STRING.optionalFieldOf("braumeister", "").forGetter(Rezept::braumeister),
            Posten.CODEC.listOf().optionalFieldOf("schuettung", List.of()).forGetter(Rezept::schuettung),
            Codec.INT.optionalFieldOf("maisch_temperatur", 0).forGetter(Rezept::maischTemperatur),
            Codec.INT.optionalFieldOf("maisch_sekunden", 0).forGetter(Rezept::maischSekunden),
            Gabe.CODEC.listOf().optionalFieldOf("gaben", List.of()).forGetter(Rezept::gaben),
            ResourceLocation.CODEC.listOf().optionalFieldOf("hefen", List.of()).forGetter(Rezept::hefen),
            Codec.INT.optionalFieldOf("gaer_temperatur", 0).forGetter(Rezept::gaerTemperatur),
            Posten.CODEC.listOf().optionalFieldOf("kalt", List.of()).forGetter(Rezept::kalt),
            ResourceLocation.CODEC.optionalFieldOf("holz").forGetter(Rezept::holz),
            Codec.INT.optionalFieldOf("reifetage", 0).forGetter(Rezept::reifetage),
            Codec.INT.optionalFieldOf("standzeit", 0).forGetter(Rezept::standzeit),
            Codec.INT.optionalFieldOf("druck", 0).forGetter(Rezept::druck),
            Brand.CODEC.optionalFieldOf("brand", Brand.KEINER).forGetter(Rezept::brand)
    ).apply(i, Rezept::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Rezept> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

    public Rezept mitMaische(final List<Posten> posten, final int temperatur, final int sekunden)
    {
        return new Rezept(name, braumeister, List.copyOf(posten), temperatur, sekunden, gaben, hefen, gaerTemperatur, kalt, holz, reifetage, standzeit, druck, brand);
    }

    public Rezept mitKelter(final List<Posten> posten, final int stand, final int pressdruck)
    {
        return new Rezept(name, braumeister, List.copyOf(posten), maischTemperatur, maischSekunden, gaben, hefen, gaerTemperatur, kalt, holz, reifetage, stand, pressdruck, brand);
    }

    public boolean gekeltert()
    {
        return druck > 0;
    }

    public Rezept mitGaben(final List<Gabe> g)
    {
        return new Rezept(name, braumeister, schuettung, maischTemperatur, maischSekunden, List.copyOf(g), hefen, gaerTemperatur, kalt, holz, reifetage, standzeit, druck, brand);
    }

    public Rezept mitGaerung(final List<ResourceLocation> h, final int temperatur, final List<Posten> k)
    {
        return new Rezept(name, braumeister, schuettung, maischTemperatur, maischSekunden, gaben, List.copyOf(h), temperatur, zusammen(kalt, k), holz, reifetage, standzeit, druck, brand);
    }

    public Rezept mitReife(final Optional<ResourceLocation> h, final int tage, final List<Posten> k)
    {
        return new Rezept(name, braumeister, schuettung, maischTemperatur, maischSekunden, gaben, hefen, gaerTemperatur, zusammen(kalt, k), h, tage, standzeit, druck, brand);
    }

    public Rezept mitName(final String n, final String wer)
    {
        return new Rezept(n, wer, schuettung, maischTemperatur, maischSekunden, gaben, hefen, gaerTemperatur, kalt, holz, reifetage, standzeit, druck, brand);
    }

    public Rezept mitBrand(final Brand b)
    {
        return new Rezept(name, braumeister, schuettung, maischTemperatur, maischSekunden, gaben, hefen, gaerTemperatur, kalt, holz, reifetage, standzeit, druck, b);
    }

    /** Alle Zutaten ohne Hefe und Holz, in der Reihenfolge ihrer Zugabe. */
    public Stream<Posten> zutaten()
    {
        return Stream.of(schuettung.stream(), gaben.stream().map(Gabe::posten), brand.korb().stream(), kalt.stream()).flatMap(s -> s);
    }

    private static List<Posten> zusammen(final List<Posten> a, final List<Posten> b)
    {
        final List<Posten> l = new ArrayList<>(a);
        l.addAll(b);
        return List.copyOf(l);
    }
}
