package fantasyserver.brewmaster.client;

import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Braurechner;
import fantasyserver.brewmaster.gebraeu.Brand;
import fantasyserver.brewmaster.gebraeu.Brennrechner;
import fantasyserver.brewmaster.gebraeu.Darrrechner;
import fantasyserver.brewmaster.gebraeu.Gabe;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Sektrechner;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.geraet.Anzeige;
import fantasyserver.brewmaster.geraet.Brennblase;
import fantasyserver.brewmaster.geraet.Darre;
import fantasyserver.brewmaster.geraet.Gaerbottich;
import fantasyserver.brewmaster.geraet.GeraetArt;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.geraet.GeraetMenu;
import fantasyserver.brewmaster.geraet.Kesselplan;
import fantasyserver.brewmaster.geraet.Kelter;
import fantasyserver.brewmaster.geraet.Maischbottich;
import fantasyserver.brewmaster.geraet.Reifefass;
import fantasyserver.brewmaster.geraet.Ruettelpult;
import fantasyserver.brewmaster.geraet.Sudkessel;
import fantasyserver.brewmaster.getraenk.Etikett;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.hefe.Hefestamm;
import fantasyserver.brewmaster.inhalt.Pakete;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.brewmaster.zutat.Roestung;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;

/** Bildschirm aller Geraete. Zeigt vor dem Start, was die Einstellungen bewirken. */
public class GeraetScreen extends AbstractContainerScreen<GeraetMenu>
{
    private static final int KNOPF_Y = 98;
    /** Schrift immer in Originalgroesse: Verkleinert ist sie bei kleiner GUI-Groesse kaum zu lesen. */
    private static final float SCHRIFT = 1;
    // Sudkessel: ein Reiter je Platz, darunter die Kurve
    private static final int TAB_X = 11;
    private static final int TAB_Y = 37;
    private static final int TAB_B = 27;
    private static final int TAB_H = 20;
    private static final int KURVE_X = 8;
    private static final int KURVE_Y = 81;
    private static final int KURVE_B = 132;
    private static final int KURVE_H = 31;
    /** Reiter einer Gabe, die schon im Kessel ist. */
    private static final int DRIN = 0xFFA3B070;

    private final GeraetBlockEntity geraet;
    private final List<ReglerWidget> regler = new ArrayList<>();
    private Startknopf start;
    private EditBox name;
    private boolean nameOffen;
    private int ticks;
    /** Teure Vorschauen gelten bis zum naechsten Tick. */
    private Sud maischprobe;
    private Gebraeu fassprobe;
    private int gabe;

    public GeraetScreen(final GeraetMenu menu, final Inventory inv, final Component titel)
    {
        super(menu, inv, titel);
        geraet = menu.geraet();
        imageWidth = GeraetMenu.BREITE;
        imageHeight = GeraetMenu.HOEHE;
        inventoryLabelX = GeraetMenu.INVENTAR_X;
        inventoryLabelY = GeraetMenu.INVENTAR_Y - 11;
        titleLabelY = 7;
    }

    private static void sende(final int aktion, final int wert, final String text)
    {
        PacketDistributor.sendToServer(new Pakete.Geraetewahl(aktion, wert, text));
    }

    // ---------------------------------------------------------------------------------------------------- Aufbau

    @Override
    protected void init()
    {
        super.init();
        regler.clear();
        name = null;
        switch (geraet.art())
        {
            case MALZTENNE ->
            {
                regler(26, 66, 196, 0);
                start(26, 196);
            }
            case DARRE ->
            {
                regler(38, 18, 160, 0);
                regler(38, 40, 160, 1);
                start(38, 160);
            }
            case MAISCHBOTTICH, KELTER ->
            {
                regler(86, 20, 146, 0);
                regler(86, 42, 146, 1);
                start(86, 146);
            }
            case BRENNBLASE ->
            {
                regler(72, 20, 76, Brennblase.DURCHGAENGE);
                regler(156, 20, 76, Brennblase.FEUER);
                regler(72, 43, 76, Brennblase.VORLAUF);
                regler(156, 43, 76, Brennblase.NACHLAUF);
                start(146, 86);
            }
            case RUETTELPULT ->
            {
                regler(8, 68, 108, 0);
                start(8, 108);
                addRenderableWidget(new Degorgierknopf(leftPos + 124, topPos + KNOPF_Y, 108));
            }
            case SUDKESSEL ->
            {
                kesselregler();
                start(146, 86);
            }
            case GAERBOTTICH ->
            {
                regler(100, 48, 132, 0);
                start(100, 132);
            }
            case REIFEFASS ->
            {
                start(8, 86);
                name = new EditBox(font, leftPos + 99, topPos + 32, 130, 10, Component.translatable("gui.brewmaster.name"));
                name.setMaxLength(40);
                name.setBordered(false);
                name.setTextShadow(false);
                name.setTextColor(Zeichner.TINTE);
                name.setTextColorUneditable(Zeichner.BLASS);
                name.setValue(((Reifefass) geraet).name());
                name.setHint(Component.translatable("gui.brewmaster.name").withColor(0x6E5434));
                name.setResponder(t -> nameOffen = true);
                addRenderableWidget(name);
            }
        }
    }

    private void regler(final int x, final int y, final int breite, final int nummer)
    {
        final GeraetArt.Regler r = geraet.art().regler().get(nummer);
        regler.add(addRenderableWidget(new ReglerWidget(leftPos + x, topPos + y, breite, r.min(), r.max(), r.schritt(), () -> geraet.regler(nummer), w -> {
            // Gleich auch hier eintragen, damit die Vorschau nicht auf den Server wartet
            geraet.stelle(nummer, w);
            sende(nummer, w, "");
        },
                w -> geraet instanceof Gaerbottich b ? aufsatz(b, w) : Component.translatable("regler.brewmaster." + r.name(), r.zeit() ? Anzeige.zeit(w) : String.valueOf(w)))));
    }

    /** Der Regler im Gaerbottich verschiebt nur die Umgebungstemperatur, und das nur mit Aufsatz. */
    private static Component aufsatz(final Gaerbottich b, final int wert)
    {
        return b.aufsatz() == 0 ? Component.translatable("regler.brewmaster.aufsatz.ohne")
                : Component.translatable(b.aufsatz() > 0 ? "regler.brewmaster.aufsatz.heizt" : "regler.brewmaster.aufsatz.kuehlt", wert);
    }

    /** Zwei Schieber fuer die ausgewaehlte Gabe. */
    private void kesselregler()
    {
        regler(8, 59, 109, gabe * 2);
        regler(123, 59, 109, gabe * 2 + 1);
    }

    private void waehle(final int i)
    {
        gabe = i;
        final int fokus = getFocused() instanceof ReglerWidget r ? regler.indexOf(r) : -1;
        regler.forEach(ReglerWidget::melde);
        regler.forEach(this::removeWidget);
        regler.clear();
        kesselregler();
        // Sonst bekaeme der entfernte Schieber weiter die Pfeiltasten und stellte die vorige Gabe
        setFocused(fokus >= 0 ? regler.get(fokus) : null);
    }

    private void start(final int x, final int breite)
    {
        start = addRenderableWidget(new Startknopf(leftPos + x, topPos + KNOPF_Y, breite));
    }

    /** Startknopf, der waehrend des Vorgangs zum Fortschrittsbalken wird. */
    /** Der Grund fuer den Knopf. Passt der ganze Satz nicht, steht dort eine Kurzfassung und der Satz erscheint beim Darueberfahren. */
    public static Component grund(final String grund, final int breite)
    {
        final Component ganz = Component.translatable("hindernis.brewmaster." + grund);
        final String kurz = "knopf.brewmaster." + grund;
        return Zeichner.font().width(ganz) > breite && net.minecraft.client.resources.language.I18n.exists(kurz) ? Component.translatable(kurz) : ganz;
    }

    private final class Startknopf extends Button
    {
        private Startknopf(final int x, final int y, final int breite)
        {
            super(x, y, breite, 14, Component.translatable(geraet.art() == GeraetArt.REIFEFASS ? "gui.brewmaster.zugeben" : "gui.brewmaster.start." + geraet.art().getSerializedName()),
                    b -> sende(Pakete.Geraetewahl.START, 0, ""), DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(final GuiGraphics g, final int mx, final int my, final float delta)
        {
            final boolean laeuft = geraet.laeuft();
            final String grund = geraet.hindernis();
            active = grund == null;
            g.fill(getX(), getY(), getX() + width, getY() + height, Zeichner.HOLZ_DUNKEL);
            g.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, laeuft ? Zeichner.HOLZ : active ? isHovered() ? Zeichner.BRONZE : Zeichner.HOLZ_HELL : Zeichner.GESPERRT);
            Component text = geraet instanceof Ruettelpult r && r.zu() ? Component.translatable("gui.brewmaster.ruetteln") : getMessage();
            if (laeuft)
            {
                g.fill(getX() + 1, getY() + 1, getX() + 1 + Math.round((width - 2) * geraet.fortschritt()), getY() + height - 1, Zeichner.BRONZE);
                text = Component.translatable("gui.brewmaster.rest", Anzeige.zeit(geraet.restsekunden()));
            }
            else if (grund != null)
            {
                text = grund(grund, width - 6);
            }
            Zeichner.mittig(g, text, getX() + width / 2F, getY() + 3, width - 6, 1, laeuft || active ? Zeichner.SCHRIFT_HELL : Zeichner.SCHRIFT_GESPERRT);
        }
    }

    /** Oeffnet alle Flaschen im Ruettelpult. */
    private final class Degorgierknopf extends Button
    {
        private Degorgierknopf(final int x, final int y, final int breite)
        {
            super(x, y, breite, 14, Component.translatable("gui.brewmaster.degorgieren"), b -> sende(Pakete.Geraetewahl.KNOPF, Ruettelpult.DEGORGIEREN, ""), DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(final GuiGraphics g, final int mx, final int my, final float delta)
        {
            active = ((Ruettelpult) geraet).zu() && !geraet.laeuft();
            g.fill(getX(), getY(), getX() + width, getY() + height, Zeichner.HOLZ_DUNKEL);
            g.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, active ? isHovered() ? Zeichner.BRONZE : Zeichner.HOLZ_HELL : Zeichner.GESPERRT);
            Zeichner.mittig(g, getMessage(), getX() + width / 2F, getY() + 3, width - 6, 1, active ? Zeichner.SCHRIFT_HELL : Zeichner.SCHRIFT_GESPERRT);
        }
    }

    // ---------------------------------------------------------------------------------------------------- Zeichnen

    @Override
    protected void containerTick()
    {
        super.containerTick();
        final boolean frei = geraet.einstellbar() && !(geraet instanceof Gaerbottich b && b.aufsatz() == 0);
        regler.forEach(ReglerWidget::melde);
        regler.forEach(r -> r.active = frei);
        maischprobe = null;
        fassprobe = null;
        if (++ticks % 10 == 0)
        {
            meldeName();
        }
        if (name != null)
        {
            name.setEditable(geraet.sud() != null);
        }
    }

    private void meldeName()
    {
        if (nameOffen)
        {
            nameOffen = false;
            sende(Pakete.Geraetewahl.NAME, 0, name.getValue());
        }
    }

    @Override
    public void onClose()
    {
        // Vor dem Schliessen, danach nimmt der Server nichts mehr an
        regler.forEach(ReglerWidget::melde);
        meldeName();
        super.onClose();
    }

    @Override
    public void render(final GuiGraphics g, final int mx, final int my, final float delta)
    {
        super.render(g, mx, my, delta);
        renderTooltip(g, mx, my);
        if (geraet instanceof Sudkessel k && kesselhilfe(g, k, mx, my))
        {
            return;
        }
        if (start != null && start.isHovered() && !geraet.laeuft() && geraet.hindernis() != null)
        {
            g.renderTooltip(font, Component.translatable("hindernis.brewmaster." + geraet.hindernis()), mx, my);
            return;
        }
        // Leerer Platz: sagen, was hineingehoert
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty() && hoveredSlot.index < geraet.art().plaetze().size())
        {
            g.renderTooltip(font, Component.translatable("platz.brewmaster." + geraet.art().plaetze().get(hoveredSlot.index).rolle().name().toLowerCase(java.util.Locale.ROOT)), mx, my);
        }
    }

    @Override
    protected void renderLabels(final GuiGraphics g, final int mx, final int my)
    {
        g.drawString(font, title, titleLabelX, titleLabelY, Zeichner.TINTE, false);
        if (geraet.gross())
        {
            final Component menge = Component.translatable((geraet.sud() == null ? geraet.art() == GeraetArt.KELTER : geraet.sud().art() != Getraenkeart.BIER) ? "gui.brewmaster.menge.flaschen" : "gui.brewmaster.menge", geraet.sud() == null ? 0 : geraet.portionen(), geraet.fassung());
            Zeichner.text(g, menge, imageWidth - 8 - font.width(menge), titleLabelY, SCHRIFT, Zeichner.BLASS);
        }
        g.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, Zeichner.BLASS, false);
    }

    @Override
    protected void renderBg(final GuiGraphics g, final float delta, final int mx, final int my)
    {
        Zeichner.tafel(g, leftPos, topPos, imageWidth, imageHeight);
        for (final Slot s : menu.slots)
        {
            Zeichner.platz(g, leftPos + s.x, topPos + s.y);
        }
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        switch (geraet)
        {
            case Darre d -> darre(g, d);
            case Maischbottich m -> maische(g, m);
            case Kelter k -> kelter(g, k);
            case Sudkessel k -> kessel(g, k, mx - leftPos, my - topPos);
            case Gaerbottich b -> gaer(g, b);
            case Reifefass f -> fass(g, f);
            case Ruettelpult r -> pult(g, r);
            case Brennblase b -> brennen(g, b);
            default ->
            {
                wasser(g, 10, 20, 9, 92);
                pfeil(g, 50, 43, 148);
                final int s = geraet.regler(0);
                Zeichner.mittig(g, Component.translatable("gui.brewmaster.keim", Math.round(Darrrechner.keimkraft(s) * 100), Math.round(Darrrechner.ausbeute(s) * 100)), 124, 29, 148, SCHRIFT,
                        Zeichner.BLASS);
            }
        }
        g.pose().popPose();
    }

    private void wasser(final GuiGraphics g, final int x, final int y, final int b, final int h)
    {
        Zeichner.feld(g, x, y, b, h, 0xFFB79A68);
        final int voll = (h - 2) * geraet.wasser() / GeraetBlockEntity.WASSER_VOLL;
        g.fill(x + 1, y + h - 1 - voll, x + b - 1, y + h - 1, 0xFF4A78C8);
        for (int i = 1; i < GeraetBlockEntity.WASSER_VOLL; i++)
        {
            g.fill(x + 1, y + h * i / GeraetBlockEntity.WASSER_VOLL, x + 3, y + h * i / GeraetBlockEntity.WASSER_VOLL + 1, Zeichner.HOLZ);
        }
    }

    private void pfeil(final GuiGraphics g, final int x, final int y, final int breite)
    {
        Zeichner.feld(g, x, y, breite, 9, Zeichner.PERGAMENT_DUNKEL);
        g.fill(x + 1, y + 1, x + 1 + Math.round((breite - 2) * geraet.fortschritt()), y + 8, Zeichner.BRONZE);
    }

    /** Farbfeld, Farbwert und staerkste Aromen, wie das Malz herauskaeme. */
    private void darre(final GuiGraphics g, final Darre d)
    {
        final Zutaten z = d.zutaten();
        final Roestung r = new Roestung(d.regler(0), d.regler(1), d.raucht());
        final Darrrechner.Ergebnis e = z.ware(d.lager().getStackInSlot(0)).map(w -> z.verarbeitet(w.geroestet(r))).orElse(null);
        final double ebc = e == null ? Darrrechner.farbe(d.regler(0), d.regler(1)) : e.profil().ebc();
        Zeichner.feld(g, 38, 67, 20, 20, 0xFF000000 | Darrrechner.rgb(ebc * 0.6));
        Zeichner.passend(g, Component.translatable("gui.brewmaster.farbe", Math.round(ebc)), 63, 67, 135, SCHRIFT, Zeichner.TINTE);
        final Component zwei = e == null ? Component.translatable("gui.brewmaster.darre.leer") : e.feuchte() > 0.15 ? Component.translatable("gui.brewmaster.darre.feucht")
                : e.verbrannt() > 0.1 ? Component.translatable("gui.brewmaster.darre.verbrannt") : Anzeige.aromen(e.profil().aromen().prozent(), 2);
        Zeichner.passend(g, dunkel(zwei), 63, 79, 135, SCHRIFT, e != null && (e.feuchte() > 0.15 || e.verbrannt() > 0.1) ? Zeichner.ROT : Zeichner.BLASS);
        final int noetig = d.brennstoffbedarf();
        if (noetig > 0)
        {
            Zeichner.mittig(g, Component.literal(noetig + "x"), 20, 56, 24, SCHRIFT, d.lager().getStackInSlot(1).getCount() < noetig ? Zeichner.ROT : Zeichner.BLASS);
        }
    }

    /** Aromatexte sind fuer dunkle Tooltips gefaerbt. Auf Pergament lesen sie sich einfarbig besser. */
    private static Component dunkel(final Component c)
    {
        return Component.literal(c.getString());
    }

    private void maische(final GuiGraphics g, final Maischbottich m)
    {
        wasser(g, 69, 23, 9, 36);
        final boolean leer = m.sud() == null && java.util.stream.IntStream.range(0, m.lager().getSlots()).allMatch(i -> m.lager().getStackInSlot(i).isEmpty());
        if (leer)
        {
            Zeichner.passend(g, Component.translatable("gui.brewmaster.maische.leer"), 10, 68, 220, SCHRIFT, Zeichner.BLASS);
            return;
        }
        if (m.sud() == null && maischprobe == null)
        {
            maischprobe = m.vorschau();
        }
        sud(g, m.sud() != null ? m.sud() : maischprobe);
    }

    /** Wie beim Maischen, dazu eine Saeule in der Farbe, die der Most nach dieser Standzeit hat. */
    private void kelter(final GuiGraphics g, final Kelter k)
    {
        Zeichner.feld(g, 69, 23, 9, 36, Zeichner.PERGAMENT_DUNKEL);
        if (k.sud() == null && "obst".equals(k.hindernis()))
        {
            Zeichner.passend(g, Component.translatable("gui.brewmaster.kelter.leer"), 10, 68, 220, SCHRIFT, Zeichner.BLASS);
            return;
        }
        if (k.sud() == null && maischprobe == null)
        {
            maischprobe = k.vorschau();
        }
        final Sud s = k.sud() != null ? k.sud() : maischprobe;
        final int voll = Math.round(34 * (k.laeuft() ? k.fortschritt() : 1));
        g.fill(70, 58 - voll, 77, 58, 0xFF000000 | s.rgb());
        sud(g, s);
    }

    /** Vorschau auf den Schnaps und, falls noetig, eine Warnung. */
    private void brennen(final GuiGraphics g, final Brennblase b)
    {
        wasser(g, 50, 27, 9, 36);
        Zeichner.passend(g, Component.translatable("gui.brewmaster.korb"), 10, 17, 54, SCHRIFT, Zeichner.BLASS);
        if (b.sud() == null)
        {
            Zeichner.passend(g, Component.translatable("gui.brewmaster.brennen.leer"), 10, 74, 220, SCHRIFT, Zeichner.BLASS);
            return;
        }
        if (maischprobe == null)
        {
            maischprobe = b.vorschau();
        }
        final Sud s = maischprobe;
        final Brand brand = s.rezept().brand();
        Zeichner.feld(g, 10, 67, 10, 10, 0xFF000000 | s.rgb());
        final int raus = b.sud().phase() == Sud.GEBRANNT ? b.portionen() : b.portionen() / Brennrechner.AUSBEUTE;
        Zeichner.passend(g, Component.translatable("gui.brewmaster.schnaps", Anzeige.zahl(s.alkohol()), raus), 24, 68, 206, SCHRIFT, Zeichner.TINTE);
        Zeichner.passend(g, dunkel(Anzeige.aromen(s.aromen().prozent(), 3)), 10, 80, 222, SCHRIFT, Zeichner.BLASS);
        final String warnung = brand.kater() ? "kater" : brand.feuer() >= 4 ? "feuer" : brand.nachlauf() > 20 ? "nachlauf" : brand.vorlauf() > 6 ? "vorlauf" : null;
        // Zweizeilig, wenn noetig: Links vom Knopf ist nicht viel Platz
        int y = 92;
        for (final var z : Zeichner.umbruch(Component.translatable("gui.brewmaster.brennen." + (warnung == null ? "gut" : warnung)), 132, SCHRIFT))
        {
            Zeichner.text(g, z, 10, y, SCHRIFT, warnung == null ? Zeichner.GRUEN : Zeichner.ROT);
            y += 10;
        }
    }

    private void sud(final GuiGraphics g, final Sud s)
    {
        Zeichner.feld(g, 10, 65, 10, 10, 0xFF000000 | s.rgb());
        final boolean bier = s.art() == Getraenkeart.BIER;
        Zeichner.passend(g, bier ? Component.translatable("gui.brewmaster.extrakt", Anzeige.zahl(s.extrakt()), Math.round(s.ebc()))
                : Component.translatable("gui.brewmaster.most", Anzeige.zahl(s.extrakt()), Anzeige.weinfarbe(s.art(), s.herkunft().rot())), 24, 66, 206, SCHRIFT, Zeichner.TINTE);
        Zeichner.passend(g, dunkel(Anzeige.aromen(s.aromen().plus(Aroma.BITTER, s.bitter() / 4).prozent(), 3)), 10, 77, 222, SCHRIFT, Zeichner.BLASS);
        // Schaetzung mit einer ueblichen Hefe, damit man die Maischetemperatur versteht
        if (s.phase() < Sud.VERGOREN)
        {
            Zeichner.passend(g, Component.translatable("gui.brewmaster.schaetzung", Anzeige.zahl(s.extrakt() * s.vergaerbar() * (bier ? 0.8 : 0.96) * Braurechner.ALKOHOL_JE_GRAD)), 10, 87, 222,
                    SCHRIFT, Zeichner.BLASS);
        }
    }

    /**
     * Unter jedem Platz stehen Temperatur und Dauer seiner Gabe, die Kurve zeigt mit Strichen, wann welche hineinkommt. Waehrend des Kochens
     * bleiben die Gaben blass in ihren Plaetzen stehen, und der Reiter wird gruen, sobald sie im Kessel sind.
     */
    private void kessel(final GuiGraphics g, final Sudkessel k, final int mx, final int my)
    {
        final boolean laeuft = k.laeuft();
        final List<Sudkessel.Schritt> ablauf = k.ablauf();
        for (int i = 0; i < GeraetArt.GABEN; i++)
        {
            final int platz = i;
            final int x = TAB_X + i * TAB_B;
            final boolean gewaehlt = i == gabe;
            final boolean darauf = mx >= x && mx < x + TAB_B && my >= TAB_Y && my < TAB_Y + TAB_H;
            final boolean belegt = !k.lager().getStackInSlot(i).isEmpty() || !k.kocht(i).isEmpty();
            final boolean drin = laeuft && ablauf.stream().anyMatch(s -> s.platz() == platz && k.restBis(s.sekunde()) == 0);
            g.fill(x, TAB_Y, x + TAB_B - 1, TAB_Y + TAB_H, gewaehlt ? Zeichner.HOLZ : drin ? DRIN : darauf ? Zeichner.PERGAMENT_HELL : Zeichner.PERGAMENT_DUNKEL);
            if (gewaehlt && drin)
            {
                g.fill(x, TAB_Y + TAB_H - 2, x + TAB_B - 1, TAB_Y + TAB_H, DRIN);
            }
            final int farbe = gewaehlt ? Zeichner.PERGAMENT_HELL : belegt ? Zeichner.TINTE : Zeichner.BLASS;
            Zeichner.mittig(g, Component.literal(k.regler(i * 2) + "\u00B0"), x + 13.5F, TAB_Y + 2, 26, SCHRIFT, farbe);
            Zeichner.mittig(g, Component.literal(Anzeige.zeit(k.regler(i * 2 + 1))), x + 13.5F, TAB_Y + 11, 26, SCHRIFT, farbe);
            if (k.lager().getStackInSlot(i).isEmpty() && !k.kocht(i).isEmpty())
            {
                final GeraetArt.Platz p = k.art().plaetze().get(i);
                g.renderFakeItem(k.kocht(i), p.x(), p.y());
                g.renderItemDecorations(font, k.kocht(i), p.x(), p.y());
                g.fill(RenderType.guiGhostRecipeOverlay(), p.x(), p.y(), p.x() + 16, p.y() + 16, drin ? 0xB0B79A68 : 0x60B79A68);
            }
        }
        verlauf(g, k, ablauf);
        if (k.sud() != null)
        {
            final Component t = laeuft ? Component.translatable("gui.brewmaster.jetzt", Math.round(k.temperatur()))
                    : Component.translatable(k.sud().phase() == Sud.WUERZE ? "gui.brewmaster.extrakt" : "gui.brewmaster.bittere",
                    k.sud().phase() == Sud.WUERZE ? Anzeige.zahl(k.sud().extrakt()) : String.valueOf(Math.round(k.sud().bitter())), Math.round(k.sud().ebc()));
            Zeichner.passend(g, t, 146, 84, 86, SCHRIFT, Zeichner.TINTE);
        }
    }

    private static int strich(final Sudkessel k, final Sudkessel.Schritt s)
    {
        return KURVE_X + 1 + Math.round((KURVE_B - 3) * Math.min(1, s.sekunde() / (float) k.verlauf().dauer()));
    }

    /** Temperaturkurve des Plans. Striche zeigen, wann welche Gabe hineinkommt, der rote gehoert zum gewaehlten Reiter. */
    private void verlauf(final GuiGraphics g, final Sudkessel k, final List<Sudkessel.Schritt> ablauf)
    {
        final int x = KURVE_X;
        final int y = KURVE_Y;
        final int b = KURVE_B;
        final int h = KURVE_H;
        Zeichner.feld(g, x, y, b, h, 0xFFD3B983);
        final Kesselplan p = k.verlauf();
        final int dauer = p.dauer();
        for (int i = 0; i < b - 2; i++)
        {
            final int hoch = (int) Math.round((h - 3) * Math.max(0, p.temperatur(dauer * i / (double) (b - 3)) - 20) / 80);
            g.fill(x + 1 + i, y + h - 1 - hoch, x + 2 + i, y + h - 1, 0xFFC98A4A);
            g.fill(x + 1 + i, y + h - 2 - hoch, x + 2 + i, y + h - 1 - hoch, 0xFF8A3A1A);
        }
        for (final Sudkessel.Schritt s : ablauf)
        {
            final int wo = strich(k, s);
            final int farbe = s.platz() == gabe ? Zeichner.ROT : Zeichner.HOLZ_DUNKEL;
            g.fill(wo, y + 1, wo + 1, y + h - 1, farbe);
            g.fill(wo - 1, y + 1, wo + 2, y + 4, farbe);
        }
        if (k.laeuft())
        {
            final int jetzt = x + 1 + Math.round((b - 3) * k.fortschritt());
            g.fill(jetzt - 1, y + 1, jetzt + 2, y + h - 1, Zeichner.PERGAMENT_HELL);
            g.fill(jetzt, y + 1, jetzt + 1, y + h - 1, Zeichner.TINTE);
        }
        // Mit eigenem Grund, sonst geht ein Strich mitten durch die Zahl
        final Component ganz = Component.literal(Anzeige.zeit(dauer));
        g.fill(x + b - 5 - font.width(ganz), y + h - 12, x + b - 1, y + h - 1, 0xFFD3B983);
        Zeichner.text(g, ganz, x + b - 3 - font.width(ganz), y + h - 10, SCHRIFT, Zeichner.TINTE);
    }

    /** Was gerade kocht und wann der Rest kommt. */
    private boolean kesselhilfe(final GuiGraphics g, final Sudkessel k, final int mx, final int my)
    {
        final List<Component> zeilen = new ArrayList<>();
        if (hoveredSlot != null && !hoveredSlot.hasItem() && menu.getCarried().isEmpty() && hoveredSlot.index < GeraetArt.GABEN && !k.kocht(hoveredSlot.index).isEmpty())
        {
            k.ablauf().stream().filter(s -> s.platz() == hoveredSlot.index).forEach(s -> zeilen.addAll(schritt(k, s)));
        }
        else if (mx >= leftPos + KURVE_X && mx < leftPos + KURVE_X + KURVE_B && my >= topPos + KURVE_Y && my < topPos + KURVE_Y + KURVE_H)
        {
            k.ablauf().stream().filter(s -> Math.abs(leftPos + strich(k, s) - mx) <= 2).forEach(s -> zeilen.addAll(schritt(k, s)));
            if (zeilen.isEmpty())
            {
                zeilen.add(Component.translatable("gui.brewmaster.verlauf"));
                zeilen.add(Component.translatable("gui.brewmaster.verlauf.striche").withStyle(ChatFormatting.GRAY));
            }
        }
        if (zeilen.isEmpty())
        {
            return false;
        }
        g.renderComponentTooltip(font, zeilen, mx, my);
        return true;
    }

    private static List<Component> schritt(final Sudkessel k, final Sudkessel.Schritt s)
    {
        final List<Component> l = new ArrayList<>();
        l.add(Component.literal(s.gabe().posten().menge() + "x ").append(Zutaten.name(s.gabe().posten().ware())));
        l.add(Component.translatable("gui.brewmaster.gabe.bei", s.gabe().temperatur(), Anzeige.zeit(s.gabe().sekunden())).withStyle(ChatFormatting.GRAY));
        if (k.laeuft())
        {
            final int rest = s.platz() < 0 ? 0 : k.restBis(s.sekunde());
            l.add((rest == 0 ? Component.translatable("gui.brewmaster.gabe.drin") : Component.translatable("gui.brewmaster.gabe.kommt", Anzeige.zeit(rest))).withStyle(rest == 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        }
        return l;
    }

    private void gaer(final GuiGraphics g, final Gaerbottich b)
    {
        Zeichner.passend(g, Component.translatable("gui.brewmaster.hefe"), 10, 17, 86, SCHRIFT, Zeichner.BLASS);
        Zeichner.passend(g, Component.translatable("gui.brewmaster.kalt"), 100, 17, 84, SCHRIFT, Zeichner.BLASS);
        Zeichner.mittig(g, Component.translatable("gui.brewmaster.aufsatz"), 212, 17, 40, SCHRIFT, Zeichner.BLASS);
        Zeichner.mittig(g, Component.translatable("gui.brewmaster.umgebung"), 170, 28, 62, SCHRIFT, Zeichner.BLASS);
        Zeichner.mittig(g, Component.translatable("gui.brewmaster.umgebung.grad", b.umgebung()), 170, 38, 62, SCHRIFT, Zeichner.TINTE);
        final int t = b.laeuft() || b.sud() != null && b.sud().phase() == Sud.VERGOREN ? b.sud().rezept().gaerTemperatur() : b.temperatur();
        Zeichner.passend(g, Component.translatable("gui.brewmaster.gaert", t), 100, 72, 132, SCHRIFT, Zeichner.TINTE);
        final var staemme = Register.alle(b.getLevel().registryAccess(), Register.HEFE);
        int schlecht = 0;
        Hefestamm eng = null;
        final List<Hefeprobe> hefen = b.hefen();
        for (final Hefeprobe h : hefen)
        {
            final Hefestamm s = staemme.get(h.stamm());
            if (s != null && Braurechner.passt(s, t) < 1)
            {
                schlecht++;
                eng = s;
            }
        }
        final boolean hungrig = b.hungrig();
        final Component urteil = b.sud() != null && !b.laeuft() && b.sud().phase() == Sud.VERGOREN ? Component.translatable("tooltip.brewmaster.alkohol", Anzeige.zahl(b.sud().alkohol()))
                : hefen.isEmpty() ? Component.translatable("gui.brewmaster.spontan") : wenig(b) ? Component.translatable("gui.brewmaster.hefe.wenig", b.hefebedarf()) : schlecht == 0 ? hungrig ? Component.translatable("gui.brewmaster.hungrig") : Component.translatable("gui.brewmaster.passt")
                : Component.translatable("gui.brewmaster.passt_nicht", eng.minTemperatur(), eng.maxTemperatur());
        Zeichner.passend(g, urteil, 100, 84, 132, SCHRIFT, schlecht > 0 || wenig(b) || hungrig && !hefen.isEmpty() ? Zeichner.ROT : hefen.isEmpty() ? Zeichner.BLASS : Zeichner.GRUEN);
        Zeichner.passend(g, hefen.isEmpty() ? Component.translatable("gui.brewmaster.ernte") : Hefen.name(hefen.getFirst().stamm()), 10, 60, 87, SCHRIFT, Zeichner.BLASS);
    }

    /** Liegt in einem belegten Platz weniger Hefe, als die Menge braucht? */
    private static boolean wenig(final Gaerbottich b)
    {
        if (b.laeuft() || b.sud() == null || b.sud().phase() == Sud.VERGOREN)
        {
            return false;
        }
        for (int i = 0; i < 3; i++)
        {
            final int da = b.lager().getStackInSlot(i).getCount();
            if (da > 0 && da < b.hefebedarf())
            {
                return true;
            }
        }
        return false;
    }

    /** Vor dem Verkorken Druck und Hefe, danach Ruetteln, Hefelager und wie gut die letzte Flasche gerade waere. */
    private void pult(final GuiGraphics g, final Ruettelpult r)
    {
        Zeichner.text(g, Component.translatable("gui.brewmaster.pult.flaschen"), 10, 17, SCHRIFT, Zeichner.BLASS);
        Zeichner.mittig(g, Component.translatable("gui.brewmaster.pult.zucker"), 148, 17, 46, SCHRIFT, Zeichner.BLASS);
        Zeichner.mittig(g, Component.translatable("gui.brewmaster.hefe"), 198, 17, 46, SCHRIFT, Zeichner.BLASS);
        final List<Gebraeu> flaschen = r.flaschen();
        final Hefestamm h = r.stamm();
        if (flaschen.isEmpty())
        {
            Zeichner.passend(g, Component.translatable("gui.brewmaster.pult.leer"), 122, 72, 110, SCHRIFT, Zeichner.BLASS);
            return;
        }
        final int platzen = r.platzen();
        final Component druck = Component.translatable("gui.brewmaster.pult.druck", Anzeige.zahl(r.druck()), Math.round(Sektrechner.GRENZE));
        if (!r.zu())
        {
            final int bedarf = r.zuckerbedarf();
            Zeichner.passend(g, Component.translatable("gui.brewmaster.pult.bedarf", bedarf), 122, 48, 52, SCHRIFT, r.lager().getStackInSlot(Ruettelpult.ZUCKER).getCount() < bedarf ? Zeichner.ROT : Zeichner.BLASS);
            final Component grad = Component.translatable("gui.brewmaster.pult.grad", r.temperatur());
            final int breite = Math.min(52, font.width(grad));
            Zeichner.passend(g, grad, 232 - breite, 48, breite, SCHRIFT, Zeichner.BLASS);
            Zeichner.passend(g, druck, 122, 66, 110, SCHRIFT, platzen > 0 ? Zeichner.ROT : Zeichner.TINTE);
            final boolean wohl = h != null && Braurechner.passt(h, r.temperatur()) >= 1;
            zweizeilig(g, platzen > 0 ? Component.translatable("gui.brewmaster.pult.platzen", platzen) : h == null ? Component.translatable("hindernis.brewmaster.hefe")
                    : wohl ? Component.translatable("gui.brewmaster.passt") : Component.translatable("gui.brewmaster.passt_nicht", h.minTemperatur(), h.maxTemperatur()), 122, 76, 110,
                    platzen > 0 || h != null && !wohl ? Zeichner.ROT : h == null ? Zeichner.BLASS : Zeichner.GRUEN);
            return;
        }
        if (r.laeuft())
        {
            Zeichner.passend(g, druck, 122, 66, 110, SCHRIFT, platzen > 0 ? Zeichner.ROT : Zeichner.TINTE);
            Zeichner.passend(g, Component.translatable("gui.brewmaster.pult.gaert"), 122, 76, 110, SCHRIFT, Zeichner.BLASS);
            return;
        }
        if (fassprobe == null)
        {
            fassprobe = r.probe(flaschen.getLast());
        }
        if (fassprobe != null)
        {
            Zeichner.passend(g, Component.translatable("gui.brewmaster.guete", fassprobe.guete()), 122, 52, 50, SCHRIFT, Zeichner.GRUEN);
        }
        if (r.angetrieben())
        {
            Zeichner.passend(g, Component.translatable("gui.brewmaster.pult.antrieb"), 172, 52, 60, SCHRIFT, Zeichner.BLASS);
        }
        Zeichner.passend(g, Component.translatable("gui.brewmaster.pult.tage", Anzeige.zahl(r.tage()), Math.round(Sektrechner.HOEHEPUNKT)), 122, 65, 110, SCHRIFT, Zeichner.TINTE);
        Zeichner.passend(g, Component.translatable("gui.brewmaster.pult.geruettelt", r.geruettelt(), Sektrechner.RUETTELN), 122, 78, 110, SCHRIFT, r.faellig() ? Zeichner.ROT : Zeichner.BLASS);
    }

    /** Lange Saetze lieber umbrechen als verkleinern. */
    private static void zweizeilig(final GuiGraphics g, final Component t, final int x, final int y, final int breite, final int farbe)
    {
        int zeile = y;
        for (final var z : Zeichner.umbruch(t, breite, SCHRIFT))
        {
            Zeichner.text(g, z, x, zeile, SCHRIFT, farbe);
            zeile += 10;
        }
    }

    private void fass(final GuiGraphics g, final Reifefass f)
    {
        Zeichner.feld(g, 96, 29, 136, 14, Zeichner.PERGAMENT_HELL);
        Zeichner.passend(g, Component.translatable("gui.brewmaster.holz"), 10, 17, 28, SCHRIFT, Zeichner.BLASS);
        Zeichner.passend(g, Component.translatable("gui.brewmaster.kalt"), 40, 17, 54, SCHRIFT, Zeichner.BLASS);
        if (fassprobe == null)
        {
            fassprobe = f.probe();
        }
        final Gebraeu b = fassprobe;
        if (b == null)
        {
            zweizeilig(g, Component.translatable("gui.brewmaster.fass.leer"), 10, 58, 222, Zeichner.BLASS);
            return;
        }
        Zeichner.feld(g, 10, 50, 12, 43, 0xFF000000 | b.rgb());
        Zeichner.passend(g, dunkel(Etikett.name(b)), 26, 50, 206, SCHRIFT, Zeichner.TINTE);
        Zeichner.passend(g, Component.translatable("gui.brewmaster.reife", Anzeige.zahl(f.tage()), Anzeige.zahl(f.hoehepunkt())), 26, 62, 144, SCHRIFT, f.tage() > f.hoehepunkt() * 2 ? Zeichner.ROT : Zeichner.TINTE);
        Zeichner.passend(g, Component.translatable("gui.brewmaster.guete", b.guete()), 174, 62, 58, SCHRIFT, Zeichner.GRUEN);
        Zeichner.passend(g, Anzeige.werte(b), 26, 73, 144, SCHRIFT, Zeichner.BLASS);
        Zeichner.passend(g, Component.translatable(b.typ() != Getraenkeart.BIER ? "gui.brewmaster.flaschen" : "gui.brewmaster.kruege", f.portionen()), 174, 73, 58, SCHRIFT, Zeichner.BLASS);
        Zeichner.passend(g, dunkel(Anzeige.aromen(b.aromen(), 3)), 26, 84, 206, SCHRIFT, Zeichner.BLASS);
        f.holz().ifPresent(h -> Zeichner.passend(g, Component.translatable("gui.brewmaster.lagert", Zutaten.name(h)), 100, 101, 132, SCHRIFT, Zeichner.BLASS));
    }

    // ---------------------------------------------------------------------------------------------------- Eingabe

    @Override
    public boolean mouseClicked(final double mx, final double my, final int knopf)
    {
        if (name != null && name.isFocused() && !name.isMouseOver(mx, my))
        {
            setFocused(null);
        }
        if (geraet instanceof Sudkessel)
        {
            final double x = mx - leftPos - TAB_X;
            final double y = my - topPos;
            if (x >= 0 && x < TAB_B * GeraetArt.GABEN && y >= TAB_Y && y < TAB_Y + TAB_H)
            {
                waehle((int) x / TAB_B);
                return true;
            }
        }
        return super.mouseClicked(mx, my, knopf);
    }

    /** Sonst faengt die Containerklasse das Ziehen am Schieber ab. */
    @Override
    public boolean mouseDragged(final double mx, final double my, final int knopf, final double dx, final double dy)
    {
        return getFocused() instanceof ReglerWidget r && isDragging() && knopf == 0 ? r.mouseDragged(mx, my, knopf, dx, dy) : super.mouseDragged(mx, my, knopf, dx, dy);
    }

    @Override
    public boolean mouseReleased(final double mx, final double my, final int knopf)
    {
        regler.forEach(r -> r.onRelease(mx, my));
        return super.mouseReleased(mx, my, knopf);
    }

    @Override
    public boolean keyPressed(final int taste, final int code, final int mod)
    {
        // Beim Tippen des Namens soll die Inventartaste nicht schliessen
        if (name != null && name.isFocused() && taste != 256)
        {
            // Tab wechselt weiter, ein gesperrtes Feld schluckt nichts
            if (taste != 258 && name.canConsumeInput())
            {
                name.keyPressed(taste, code, mod);
                return true;
            }
        }
        // Bild auf und ab wechselt die Gabe
        if (geraet instanceof Sudkessel && (taste == 266 || taste == 267))
        {
            waehle(Math.floorMod(gabe + (taste == 267 ? 1 : -1), GeraetArt.GABEN));
            return true;
        }
        return super.keyPressed(taste, code, mod);
    }
}
