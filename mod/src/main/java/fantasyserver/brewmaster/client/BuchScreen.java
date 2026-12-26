package fantasyserver.brewmaster.client;

import fantasyserver.botanik.sorte.Sorten;
import fantasyserver.brewmaster.braubuch.RezeptkarteItem;
import fantasyserver.brewmaster.braubuch.Wissen;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Aromen;
import fantasyserver.brewmaster.gebraeu.Brennwerte;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.getraenk.BierItem;
import fantasyserver.brewmaster.gebraeu.Perlage;
import fantasyserver.brewmaster.gebraeu.Weinwerte;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Stil;
import fantasyserver.brewmaster.geraet.Anzeige;
import fantasyserver.brewmaster.getraenk.Etikett;
import fantasyserver.brewmaster.hefe.HefeItem;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.botanik.sorte.Erbgut;
import fantasyserver.botanik.sorte.Sorte;
import fantasyserver.botanik.zucht.PflanzeBlock;
import fantasyserver.brewmaster.zutat.Profil;
import fantasyserver.brewmaster.zutat.Zutat;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

/** Das Braubuch: links die Liste eines Kapitels, rechts der gewaehlte Eintrag. Unbekanntes steht als Fragezeichen mit einem Hinweis. */
public class BuchScreen extends Screen
{
    /** So gross ist das Buch, wenn das Fenster es hergibt. */
    public static final int BREITE = 400;
    public static final int HOEHE = 224;
    private static final int LINKS = 14;
    private static final int OBEN = 12;
    private static final int ZEILE = 14;
    private static final int REITER_H = 15;
    private static final int SUCHE_H = 14;
    private static final int FILTER_H = 20;
    private static final float SCHRIFT = 1;
    private static final int SCHRIFT_ZEILE = 10;
    private static final String ALLE = "";
    private static final String SEKT = "sekt";

    private enum Kapitel
    {
        ANLEITUNG, SORTEN, HEFEN, ZUTATEN, STILE, REZEPTE
    }

    /**
     * @param bekannt  der Name steht da, sonst Fragezeichen
     * @param entdeckt zaehlt fuer den Zaehler
     * @param gruppe   Schluessel des Filters oder leer
     */
    private record Eintrag(Component name, ItemStack bild, boolean bekannt, boolean entdeckt, String gruppe, Supplier<List<Component>> text)
    {
    }

    private static Kapitel kapitel = Kapitel.ANLEITUNG;

    /** Ein Knopf ueber der Liste. */
    private record Filter(String gruppe, Component name, ItemStack bild)
    {
    }

    private final Wissen wissen;
    private int breite = BREITE;
    private int hoehe = HOEHE;
    /** Alles in diesem Kapitel, {@link #liste} ist davon, was Filter und Suche uebrig lassen. */
    private List<Eintrag> alle = List.of();
    private List<Filter> filter = List.of();
    private String gruppe = ALLE;
    private String gesucht = "";
    private EditBox suche;
    private List<Eintrag> liste = List.of();
    private List<FormattedCharSequence> seite = List.of();
    private int gewaehlt;
    private int obenLinks;
    private int obenRechts;
    private int x0;
    private int y0;

    public BuchScreen(final Wissen wissen)
    {
        super(Component.translatable("item.brewmaster.braubuch"));
        this.wissen = wissen;
    }

    @Override
    protected void init()
    {
        breite = Math.min(BREITE, width - 8);
        hoehe = Math.min(HOEHE, height - REITER_H - 6);
        x0 = (width - breite) / 2;
        y0 = (height - hoehe) / 2 + REITER_H / 2;
        suche = new EditBox(font, x0 + LINKS + 3, y0 + OBEN + 3, seite() - 10, 10, Component.translatable("buch.brewmaster.suche"));
        suche.setBordered(false);
        suche.setMaxLength(40);
        suche.setTextShadow(false);
        suche.setTextColor(Zeichner.TINTE);
        suche.setHint(Component.translatable("buch.brewmaster.suche").withColor(0x6E5434));
        suche.setValue(gesucht);
        suche.setResponder(this::suche);
        addRenderableWidget(suche);
        // Beim Aendern der Fenstergroesse bleibt die Seite aufgeschlagen
        final int links = obenLinks;
        final int rechts = obenRechts;
        final int eintrag = gewaehlt;
        lade(kapitel);
        siebe();
        if (eintrag > 0 && eintrag < liste.size())
        {
            waehle(eintrag);
        }
        obenLinks = Math.max(0, Math.min(links, liste.size() - zeilenLinks()));
        obenRechts = Math.max(0, Math.min(rechts, seite.size() - zeilenRechts()));
    }

    /** Breite des Textes auf einer Seite. */
    private int seite()
    {
        return breite / 2 - LINKS - 10;
    }

    private int rechts()
    {
        return breite / 2 + 10;
    }

    private int unten()
    {
        return hoehe - 14;
    }

    /** Hier beginnt die Liste, unter Suche und Filter. */
    private int listeOben()
    {
        return OBEN + SUCHE_H + 4 + (filter.isEmpty() ? 0 : FILTER_H + 2);
    }

    /** Nur diese Kapitel haben etwas zu entdecken. */
    private static boolean zaehlt()
    {
        return kapitel != Kapitel.ANLEITUNG && kapitel != Kapitel.REZEPTE;
    }

    private void oeffne(final Kapitel k)
    {
        gruppe = ALLE;
        lade(k);
        gesucht = "";
        suche.setValue("");
        siebe();
    }

    private void suche(final String text)
    {
        if (!text.equals(gesucht))
        {
            gesucht = text;
            siebe();
        }
    }

    private void filtere(final String g)
    {
        gruppe = g;
        siebe();
    }

    /** Gesucht wird im Namen, falls bekannt, und im Text daneben. So findet "Apfel" auch Stile, von denen erst der Hinweis bekannt ist. */
    private void siebe()
    {
        final String s = gesucht.strip().toLowerCase(Locale.ROOT);
        liste = alle.stream().filter(e -> gruppe.isEmpty() || e.gruppe().equals(gruppe)).filter(e -> s.isEmpty() || e.bekannt() && e.name().getString().toLowerCase(Locale.ROOT).contains(s)
                || e.text().get().stream().anyMatch(c -> c.getString().toLowerCase(Locale.ROOT).contains(s))).toList();
        obenLinks = 0;
        waehle(0);
    }

    private void lade(final Kapitel k)
    {
        kapitel = k;
        final HolderLookup.Provider reg = Minecraft.getInstance().level.registryAccess();
        alle = switch (k)
        {
            case ANLEITUNG -> anleitung();
            case SORTEN -> sorten(reg);
            case HEFEN -> hefen(reg);
            case ZUTATEN -> zutaten(reg);
            case STILE -> stile(reg);
            case REZEPTE -> rezepte();
        };
        filter = filter();
    }

    /** Stile nach Getraenk, Sorten nach Pflanzengruppe. Das Bild ist der erste Eintrag der Gruppe. */
    private List<Filter> filter()
    {
        if (kapitel != Kapitel.STILE && kapitel != Kapitel.SORTEN)
        {
            return List.of();
        }
        final List<Filter> l = new ArrayList<>(List.of(new Filter(ALLE, Component.translatable("buch.brewmaster.alle"), new ItemStack(Inhalt.BRAUBUCH.get()))));
        alle.stream().map(Eintrag::gruppe).distinct().forEach(g -> l.add(new Filter(g, Component.translatable((kapitel == Kapitel.STILE ? "art.brewmaster." : "gruppe.brewmaster.") + g),
                switch (g)
                {
                    // Die Flaschen von Wein, Obstwein und Met sehen gleich aus, deshalb steht hier, woraus sie sind
                    case "wein" -> new ItemStack(fantasyserver.botanik.inhalt.Inhalt.ERNTEN.get("spaetburgunder").get());
                    case "obstwein" -> new ItemStack(Items.APPLE);
                    case "met" -> new ItemStack(Items.HONEY_BOTTLE);
                    default -> alle.stream().filter(e -> e.gruppe().equals(g)).findFirst().orElseThrow().bild();
                })));
        return l;
    }

    private void waehle(final int i)
    {
        gewaehlt = i;
        obenRechts = 0;
        final List<FormattedCharSequence> z = new ArrayList<>();
        if (i < liste.size())
        {
            for (final Component c : liste.get(i).text().get())
            {
                z.addAll(c.getString().isEmpty() ? List.of(FormattedCharSequence.EMPTY) : Zeichner.umbruch(c, seite() - 7, SCHRIFT));
            }
        }
        seite = z;
    }

    // ---------------------------------------------------------------------------------------------------- Inhalte

    private static List<Eintrag> anleitung()
    {
        final List<ItemStack> bilder = List.of(new ItemStack(Inhalt.BRAUBUCH.get()), new ItemStack(fantasyserver.botanik.inhalt.Inhalt.ZUCHTRAHMEN.get()), new ItemStack(Inhalt.MALZTENNE.get()), new ItemStack(Inhalt.DARRE.get()),
                new ItemStack(Inhalt.MAISCHBOTTICH.get()), new ItemStack(Inhalt.SUDKESSEL.get()), new ItemStack(Inhalt.FANGGLAS.get()), new ItemStack(Inhalt.GAERBOTTICH.get()),
                new ItemStack(Inhalt.REIFEFASS.get()), new ItemStack(Inhalt.BIER.get()), new ItemStack(Inhalt.KESSELBLECH.get()), new ItemStack(Inhalt.PUMPE.get()),
                new ItemStack(Inhalt.KELTER.get()), new ItemStack(Inhalt.FLASCHE.get()), new ItemStack(net.minecraft.world.item.Items.HONEY_BOTTLE),
                new ItemStack(fantasyserver.botanik.inhalt.Inhalt.ERNTEN.get("spaetburgunder").get()), new ItemStack(Inhalt.RUETTELPULT.get()),
                new ItemStack(Inhalt.BRENNBLASE.get()), new ItemStack(Inhalt.SCHNAPS.get()));
        final List<Eintrag> l = new ArrayList<>();
        for (int i = 0; i < bilder.size(); i++)
        {
            final String key = "buch.brewmaster." + (i + 1);
            l.add(new Eintrag(Component.translatable(key + ".titel"), bilder.get(i), true, true, "", () -> List.of(Component.translatable(key + ".text"))));
        }
        return l;
    }

    private static MutableComponent kopf(final String key)
    {
        return Component.translatable("buch.brewmaster." + key).withColor(Zeichner.ROT & 0xFFFFFF);
    }

    private static Component leer()
    {
        return Component.empty();
    }

    private static List<Component> aromen(final Aromen a)
    {
        final String[] teile = Anzeige.aromen(a.prozent(), 5).getString().split(", ");
        final List<Component> l = new ArrayList<>();
        // Zwei je Zeile, sonst rutscht ein einzelnes Prozentzeichen in die naechste
        for (int i = 0; i < teile.length; i += 2)
        {
            l.add(Component.literal(i + 1 == teile.length ? teile[i] : teile[i] + ", " + teile[i + 1] + (i + 2 < teile.length ? "," : "")));
        }
        return l;
    }

    private static MutableComponent reihe(final Collection<? extends Component> teile)
    {
        final MutableComponent c = Component.empty();
        teile.forEach(t -> c.append(c.getSiblings().isEmpty() ? "" : ", ").append(t));
        return c;
    }

    private List<Eintrag> sorten(final HolderLookup.Provider reg)
    {
        final Map<ResourceLocation, Sorte> alle = Register.alle(reg, Register.SORTE);
        final List<Eintrag> l = new ArrayList<>();
        alle.entrySet().stream().sorted((a, b) -> a.getValue().gruppe() != b.getValue().gruppe() ? a.getValue().gruppe().compareTo(b.getValue().gruppe())
                : Sorten.sortenname(a.getKey()).getString().compareTo(Sorten.sortenname(b.getKey()).getString())).forEach(e -> {
            final boolean bekannt = wissen.sorten().contains(e.getKey());
            l.add(new Eintrag(Sorten.sortenname(e.getKey()), PflanzeBlock.ernte(reg, Erbgut.standard(e.getKey()), 1), bekannt, bekannt, e.getValue().gruppe().getSerializedName(), () -> sorte(reg, e.getKey(), e.getValue(), bekannt)));
        });
        return l;
    }

    /** Hier steht nur, wie eine Sorte schmeckt. Fundort, Klima und Kreuzung stehen im Herbarium. */
    private static List<Component> sorte(final HolderLookup.Provider reg, final ResourceLocation id, final Sorte s, final boolean bekannt)
    {
        final List<Component> z = new ArrayList<>();
        z.add(Component.translatable("gruppe.brewmaster." + s.gruppe().getSerializedName()));
        if (bekannt)
        {
            Zutaten.von(reg).profil(Sorten.sorte(id)).ifPresent(p -> {
                z.add(leer());
                z.add(kopf("geschmack"));
                z.addAll(aromen(p.aromen()));
                if (p.zucker() > 0)
                {
                    z.add(Component.translatable("buch.brewmaster.zucker", Anzeige.zahl(p.zucker())));
                }
                if (p.staerke() > 0)
                {
                    z.add(Component.translatable("buch.brewmaster.staerke", Anzeige.zahl(p.staerke())));
                }
                if (p.bitterkraft() > 0)
                {
                    z.add(Component.translatable("buch.brewmaster.bitterkraft", Anzeige.zahl(p.bitterkraft())));
                }
            });
        }
        z.add(leer());
        z.add(kopf("anbau"));
        z.add(Component.translatable(bekannt ? "buch.brewmaster.herbarium" : "buch.brewmaster.herbarium.unbekannt"));
        return z;
    }

    private List<Eintrag> hefen(final HolderLookup.Provider reg)
    {
        final List<Eintrag> l = new ArrayList<>();
        Register.alle(reg, Register.HEFE).forEach((id, h) -> {
            final boolean bekannt = wissen.hefen().contains(id) || h.gegenstand().isPresent();
            l.add(new Eintrag(Hefen.name(id), Hefen.stack(new Hefeprobe(id, 1), 1), bekannt, bekannt, "", () -> {
                final List<Component> z = new ArrayList<>();
                if (bekannt)
                {
                    HefeItem.beschreibung(h).forEach(c -> z.add(Component.literal(c.getString())));
                    z.add(Component.translatable("buch.brewmaster.gaerdauer", Anzeige.zahl(h.tage())));
                    z.add(leer());
                }
                z.add(kopf("fund"));
                z.add(Component.translatable("fund." + id.getNamespace() + "." + id.getPath()));
                return z;
            }));
        });
        return l;
    }

    private List<Eintrag> zutaten(final HolderLookup.Provider reg)
    {
        final List<Eintrag> l = new ArrayList<>();
        Register.alle(reg, Register.ZUTAT).forEach((id, x) -> {
            final ItemStack bild = bild(x);
            if (bild.isEmpty())
            {
                return;
            }
            final ResourceLocation key = id.withPrefix(Zutaten.ZUTAT);
            final boolean bekannt = wissen.zutaten().contains(key) || x.profil().gruppe().equals("holz");
            l.add(new Eintrag(Zutaten.name(key), bild, true, bekannt, x.profil().gruppe(), () -> bekannt ? profil(x.profil()) : List.of(Component.translatable("buch.brewmaster.zutat.unbekannt"))));
        });
        l.sort((a, b) -> a.name().getString().compareTo(b.name().getString()));
        return l;
    }

    private static ItemStack bild(final Zutat x)
    {
        return Sorten.stapel(x.gegenstaende()).stream().findFirst().orElse(ItemStack.EMPTY);
    }

    private static List<Component> profil(final Profil p)
    {
        final List<Component> z = new ArrayList<>();
        z.add(Component.translatable("gruppe.brewmaster." + p.gruppe()));
        z.add(leer());
        z.add(kopf("geschmack"));
        z.addAll(aromen(p.aromen()));
        if (p.zucker() > 0)
        {
            z.add(Component.translatable("buch.brewmaster.zucker", Anzeige.zahl(p.zucker())));
        }
        if (p.staerke() > 0)
        {
            z.add(Component.translatable("buch.brewmaster.staerke", Anzeige.zahl(p.staerke())));
        }
        if (p.bitterkraft() > 0)
        {
            z.add(Component.translatable("buch.brewmaster.bitterkraft", Anzeige.zahl(p.bitterkraft())));
        }
        z.add(leer());
        z.add(kopf("tipp"));
        z.add(Component.translatable(p.gruppe().equals("holz") ? "buch.brewmaster.tipp.holz" : p.hitze() >= 0.3 ? "buch.brewmaster.tipp.heiss" : p.fluechtig() >= 0.6 ? "buch.brewmaster.tipp.kalt"
                : p.staerke() > 0.3 ? "buch.brewmaster.tipp.maische" : "buch.brewmaster.tipp.egal"));
        p.eigenheit().ifPresent(e -> {
            z.add(leer());
            z.add(kopf("eigenheit"));
            z.add(Component.translatable("eigenheit.brewmaster." + e));
        });
        return z;
    }

    private List<Eintrag> stile(final HolderLookup.Provider reg)
    {
        final List<Eintrag> l = new ArrayList<>();
        Register.alle(reg, Register.STIL).forEach((id, s) -> {
            final ItemStack krug = BierItem.mit(muster(s));
            final boolean bekannt = wissen.stile().contains(id);
            l.add(new Eintrag(Etikett.stil(id), krug, bekannt, bekannt, s.perlt() ? SEKT : s.arten().getFirst().getSerializedName(), () -> stil(s, reg)));
        });
        final List<String> folge = new ArrayList<>(Arrays.stream(Getraenkeart.values()).map(Getraenkeart::getSerializedName).toList());
        folge.add(SEKT);
        l.sort(Comparator.<Eintrag>comparingInt(e -> folge.indexOf(e.gruppe())).thenComparing(e -> e.name().getString()));
        return l;
    }

    private static float mitte(final Stil s, final String wert, final float hoechstens, final float sonst)
    {
        final List<Float> w = s.werte().get(wert);
        return w == null ? sonst : (w.get(0) + Math.min(hoechstens, w.get(1))) / 2;
    }

    /** Ein Getraenk in der Farbe des Stils, nur fuer das Bild. */
    private static Gebraeu muster(final Stil s)
    {
        final Getraenkeart art = s.arten().getFirst();
        final int ebc = Math.min(160, Math.round(mitte(s, "ebc", 180, art == Getraenkeart.BIER ? 14 : art == Getraenkeart.SCHNAPS ? s.quellen().contains("gruppe/holz") ? 22 : 2 : 6)));
        return new Gebraeu(art.getSerializedName(), Aromen.von(Aroma.MALZIG, 100), 5, ebc, 20, 50, Optional.empty(), Optional.empty(), Optional.empty(), "", "", 0, 0,
                new Weinwerte(mitte(s, "rot", 100, 0), 0, 0, s.perlt() ? new Perlage(6, 100, 0, Optional.empty()) : Perlage.KEINE),
                art == Getraenkeart.SCHNAPS ? new Brennwerte(Getraenkeart.BIER, 2, false) : Brennwerte.KEINE);
    }

    /** Die Merkmale eines Stils aus seinen Daten, auch als Hinweis fuer noch nicht gebraute. */
    private static List<Component> stil(final Stil s, final HolderLookup.Provider reg)
    {
        final List<Component> z = new ArrayList<>();
        z.add(reihe(s.arten().stream().map(a -> Component.translatable("art.brewmaster." + a.getSerializedName())).toList()));
        if (s.perlt())
        {
            z.add(Component.translatable("buch.brewmaster.perlt"));
        }
        if (!s.basis().isEmpty())
        {
            z.add(Component.translatable("buch.brewmaster.basis", reihe(s.basis().stream().map(a -> Component.translatable("art.brewmaster." + a.getSerializedName())).toList())));
        }
        z.add(leer());
        if (!s.grund().isEmpty())
        {
            z.add(kopf("grund"));
            z.add(reihe(s.grund().stream().map(Etikett::stil).toList()));
            z.add(leer());
        }
        if (!s.haupt().isEmpty())
        {
            z.add(kopf("haupt"));
            z.add(reihe(s.haupt().stream().map(BuchScreen::quelle).toList()));
            z.add(leer());
        }
        if (!s.leit().isEmpty())
        {
            z.add(kopf("leit"));
            z.add(reihe(s.leit().stream().map(Aroma::text).toList()));
            z.add(leer());
        }
        if (!s.hefen().isEmpty())
        {
            z.add(kopf("hefe"));
            z.add(reihe(s.hefen().stream().map(Hefen::name).toList()));
            z.add(leer());
        }
        if (!s.quellen().isEmpty())
        {
            z.add(kopf("eine_von"));
            z.add(reihe(s.quellen().stream().map(BuchScreen::quelle).toList()));
            z.add(leer());
        }
        if (!s.ohne().isEmpty())
        {
            z.add(kopf("ohne"));
            z.add(reihe(s.ohne().stream().map(BuchScreen::quelle).toList()));
            z.add(leer());
        }
        s.werte().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(e -> {
            final float von = e.getValue().get(0);
            final float bis = e.getValue().get(1);
            final boolean offen = e.getKey().equals("ebc") ? bis >= 200 : e.getKey().equals("alkohol") ? bis >= (s.arten().contains(Getraenkeart.SCHNAPS) ? 90 : 20) : bis >= 100;
            final Component name = Component.translatable("wert.brewmaster." + e.getKey());
            z.add(offen ? Component.translatable("buch.brewmaster.ab", name, zahl(von)) : von <= 0 ? Component.translatable("buch.brewmaster.bis", name, zahl(bis))
                    : Component.translatable("buch.brewmaster.von_bis", name, zahl(von), zahl(bis)));
        });
        return z;
    }

    private static String zahl(final float x)
    {
        return x == Math.round(x) ? String.valueOf(Math.round(x)) : Anzeige.zahl(x);
    }

    private static Component quelle(final String q)
    {
        return q.startsWith("gruppe/") ? Component.translatable("gruppe.brewmaster." + q.substring(7)) : Zutaten.name(ResourceLocation.parse(q));
    }

    private List<Eintrag> rezepte()
    {
        final List<Eintrag> l = new ArrayList<>();
        for (final Rezept r : wissen.rezepte())
        {
            final ItemStack karte = new ItemStack(Inhalt.REZEPTKARTE.get());
            karte.set(Inhalt.REZEPT.get(), r);
            l.add(new Eintrag(RezeptkarteItem.titel(r), karte, true, true, "",
                    () -> RezeptkarteItem.zeilen(r).stream().map(c -> (Component) Component.literal(c.getString())).toList()));
        }
        return l;
    }

    // ---------------------------------------------------------------------------------------------------- Zeichnen

    @Override
    public void renderBackground(final GuiGraphics g, final int mx, final int my, final float delta)
    {
        super.renderBackground(g, mx, my, delta);
        final int b = breite / Kapitel.values().length;
        for (final Kapitel k : Kapitel.values())
        {
            final int x = x0 + 4 + k.ordinal() * (b - 1);
            final boolean offen = k == kapitel;
            g.fill(x, y0 - REITER_H, x + b - 3, y0 + 3, Zeichner.HOLZ_DUNKEL);
            g.fill(x + 1, y0 - REITER_H + 1, x + b - 4, y0 + 3, offen ? Zeichner.PERGAMENT : Zeichner.PERGAMENT_DUNKEL);
            Zeichner.mittig(g, Component.translatable("buch.brewmaster.kapitel." + k.name().toLowerCase(java.util.Locale.ROOT)), x + (b - 3) / 2F, y0 - REITER_H + 5, b - 8, SCHRIFT,
                    offen ? Zeichner.ROT : Zeichner.TINTE);
        }
        g.fill(x0, y0, x0 + breite, y0 + hoehe, Zeichner.HOLZ_DUNKEL);
        g.fill(x0 + 1, y0 + 1, x0 + breite - 1, y0 + hoehe - 1, Zeichner.HOLZ);
        g.fill(x0 + 5, y0 + 4, x0 + breite - 5, y0 + hoehe - 5, Zeichner.PERGAMENT_DUNKEL);
        g.fill(x0 + 6, y0 + 4, x0 + breite - 6, y0 + hoehe - 7, Zeichner.PERGAMENT);
        Zeichner.feld(g, x0 + LINKS, y0 + OBEN, seite() - 4, SUCHE_H, Zeichner.PERGAMENT_HELL);
        for (int i = 0; i < filter.size(); i++)
        {
            final int x = x0 + LINKS + i * FILTER_H;
            final int y = y0 + OBEN + SUCHE_H + 4;
            final boolean an = filter.get(i).gruppe().equals(gruppe);
            g.fill(x, y, x + FILTER_H - 2, y + FILTER_H - 2, an ? Zeichner.HOLZ : Zeichner.PERGAMENT_DUNKEL);
            g.fill(x + 1, y + 1, x + FILTER_H - 3, y + FILTER_H - 3, an ? Zeichner.PERGAMENT_HELL : filterUnter(mx, my) == i ? Zeichner.PERGAMENT_HELL : Zeichner.PERGAMENT);
        }
        // Falz in der Mitte
        for (int i = 0; i < 6; i++)
        {
            final int ton = (0x30 - i * 7) << 24 | 0x3A2414;
            g.fill(x0 + breite / 2 - 1 - i, y0 + 4, x0 + breite / 2 - i, y0 + hoehe - 7, ton);
            g.fill(x0 + breite / 2 + i, y0 + 4, x0 + breite / 2 + 1 + i, y0 + hoehe - 7, ton);
        }
    }

    private int zeilenLinks()
    {
        return (unten() - (zaehlt() ? 12 : 0) - listeOben()) / ZEILE;
    }

    private int zeilenRechts()
    {
        return (unten() - OBEN - 22) / SCHRIFT_ZEILE;
    }

    @Override
    public void render(final GuiGraphics g, final int mx, final int my, final float delta)
    {
        super.render(g, mx, my, delta);
        for (int i = 0; i < filter.size(); i++)
        {
            bild(g, filter.get(i).bild(), x0 + LINKS + i * FILTER_H + 1, y0 + OBEN + SUCHE_H + 5, 1);
        }
        if (zaehlt())
        {
            final List<Eintrag> da = alle.stream().filter(e -> gruppe.isEmpty() || e.gruppe().equals(gruppe)).toList();
            Zeichner.passend(g, Component.translatable("buch.brewmaster.entdeckt", da.stream().filter(Eintrag::entdeckt).count(), da.size()), x0 + LINKS, y0 + unten() - 7, seite(), SCHRIFT, Zeichner.BLASS);
        }
        seiten(g, mx, my);
        final int f = filterUnter(mx, my);
        if (f >= 0)
        {
            g.renderTooltip(font, filter.get(f).name(), mx, my);
        }
    }

    private int filterUnter(final double mx, final double my)
    {
        final double x = mx - x0 - LINKS;
        final double y = my - y0 - OBEN - SUCHE_H - 4;
        return x < 0 || x >= filter.size() * FILTER_H || y < 0 || y >= FILTER_H - 2 ? -1 : (int) (x / FILTER_H);
    }

    private void seiten(final GuiGraphics g, final int mx, final int my)
    {
        if (liste.isEmpty())
        {
            int y = y0 + listeOben();
            for (final FormattedCharSequence z : Zeichner.umbruch(Component.translatable(alle.isEmpty() ? "buch.brewmaster.leer" : "buch.brewmaster.nichts"), seite(), SCHRIFT))
            {
                Zeichner.text(g, z, x0 + LINKS, y, SCHRIFT, Zeichner.BLASS);
                y += SCHRIFT_ZEILE;
            }
            return;
        }
        for (int i = 0; i < zeilenLinks() && i + obenLinks < liste.size(); i++)
        {
            final Eintrag e = liste.get(i + obenLinks);
            final int y = y0 + listeOben() + i * ZEILE;
            final boolean darauf = zeileUnter(mx, my) == i + obenLinks;
            if (i + obenLinks == gewaehlt || darauf)
            {
                g.fill(x0 + LINKS - 2, y - 1, x0 + LINKS + seite() - 4, y + ZEILE - 2, i + obenLinks == gewaehlt ? 0x50B8862A : 0x28B8862A);
            }
            if (e.bekannt())
            {
                bild(g, e.bild(), x0 + LINKS, y - 1, 0.75F);
            }
            Zeichner.passend(g, e.bekannt() ? e.name() : Component.translatable("buch.brewmaster.unbekannt"), x0 + LINKS + 15, y + 2, seite() - 22, SCHRIFT, e.bekannt() ? Zeichner.TINTE : Zeichner.BLASS);
        }
        balken(g, x0 + LINKS + seite() - 3, listeOben(), listeOben() + zeilenLinks() * ZEILE, obenLinks, zeilenLinks(), liste.size());

        final Eintrag e = liste.get(Math.min(gewaehlt, liste.size() - 1));
        if (e.bekannt())
        {
            bild(g, e.bild(), x0 + rechts(), y0 + OBEN - 2, 1);
        }
        Zeichner.passend(g, e.bekannt() ? e.name() : Component.translatable("buch.brewmaster.unbekannt"), x0 + rechts() + (e.bekannt() ? 20 : 0), y0 + OBEN + 3, seite() - 20, 1, Zeichner.TINTE);
        g.fill(x0 + rechts(), y0 + OBEN + 16, x0 + rechts() + seite() - 4, y0 + OBEN + 17, Zeichner.PERGAMENT_DUNKEL);
        for (int i = 0; i < zeilenRechts() && i + obenRechts < seite.size(); i++)
        {
            Zeichner.text(g, seite.get(i + obenRechts), x0 + rechts(), y0 + OBEN + 22 + i * SCHRIFT_ZEILE, SCHRIFT, Zeichner.TINTE);
        }
        balken(g, x0 + rechts() + seite() - 2, OBEN + 22, unten(), obenRechts, zeilenRechts(), seite.size());
    }

    private static void bild(final GuiGraphics g, final ItemStack s, final int x, final int y, final float groesse)
    {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(groesse, groesse, 1);
        g.renderItem(s, 0, 0);
        g.pose().popPose();
    }

    private void balken(final GuiGraphics g, final int x, final int von, final int bis, final int oben, final int sichtbar, final int alle)
    {
        if (alle <= sichtbar)
        {
            return;
        }
        final int h = bis - von;
        g.fill(x, y0 + von, x + 2, y0 + bis, Zeichner.PERGAMENT_DUNKEL);
        final int griff = Math.max(8, h * sichtbar / alle);
        final int y = y0 + von + (h - griff) * oben / (alle - sichtbar);
        g.fill(x, y, x + 2, y + griff, Zeichner.HOLZ_HELL);
    }

    // ---------------------------------------------------------------------------------------------------- Eingabe

    private int zeileUnter(final double mx, final double my)
    {
        final int i = (int) Math.floor((my - y0 - listeOben() + 1) / ZEILE);
        return mx < x0 + LINKS - 2 || mx > x0 + LINKS + seite() - 4 || i < 0 || i >= zeilenLinks() || i + obenLinks >= liste.size() ? -1 : i + obenLinks;
    }

    private static void blaettern()
    {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
    }

    @Override
    public boolean mouseClicked(final double mx, final double my, final int knopf)
    {
        if (my >= y0 - REITER_H && my < y0)
        {
            final int k = (int) Math.floor((mx - x0 - 4) / (breite / Kapitel.values().length - 1));
            if (k >= 0 && k < Kapitel.values().length)
            {
                blaettern();
                oeffne(Kapitel.values()[k]);
                return true;
            }
        }
        if (!suche.isMouseOver(mx, my))
        {
            setFocused(null);
        }
        final int f = filterUnter(mx, my);
        if (f >= 0)
        {
            blaettern();
            filtere(filter.get(f).gruppe());
            return true;
        }
        final int z = zeileUnter(mx, my);
        if (z >= 0)
        {
            blaettern();
            waehle(z);
            return true;
        }
        return super.mouseClicked(mx, my, knopf);
    }

    @Override
    public boolean mouseScrolled(final double mx, final double my, final double h, final double v)
    {
        final int weg = v > 0 ? -2 : 2;
        if (mx < x0 + breite / 2.0)
        {
            obenLinks = Math.max(0, Math.min(Math.max(0, liste.size() - zeilenLinks()), obenLinks + weg));
        }
        else
        {
            obenRechts = Math.max(0, Math.min(Math.max(0, seite.size() - zeilenRechts()), obenRechts + weg));
        }
        return true;
    }

    /** Hoch und runter waehlt den Eintrag, links und rechts das Kapitel, Bild auf und ab blaettert den Text. */
    @Override
    public boolean keyPressed(final int taste, final int code, final int mod)
    {
        final int n = Kapitel.values().length;
        // Im Suchfeld gehoeren links und rechts dem Text
        if (suche.isFocused() && (taste == 263 || taste == 262))
        {
            return suche.keyPressed(taste, code, mod);
        }
        switch (taste)
        {
            case 265, 264 ->
            {
                if (!liste.isEmpty())
                {
                    final int neu = Math.max(0, Math.min(liste.size() - 1, gewaehlt + (taste == 264 ? 1 : -1)));
                    waehle(neu);
                    obenLinks = Math.max(Math.min(obenLinks, neu), neu - zeilenLinks() + 1);
                }
                return true;
            }
            case 263, 262 ->
            {
                blaettern();
                oeffne(Kapitel.values()[Math.floorMod(kapitel.ordinal() + (taste == 262 ? 1 : -1), n)]);
                return true;
            }
            case 266, 267 ->
            {
                obenRechts = Math.max(0, Math.min(seite.size() - zeilenRechts(), obenRechts + (taste == 267 ? zeilenRechts() - 1 : 1 - zeilenRechts())));
                return true;
            }
            default ->
            {
                return super.keyPressed(taste, code, mod);
            }
        }
    }

    /** Einfach lostippen: Das Suchfeld muss nicht erst angeklickt werden. */
    @Override
    public boolean charTyped(final char zeichen, final int mod)
    {
        if (!suche.isFocused())
        {
            setFocused(suche);
        }
        return super.charTyped(zeichen, mod);
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }
}
