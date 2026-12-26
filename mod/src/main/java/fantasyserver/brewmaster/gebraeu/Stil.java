package fantasyserver.brewmaster.gebraeu;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.botanik.sorte.Lese;
import fantasyserver.brewmaster.zutat.Profil;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * Ein erkannter Stil. Er gibt nur den Namen, nie eine Wirkung.
 *
 * @param prioritaet bei mehreren Treffern gewinnt die hoechste
 * @param werte      Bereiche fuer {@code ebc, alkohol, bitter, extrakt, rest, rot, spaetlese, eiswein} und die Anteile der Aromen in Prozent
 * @param leit       eines dieser Aromen ist das staerkste (leer = egal)
 * @param hefen      einer dieser Staemme ist im Sud (leer = egal)
 * @param quellen    eine dieser Zutaten oder Gruppen ({@code gruppe/beere}) ist im Sud (leer = egal), {@code gruppe/holz} meint das Fassholz
 * @param ohne       keine dieser Zutaten oder Gruppen ist im Sud
 * @param haupt      die Zutat mit der groessten Menge ist eine davon (leer = egal)
 * @param arten      Getraenkearten, fuer die der Stil gilt
 * @param perlt      gilt nur nach der Flaschengaerung, dann zaehlen auch {@code druck, klar, tage}. Zutaten und Hefen kennt die Flasche nicht mehr
 * @param basis      Schnaps: woraus er gebrannt ist (leer = egal)
 * @param grund      einer dieser Stile war es vor der Flaschengaerung (leer = egal)
 */
public record Stil(int prioritaet, Map<String, List<Float>> werte, List<Aroma> leit, List<ResourceLocation> hefen, List<String> quellen, List<String> ohne,
                   List<String> haupt, List<Getraenkeart> arten, boolean perlt, List<ResourceLocation> grund, List<Getraenkeart> basis)
{
    public static final Codec<Stil> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("prioritaet", 0).forGetter(Stil::prioritaet),
            Codec.unboundedMap(Codec.STRING, Codec.FLOAT.listOf(2, 2)).optionalFieldOf("werte", Map.of()).forGetter(Stil::werte),
            Aroma.CODEC.listOf().optionalFieldOf("leit", List.of()).forGetter(Stil::leit),
            ResourceLocation.CODEC.listOf().optionalFieldOf("hefen", List.of()).forGetter(Stil::hefen),
            Codec.STRING.listOf().optionalFieldOf("quellen", List.of()).forGetter(Stil::quellen),
            Codec.STRING.listOf().optionalFieldOf("ohne", List.of()).forGetter(Stil::ohne),
            Codec.STRING.listOf().optionalFieldOf("haupt", List.of()).forGetter(Stil::haupt),
            net.minecraft.util.StringRepresentable.fromEnum(Getraenkeart::values).listOf().optionalFieldOf("arten", List.of(Getraenkeart.BIER)).forGetter(Stil::arten),
            Codec.BOOL.optionalFieldOf("perlt", false).forGetter(Stil::perlt),
            ResourceLocation.CODEC.listOf().optionalFieldOf("grund", List.of()).forGetter(Stil::grund),
            net.minecraft.util.StringRepresentable.fromEnum(Getraenkeart::values).listOf().optionalFieldOf("basis", List.of()).forGetter(Stil::basis)
    ).apply(i, Stil::new));

    /** Der passende Stil mit der hoechsten Prioritaet, bei Gleichstand der erste im Alphabet. */
    static Optional<ResourceLocation> bester(final Map<ResourceLocation, Stil> stile, final Predicate<Stil> trifft)
    {
        return stile.entrySet().stream().filter(e -> trifft.test(e.getValue()))
                .max((x, y) -> x.getValue().prioritaet() != y.getValue().prioritaet() ? x.getValue().prioritaet() - y.getValue().prioritaet()
                        : y.getKey().compareTo(x.getKey())).map(Map.Entry::getKey);
    }

    /** Art, Zahlen und Leitaroma stimmen. */
    private boolean passt(final Gebraeu g, @Nullable final Sud s)
    {
        if (!arten.contains(g.typ()) || !basis.isEmpty() && !basis.contains(g.brand().basis()))
        {
            return false;
        }
        for (final Map.Entry<String, List<Float>> e : werte.entrySet())
        {
            final float w = wert(e.getKey(), g, s);
            if (!(w >= e.getValue().get(0) && w <= e.getValue().get(1)))
            {
                return false;
            }
        }
        return leit.isEmpty() || leit.contains(g.aromen().leit());
    }

    /** Fuer Flaschen aus dem Ruettelpult. */
    public boolean trifftPerlend(final Gebraeu g)
    {
        return perlt && passt(g, null) && (grund.isEmpty() || g.wein().perlage().grund().filter(grund::contains).isPresent());
    }

    public boolean trifft(final Gebraeu g, final Sud s, final Map<ResourceLocation, Profil> profile)
    {
        return !perlt && passt(g, s)
                && (hefen.isEmpty() || s.rezept().hefen().stream().anyMatch(hefen::contains))
                && (quellen.isEmpty() || enthaelt(quellen, s, profile))
                && (haupt.isEmpty() || s.rezept().zutaten().max((a, b) -> a.menge() - b.menge()).filter(p -> gemeint(haupt, p, profile)).isPresent())
                && (ohne.isEmpty() || !enthaelt(ohne, s, profile));
    }

    private static boolean enthaelt(final List<String> gesucht, final Sud s, final Map<ResourceLocation, Profil> profile)
    {
        return s.rezept().zutaten().anyMatch(p -> gemeint(gesucht, p, profile)) || s.rezept().holz().isPresent() && gesucht.contains("gruppe/holz");
    }

    private static boolean gemeint(final List<String> gesucht, final Posten p, final Map<ResourceLocation, Profil> profile)
    {
        final Profil x = profile.get(p.ware().quelle());
        return gesucht.contains(p.ware().quelle().toString()) || x != null && gesucht.contains("gruppe/" + x.gruppe());
    }

    /** Wie viel Prozent aller Zutaten Trauben dieser Lese sind. */
    private static float anteil(@Nullable final Sud s, final Lese lese)
    {
        if (s == null)
        {
            return Float.NaN;
        }
        final int alle = s.rezept().zutaten().mapToInt(Posten::menge).sum();
        return alle == 0 ? 0 : 100F * s.rezept().zutaten().filter(p -> p.ware().lese() == lese).mapToInt(Posten::menge).sum() / alle;
    }

    private static float wert(final String name, final Gebraeu g, @Nullable final Sud s)
    {
        return switch (name)
        {
            case "ebc" -> g.ebc();
            case "alkohol" -> g.alkohol();
            case "bitter" -> g.bitter();
            case "extrakt" -> s == null ? Float.NaN : s.extrakt();
            case "durchgaenge" -> g.brand().durchgaenge();
            case "druck" -> g.wein().perlage().druck();
            case "klar" -> g.wein().perlage().klar();
            case "tage" -> g.wein().perlage().tage();
            case "rest" -> g.wein().rest();
            case "rot" -> g.wein().rot();
            case "spaetlese" -> anteil(s, Lese.SPAETLESE);
            case "eiswein" -> anteil(s, Lese.EISWEIN);
            default -> {
                for (final Aroma a : Aroma.values())
                {
                    if (a.getSerializedName().equals(name))
                    {
                        yield g.aromen().wert(a);
                    }
                }
                yield Float.NaN;
            }
        };
    }
}
