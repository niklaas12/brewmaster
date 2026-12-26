package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Ein Sud auf dem Weg vom Maischbottich zum Reifefass. Unveraenderlich, jedes Geraet macht einen neuen daraus.
 *
 * @param phase      0 = Wuerze, 1 = gekocht, 2 = vergoren, 3 = gebrannt
 * @param extrakt    Stammwuerze in Grad Plato
 * @param vergaerbar Anteil des Extrakts, den Hefe umsetzen kann
 * @param aromen     Aromen als Staerke, noch keine Anteile
 * @param bitter     geloeste Bitterstoffe (wie IBU)
 * @param rohguete   Guete der Rohstoffe, 0 bis 100
 * @param abzug      was Fehler bisher an Guete kosten
 * @param alkohol    Volumenprozent
 * @param bonus      Guete durch gut gefuehrte Hefe
 * @param herkunft   woher der Zucker stammt, bestimmt die Art des Getraenks
 */
public record Sud(int phase, float extrakt, float vergaerbar, Aromen aromen, float bitter, float ebc, float rohguete, float abzug, float alkohol, float bonus,
                  Rezept rezept, Herkunft herkunft)
{
    public static final int WUERZE = 0;
    public static final int GEKOCHT = 1;
    public static final int VERGOREN = 2;
    public static final int GEBRANNT = 3;
    /** So viele Kruege ergibt ein Sud. */
    public static final int KRUEGE = 8;

    public static final Codec<Sud> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.intRange(0, 3).fieldOf("phase").forGetter(Sud::phase),
            Codec.FLOAT.fieldOf("extrakt").forGetter(Sud::extrakt),
            Codec.FLOAT.fieldOf("vergaerbar").forGetter(Sud::vergaerbar),
            Aromen.CODEC.fieldOf("aromen").forGetter(Sud::aromen),
            Codec.FLOAT.optionalFieldOf("bitter", 0F).forGetter(Sud::bitter),
            Codec.FLOAT.optionalFieldOf("ebc", 3F).forGetter(Sud::ebc),
            Codec.FLOAT.optionalFieldOf("rohguete", 0F).forGetter(Sud::rohguete),
            Codec.FLOAT.optionalFieldOf("abzug", 0F).forGetter(Sud::abzug),
            Codec.FLOAT.optionalFieldOf("alkohol", 0F).forGetter(Sud::alkohol),
            Codec.FLOAT.optionalFieldOf("bonus", 0F).forGetter(Sud::bonus),
            Rezept.CODEC.optionalFieldOf("rezept", Rezept.LEER).forGetter(Sud::rezept),
            Herkunft.CODEC.optionalFieldOf("herkunft", Herkunft.KORN).forGetter(Sud::herkunft)
    ).apply(i, Sud::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Sud> STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(CODEC);

    /** Ein Sud aus Malz. */
    public Sud(final int phase, final float extrakt, final float vergaerbar, final Aromen aromen, final float bitter, final float ebc, final float rohguete, final float abzug, final float alkohol,
               final float bonus, final Rezept rezept)
    {
        this(phase, extrakt, vergaerbar, aromen, bitter, ebc, rohguete, abzug, alkohol, bonus, rezept, Herkunft.KORN);
    }

    public Sud mitRezept(final Rezept r)
    {
        return new Sud(phase, extrakt, vergaerbar, aromen, bitter, ebc, rohguete, abzug, alkohol, bonus, r, herkunft);
    }

    public Sud mitAromen(final Aromen a)
    {
        return new Sud(phase, extrakt, vergaerbar, a, bitter, ebc, rohguete, abzug, alkohol, bonus, rezept, herkunft);
    }

    public Sud dunkler(final double mehr)
    {
        return new Sud(phase, extrakt, vergaerbar, aromen, bitter, (float) (ebc + mehr), rohguete, abzug, alkohol, bonus, rezept, herkunft);
    }

    public Sud mitAbzug(final double mehr)
    {
        return new Sud(phase, extrakt, vergaerbar, aromen, bitter, ebc, rohguete, (float) (abzug + mehr), alkohol, bonus, rezept, herkunft);
    }

    public Getraenkeart art()
    {
        return phase == GEBRANNT ? Getraenkeart.SCHNAPS : herkunft.art();
    }

    /** Farbe der Fluessigkeit fuer Bilder und Anzeigen. */
    public int rgb()
    {
        return phase == GEBRANNT ? Brennwerte.rgb(ebc, herkunft.rot()) : art() == Getraenkeart.BIER ? Darrrechner.rgb(ebc) : Weinwerte.rgb(ebc, herkunft.rot());
    }

    /** Was die Hefe uebrig laesst, in Grad Plato. Im Schnaps nur, was danach dazukam. */
    public float restextrakt()
    {
        return phase == GEBRANNT ? extrakt : Math.max(0, extrakt - alkohol / Braurechner.ALKOHOL_JE_GRAD);
    }
}
