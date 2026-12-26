package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * Das fertige Getraenk im Krug.
 *
 * @param art        Schluessel aus {@link Getraenkeart}
 * @param aromen     Anteile in Prozent
 * @param guete      0 bis 100
 * @param auffaellig die ungewoehnlichste Zutat, gibt Bieren ohne Stil ihren Namen
 * @param name       Name vom Etikett oder leer
 * @param brautag    Spieltag des Abfuellens
 * @param wein       Suesse, Farbe und Jahrgang, nur fuer Flaschen
 * @param brand      nur fuer Schnaps
 */
public record Gebraeu(String art, Aromen aromen, float alkohol, int ebc, int bitter, int guete, Optional<String> eigenheit, Optional<ResourceLocation> stil,
                      Optional<ResourceLocation> auffaellig, String name, String braumeister, int brautag, int reifetage, Weinwerte wein, Brennwerte brand)
{
    /** Ab dieser Guete wirkt ein Getraenk mit Stufe III. */
    public static final int MEISTERLICH = 85;

    public static final Codec<Gebraeu> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.optionalFieldOf("art", "bier").forGetter(Gebraeu::art),
            Aromen.CODEC.fieldOf("aromen").forGetter(Gebraeu::aromen),
            Codec.FLOAT.optionalFieldOf("alkohol", 0F).forGetter(Gebraeu::alkohol),
            Codec.INT.optionalFieldOf("ebc", 8).forGetter(Gebraeu::ebc),
            Codec.INT.optionalFieldOf("bitter", 0).forGetter(Gebraeu::bitter),
            Codec.intRange(0, 100).fieldOf("guete").forGetter(Gebraeu::guete),
            Codec.STRING.optionalFieldOf("eigenheit").forGetter(Gebraeu::eigenheit),
            ResourceLocation.CODEC.optionalFieldOf("stil").forGetter(Gebraeu::stil),
            Zutaten.SCHLUESSEL.optionalFieldOf("auffaellig").forGetter(Gebraeu::auffaellig),
            Codec.STRING.optionalFieldOf("name", "").forGetter(Gebraeu::name),
            Codec.STRING.optionalFieldOf("braumeister", "").forGetter(Gebraeu::braumeister),
            Codec.INT.optionalFieldOf("brautag", 0).forGetter(Gebraeu::brautag),
            Codec.INT.optionalFieldOf("reifetage", 0).forGetter(Gebraeu::reifetage),
            Weinwerte.CODEC.optionalFieldOf("wein", Weinwerte.LEER).forGetter(Gebraeu::wein),
            Brennwerte.CODEC.optionalFieldOf("brand", Brennwerte.KEINE).forGetter(Gebraeu::brand)
    ).apply(i, Gebraeu::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Gebraeu> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

    /** Hoechste Stufe (0 = I). Mehr gibt es nie, egal was im Sud war. */
    public static final int HOECHSTE_STUFE = 2;
    public static final int HOECHSTDAUER = 10 * 60 * 20;
    private static final float SPUERBAR = 15;

    /** Nicht gebrannt. */
    public Gebraeu(final String art, final Aromen aromen, final float alkohol, final int ebc, final int bitter, final int guete, final Optional<String> eigenheit,
                   final Optional<ResourceLocation> stil, final Optional<ResourceLocation> auffaellig, final String name, final String braumeister, final int brautag, final int reifetage,
                   final Weinwerte wein)
    {
        this(art, aromen, alkohol, ebc, bitter, guete, eigenheit, stil, auffaellig, name, braumeister, brautag, reifetage, wein, Brennwerte.KEINE);
    }

    /** Ein Bier. */
    public Gebraeu(final String art, final Aromen aromen, final float alkohol, final int ebc, final int bitter, final int guete, final Optional<String> eigenheit,
                   final Optional<ResourceLocation> stil, final Optional<ResourceLocation> auffaellig, final String name, final String braumeister, final int brautag, final int reifetage)
    {
        this(art, aromen, alkohol, ebc, bitter, guete, eigenheit, stil, auffaellig, name, braumeister, brautag, reifetage, Weinwerte.LEER);
    }

    public Gebraeu mitStil(final Optional<ResourceLocation> s)
    {
        return new Gebraeu(art, aromen, alkohol, ebc, bitter, guete, eigenheit, s, auffaellig, name, braumeister, brautag, reifetage, wein, brand);
    }

    public Getraenkeart typ()
    {
        return Getraenkeart.von(art);
    }

    public int rgb()
    {
        return typ() == Getraenkeart.SCHNAPS ? Brennwerte.rgb(ebc, wein.rot()) : typ() == Getraenkeart.BIER ? Darrrechner.rgb(ebc) : Weinwerte.rgb(ebc, wein.rot());
    }

    public int stufe()
    {
        return guete >= MEISTERLICH ? 2 : guete >= 50 ? 1 : 0;
    }

    /** Dauer der Hauptwirkung in Ticks: 2 bis 10 Minuten, Alkohol verlaengert etwas, beim Schnaps nicht mehr als bei einem starken Wein. */
    public int dauer()
    {
        final double minuten = 2 + 7 * Math.pow(guete / 100.0, 1.5);
        return (int) Math.min(HOECHSTDAUER, minuten * (1 + (typ() == Getraenkeart.SCHNAPS ? Math.min(SPUERBAR, alkohol) : alkohol) * 0.015) * 60 * 20);
    }

    public boolean hatNebenwirkung()
    {
        return guete >= 70 && aromen.wert(aromen.zweites()) >= 10;
    }
}
