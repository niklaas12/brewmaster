package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Ein unveraenderliches Geschmacksprofil: je {@link Aroma} eine Staerke ab 0. */
public final class Aromen
{
    public static final Aromen LEER = new Aromen(new float[Aroma.ANZAHL]);
    public static final Codec<Aromen> CODEC = Codec.unboundedMap(Aroma.CODEC, Codec.FLOAT).xmap(Aromen::aus, Aromen::karte);
    public static final StreamCodec<ByteBuf, Aromen> STREAM_CODEC = new StreamCodec<>()
    {
        @Override
        public Aromen decode(final ByteBuf b)
        {
            final float[] w = new float[Aroma.ANZAHL];
            for (int i = 0; i < w.length; i++)
            {
                w[i] = b.readFloat();
            }
            return new Aromen(w);
        }

        @Override
        public void encode(final ByteBuf b, final Aromen a)
        {
            for (final float f : a.werte)
            {
                b.writeFloat(f);
            }
        }
    };

    private final float[] werte;

    private Aromen(final float[] werte)
    {
        this.werte = werte;
    }

    public static Aromen aus(final Map<Aroma, Float> karte)
    {
        final float[] w = new float[Aroma.ANZAHL];
        karte.forEach((a, f) -> w[a.ordinal()] = Math.max(0, f));
        return new Aromen(w);
    }

    public static Aromen von(final Aroma a, final double wert)
    {
        return LEER.plus(a, wert);
    }

    public Map<Aroma, Float> karte()
    {
        final Map<Aroma, Float> m = new LinkedHashMap<>();
        for (final Aroma a : Aroma.values())
        {
            if (werte[a.ordinal()] > 0)
            {
                m.put(a, werte[a.ordinal()]);
            }
        }
        return m;
    }

    public float wert(final Aroma a)
    {
        return werte[a.ordinal()];
    }

    public Aromen plus(final Aroma a, final double wert)
    {
        final float[] w = werte.clone();
        w[a.ordinal()] = (float) Math.max(0, w[a.ordinal()] + wert);
        return new Aromen(w);
    }

    public Aromen plus(final Aromen andere, final double faktor)
    {
        final float[] w = werte.clone();
        for (int i = 0; i < w.length; i++)
        {
            w[i] = (float) Math.max(0, w[i] + andere.werte[i] * faktor);
        }
        return new Aromen(w);
    }

    public Aromen mal(final double faktor)
    {
        return LEER.plus(this, faktor);
    }

    public float summe()
    {
        float s = 0;
        for (final float f : werte)
        {
            s += f;
        }
        return s;
    }

    /** Anteile in Prozent, auf eine Nachkommastelle. Ohne jedes Aroma bleibt es leer. */
    public Aromen prozent()
    {
        final float s = summe();
        if (s <= 0)
        {
            return LEER;
        }
        final float[] w = new float[werte.length];
        for (int i = 0; i < w.length; i++)
        {
            w[i] = Math.round(werte[i] * 1000 / s) / 10F;
        }
        return new Aromen(w);
    }

    /** Das staerkste Aroma. Bei Gleichstand gewinnt das vordere, so ist das Ergebnis immer eindeutig. */
    public Aroma leit()
    {
        return rang(null);
    }

    public Aroma zweites()
    {
        return rang(leit());
    }

    private Aroma rang(final Aroma ohne)
    {
        Aroma best = ohne == Aroma.MALZIG ? Aroma.SUESS : Aroma.MALZIG;
        for (final Aroma a : Aroma.values())
        {
            if (a != ohne && werte[a.ordinal()] > werte[best.ordinal()])
            {
                best = a;
            }
        }
        return best;
    }

    @Override
    public boolean equals(final Object o)
    {
        return o instanceof Aromen a && Arrays.equals(werte, a.werte);
    }

    @Override
    public int hashCode()
    {
        return Arrays.hashCode(werte);
    }

    @Override
    public String toString()
    {
        return karte().toString();
    }
}
