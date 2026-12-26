package fantasyserver.brewmaster.zutat;

import fantasyserver.botanik.sorte.Lese;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Aromen;

import java.util.Optional;

/**
 * Was eine Zutat im Sud bewirkt.
 *
 * @param gruppe      getreide, hopfen, kraut, beere, traube, frucht, gemuese, nuss, honig, suess, wild, holz
 * @param aromen      Aroma je Stueck
 * @param zucker      direkt vergaerbarer Zucker je Stueck (1 = so viel wie ein Korn gut gemaischtes Malz)
 * @param staerke     Staerke je Stueck, wird erst mit Enzymen aus Malz zu Zucker
 * @param bitterkraft Bitterstoffe, die sich erst in der Hitze loesen (Hopfen etwa 3 bis 14)
 * @param ebc         Farbe
 * @param fluechtig   wie schnell das Aroma in der Hitze verfliegt (0 = gar nicht, 1 = wie Hopfen)
 * @param hitze       welcher Teil des Aromas sich nur heiss loest (Gewuerze)
 * @param belastung   kostet Guete, wenn die Zutat im Sud ist (wilde Zutaten)
 * @param eigenheit   besondere Wirkung mit Kehrseite
 * @param rot         Farbe und Gerbstoff aus der Schale, 0 bis 1 (rote Trauben 1). Zaehlt nur beim Wein
 * @param nahrung     was ein Stueck der Hefe im Met an Nahrung gibt, unter 0 = wie in der Gruppe ueblich, siehe {@link #naehrt}
 */
public record Profil(String gruppe, Aromen aromen, float zucker, float staerke, float bitterkraft, float ebc, float fluechtig, float hitze, float belastung,
                     Optional<String> eigenheit, float rot, float nahrung)
{
    public static final Codec<Profil> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("gruppe").forGetter(Profil::gruppe),
            Aromen.CODEC.fieldOf("aromen").forGetter(Profil::aromen),
            Codec.FLOAT.optionalFieldOf("zucker", 0F).forGetter(Profil::zucker),
            Codec.FLOAT.optionalFieldOf("staerke", 0F).forGetter(Profil::staerke),
            Codec.FLOAT.optionalFieldOf("bitterkraft", 0F).forGetter(Profil::bitterkraft),
            Codec.FLOAT.optionalFieldOf("ebc", 3F).forGetter(Profil::ebc),
            Codec.FLOAT.optionalFieldOf("fluechtig", 0.5F).forGetter(Profil::fluechtig),
            Codec.FLOAT.optionalFieldOf("hitze", 0F).forGetter(Profil::hitze),
            Codec.FLOAT.optionalFieldOf("belastung", 0F).forGetter(Profil::belastung),
            Codec.STRING.optionalFieldOf("eigenheit").forGetter(Profil::eigenheit),
            Codec.FLOAT.optionalFieldOf("rot", 0F).forGetter(Profil::rot),
            Codec.FLOAT.optionalFieldOf("nahrung", -1F).forGetter(Profil::nahrung)
    ).apply(i, Profil::new));

    public Profil(final String gruppe, final Aromen aromen, final float zucker, final float staerke, final float bitterkraft, final float ebc, final float fluechtig, final float hitze,
                  final float belastung, final Optional<String> eigenheit)
    {
        this(gruppe, aromen, zucker, staerke, bitterkraft, ebc, fluechtig, hitze, belastung, eigenheit, 0, -1);
    }

    /** Honig allein laesst die Hefe hungern, Obst und Korn machen sie satt. */
    public float naehrt()
    {
        return nahrung >= 0 ? nahrung : switch (gruppe)
        {
            case "getreide", "beere", "traube", "frucht", "gemuese", "nuss" -> 1;
            case "wild" -> 0.5F;
            case "kraut" -> 0.25F;
            default -> 0;
        };
    }

    /** Ein Fuenftel des Aromas kommt vom Einschlag, die Menge bleibt gleich (docs/brewmaster/README.md, Zucht). */
    public Profil mitEinschlag(final Profil anderer)
    {
        final float menge = aromen.summe();
        return new Profil(gruppe, aromen.mal(0.8).plus(anderer.aromen.prozent(), menge * 0.2 / 100), zucker, staerke, bitterkraft, ebc, fluechtig, hitze, belastung,
                eigenheit.or(anderer::eigenheit), rot, nahrung);
    }

    /** Spaet gelesene Trauben sind suesser und milder. Gefrorene geben nur ab, was nicht gefriert: Zucker, Saeure und Aroma. */
    public Profil mitLese(final Lese lese)
    {
        if (lese == Lese.NORMAL)
        {
            return this;
        }
        final Aromen a = lese == Lese.EISWEIN ? aromen.mal(1.4) : aromen.plus(Aroma.SAUER, -0.3 * aromen.wert(Aroma.SAUER)).plus(Aroma.SUESS, 0.1);
        return new Profil(gruppe, a, zucker * (lese == Lese.EISWEIN ? 2F : 1.25F), staerke, bitterkraft, ebc, fluechtig, hitze, belastung, eigenheit, rot, nahrung);
    }

    /** Gueteklasse 1 bis 3 des Ernteguts. */
    public Profil mitKlasse(final int klasse)
    {
        final float f = klasse >= 3 ? 1.15F : klasse == 2 ? 1 : 0.9F;
        return new Profil(gruppe, aromen.mal(f), zucker * f, staerke * f, bitterkraft * f, ebc, fluechtig, hitze, belastung, eigenheit, rot, nahrung);
    }
}
