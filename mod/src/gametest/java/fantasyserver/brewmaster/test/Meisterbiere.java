package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.botanik.sorte.Lese;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static fantasyserver.brewmaster.test.Mischung.malz;
import static fantasyserver.brewmaster.test.Mischung.rauchmalz;
import static fantasyserver.brewmaster.test.Mischung.roh;

/** Klassische Rezepte, wie sie ein Kenner brauen wuerde. Schluessel ist der Stil, der herauskommen soll. */
final class Meisterbiere
{
    private Meisterbiere()
    {
    }

    /** Dasselbe fuer die Kelter. */
    static Map<String, Mischung> weine()
    {
        final Map<String, Mischung> m = new LinkedHashMap<>();
        m.put("rotwein", new Mischung().mit(roh("sorte/rote_traube", 2), 24).kelter(10, 3).hefe(18, 8, "weinhefe"));
        m.put("weisswein", new Mischung().mit(roh("sorte/weisse_traube", 2), 24).kelter(1, 2).hefe(14, 6, "weinhefe"));
        m.put("rose", new Mischung().mit(roh("sorte/rote_traube", 2), 24).kelter(2, 2).hefe(14, 6, "weinhefe"));
        m.put("barrique", new Mischung().mit(roh("sorte/rote_traube", 2), 26).kelter(12, 3).holz("eiche").hefe(18, 9, "weinhefe"));
        m.put("auslese", new Mischung().mit(roh("sorte/weisse_traube", 2), 48).kelter(1, 3).hefe(16, 9, "weinhefe"));
        for (final String s : List.of("muskateller", "riesling", "spaetburgunder", "dornfelder", "traminer", "mitternachtsrebe"))
        {
            m.put(s, Mischung.sortenwein(s, Lese.NORMAL, 24));
        }
        m.put("riesling_spaetlese", Mischung.sortenwein("riesling", Lese.SPAETLESE, 22));
        m.put("riesling_eiswein", Mischung.sortenwein("riesling", Lese.EISWEIN, 20));
        m.put("apfelwein", new Mischung().mit(roh("zutat/apfel", 2), 22).kelter(2, 3).hefe(16, 4, "weinhefe"));
        m.put("cidre", new Mischung().mit(roh("zutat/apfel", 2), 11).kelter(2, 3).hefe(14, 3, "sekthefe"));
        m.put("kirschwein", new Mischung().mit(roh("zutat/kirsche", 2), 26).kelter(6, 3).hefe(18, 5, "weinhefe"));
        m.put("beerenwein", new Mischung().mit(roh("sorte/brombeere", 2), 18).mit(roh("sorte/himbeere", 2), 10).kelter(5, 2).hefe(18, 5, "weinhefe"));
        return m;
    }

    /** Bekannte Mete. Honig ist immer gute Ware, der Name ist zugleich der erwartete Stil. */
    /** Der Name ist der erwartete Stil. */
    static Map<String, Mischung> braende()
    {
        final Map<String, Mischung> m = new LinkedHashMap<>();
        m.put("korn", grundbier().brenne(2, 2, 4, 10));
        m.put("whisky", grundbier().holz("eiche").brenne(2, 2, 4, 14));
        m.put("rauchwhisky", new Mischung().mit(rauchmalz("gerste", 2, 85, 600), 18).maische(64).hefe(18, 16, "obergaerig").holz("eiche").brenne(2, 2, 4, 15));
        m.put("wodka", grundbier().brenne(3, 2, 4, 0));
        m.put("gin", grundbier().brenne(2, 2, 4, 2, new Posten(roh("sorte/wacholder", 2), 8), new Posten(roh("sorte/koriander", 2), 3)));
        m.put("weinbrand", new Mischung().mit(roh("sorte/weisse_traube", 2), 24).kelter(1, 2).hefe(14, 16, "weinhefe").holz("eiche").brenne(2, 2, 4, 12));
        m.put("kirschwasser", new Mischung().mit(roh("zutat/kirsche", 2), 26).kelter(6, 3).hefe(18, 12, "weinhefe").brenne(2, 1, 4, 5));
        m.put("apfelbrand", new Mischung().mit(roh("zutat/apfel", 2), 22).kelter(2, 3).hefe(16, 12, "weinhefe").brenne(2, 2, 4, 8));
        m.put("honigbrand", new Mischung().mit(roh("zutat/honig", 2), 16).mit(roh("zutat/honigwabe", 2), 3).honigwasser(60, 8).hefe(20, 14, "methefe").brenne(2, 2, 4, 8));
        m.put("honiglikoer", new Mischung().mit(roh("zutat/honig", 2), 16).mit(roh("zutat/honigwabe", 2), 3).honigwasser(60, 8).hefe(20, 14, "methefe").brenne(2, 2, 4, 8).likoer(roh("zutat/honig", 2), 5));
        m.put("magenbitter", new Mischung().mit(malz("gerste", 2, 85, 300), 18).maische(64).hefe(18, 3, "obergaerig").brenne(3, 2, 4, 0).likoer(roh("zutat/enzian", 2), 12));
        m.put("fruchtlikoer", grundbier().brenne(3, 2, 4, 0).likoer(roh("sorte/himbeere", 2), 10).likoer(roh("zutat/zucker", 1), 8));
        return m;
    }

    private static Mischung grundbier()
    {
        return new Mischung().mit(malz("gerste", 2, 85, 300), 18).maische(64).hefe(18, 14, "obergaerig");
    }

    static Map<String, Mischung> mete()
    {
        final Map<String, Mischung> m = new LinkedHashMap<>();
        m.put("met", new Mischung().mit(roh("zutat/honig", 2), 16).mit(roh("zutat/honigwabe", 2), 3).honigwasser(60, 8).hefe(20, 12, "methefe"));
        m.put("trockener_met", new Mischung().mit(roh("zutat/honig", 2), 14).mit(roh("zutat/honigwabe", 2), 3).honigwasser(60, 8).hefe(14, 12, "sekthefe"));
        m.put("suessmet", new Mischung().mit(roh("zutat/honig", 2), 36).mit(roh("zutat/honigwabe", 2), 3).honigwasser(60, 8).hefe(16, 14, "weinhefe"));
        m.put("koenigsmet", new Mischung().mit(roh("zutat/honig", 2), 28).mit(roh("zutat/honigwabe", 2), 3).honigwasser(60, 9).hefe(20, 18, "methefe"));
        m.put("metheglin", new Mischung().mit(roh("zutat/honig", 2), 16).mit(roh("zutat/honigwabe", 2), 3).honigwasser(62, 6).gekocht().gabe(roh("sorte/ingwer", 2), 7, 95, 120).gabe(roh("sorte/koriander", 2), 5, 85, 120).hefe(20, 12, "methefe"));
        m.put("melomel", new Mischung().mit(roh("zutat/honig", 2), 13).mit(roh("sorte/himbeere", 2), 10).honigwasser(60, 8).hefe(18, 10, "weinhefe"));
        m.put("pyment", new Mischung().mit(roh("zutat/honig", 2), 12).mit(roh("sorte/rote_traube", 2), 10).honigwasser(60, 8).hefe(18, 10, "weinhefe"));
        m.put("cyser", new Mischung().mit(roh("zutat/honig", 2), 12).mit(roh("zutat/apfel", 2), 12).honigwasser(60, 8).hefe(18, 10, "weinhefe"));
        m.put("braggot", new Mischung().mit(roh("zutat/honig", 2), 12).mit(malz("gerste", 2, 85, 300), 8).honigwasser(64, 6).gekocht().hefe(20, 10, "methefe"));
        return m;
    }

    static Map<String, Mischung> alle()
    {
        final Map<String, Mischung> m = new LinkedHashMap<>();
        m.put("pils", new Mischung().mit(malz("braugerste", 2, 80, 300), 16).maische(64).gabe(roh("sorte/saazer", 2), 7, 100, 240).gabe(roh("sorte/saazer", 2), 4, 80, 120).hefe(10, 4, "untergaerig"));
        m.put("helles", new Mischung().mit(malz("gerste", 2, 80, 300), 16).maische(66).gabe(roh("sorte/hallertauer", 2), 3, 100, 180).hefe(10, 4, "untergaerig"));
        m.put("maerzen", new Mischung().mit(malz("gerste", 2, 100, 480), 16).mit(malz("gerste", 2, 130, 300), 3).maische(67).gabe(roh("sorte/hallertauer", 2), 4, 100, 180).hefe(10, 5, "untergaerig"));
        m.put("weissbier", new Mischung().mit(malz("weizen", 2, 80, 300), 10).mit(malz("gerste", 2, 80, 300), 7).maische(66).gabe(roh("sorte/hallertauer", 2), 2, 100, 180).hefe(20, 3, "weizenhefe"));
        m.put("ipa", new Mischung().mit(malz("braugerste", 2, 85, 300), 18).maische(64).gabe(roh("sorte/cascade", 2), 6, 100, 300).gabe(roh("sorte/cascade", 2), 8, 78, 120).kalt(roh("sorte/cascade", 2), 8)
                .hefe(18, 3, "obergaerig"));
        m.put("stout", new Mischung().mit(malz("gerste", 2, 85, 300), 14).mit(malz("gerste", 2, 205, 420), 5).maische(68).gabe(roh("sorte/fuggle", 2), 5, 100, 240).hefe(18, 5, "obergaerig"));
        m.put("rauchbier", new Mischung().mit(rauchmalz("gerste", 2, 85, 600), 16).maische(67).gabe(roh("sorte/hallertauer", 2), 3, 100, 180).hefe(10, 5, "untergaerig"));
        m.put("grutbier", new Mischung().mit(malz("gerste", 2, 90, 360), 16).maische(66).gabe(roh("sorte/gagel", 2), 5, 95, 180).gabe(roh("sorte/schafgarbe", 2), 4, 80, 120).hefe(18, 4, "obergaerig"));
        m.put("berliner_weisse", new Mischung().mit(malz("weizen", 2, 80, 300), 6).mit(malz("gerste", 2, 80, 300), 5).maische(63).hefe(30, 3, "milchsaeure", "backhefe"));
        m.put("tripel", new Mischung().mit(malz("braugerste", 2, 80, 300), 22).maische(63).gabe(roh("zutat/zucker", 2), 5, 100, 120).gabe(roh("sorte/golding", 2), 4, 100, 180).hefe(24, 7, "klosterhefe"));
        m.put("kuerbisbier", new Mischung().mit(malz("gerste", 2, 95, 360), 14).mit(roh("zutat/kuerbis", 2), 6).maische(68).gabe(roh("sorte/ingwer", 2), 2, 95, 120).hefe(18, 4, "obergaerig"));
        m.put("hausbier", new Mischung().mit(malz("weizen", 1, 80, 300), 12).maische(66).gabe(roh("sorte/landhopfen", 1), 3, 100, 180).hefe(22, 2, "backhefe"));
        return m;
    }
}
