package fantasyserver.brewmaster.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Gemeinsame Farben und Formen der Bildschirme: Pergament auf dunklem Holz. */
public final class Zeichner
{
    public static final int TINTE = 0xFF3B2614;
    public static final int BLASS = 0xFF533C22;
    public static final int ROT = 0xFF8A2212;
    public static final int GRUEN = 0xFF345A22;
    public static final int GOLD = 0xFFB8862A;
    /** Knopf unter der Maus und Fortschritt: dunkel genug fuer helle Schrift. */
    public static final int BRONZE = 0xFF8A5E1E;
    /** Knopf, der gerade nicht geht. */
    public static final int GESPERRT = 0xFF6B563C;
    public static final int SCHRIFT_HELL = 0xFFFFF4D8;
    public static final int SCHRIFT_GESPERRT = 0xFFF0E0BC;
    public static final int PERGAMENT = 0xFFE2CDA0;
    public static final int PERGAMENT_HELL = 0xFFF0E0BC;
    public static final int PERGAMENT_DUNKEL = 0xFFC4A874;
    public static final int HOLZ = 0xFF5A3A20;
    public static final int HOLZ_DUNKEL = 0xFF3A2414;
    public static final int HOLZ_HELL = 0xFF7C5430;

    /** Nur fuer die Sichtpruefung: bekommt jeden Text, der verkleinert werden musste, mit seiner Groesse. */
    @javax.annotation.Nullable
    public static java.util.function.ObjDoubleConsumer<String> pruefer;

    private Zeichner()
    {
    }

    /** Holzrahmen mit Pergament. */
    public static void tafel(final GuiGraphics g, final int x, final int y, final int b, final int h)
    {
        g.fill(x + 1, y, x + b - 1, y + h, HOLZ_DUNKEL);
        g.fill(x, y + 1, x + b, y + h - 1, HOLZ_DUNKEL);
        g.fill(x + 1, y + 1, x + b - 1, y + h - 1, HOLZ);
        g.fill(x + 1, y + 1, x + b - 1, y + 2, HOLZ_HELL);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, HOLZ_HELL);
        g.fill(x + 4, y + 4, x + b - 4, y + h - 4, PERGAMENT_DUNKEL);
        g.fill(x + 5, y + 5, x + b - 4, y + h - 4, PERGAMENT);
    }

    public static void platz(final GuiGraphics g, final int x, final int y)
    {
        g.fill(x - 1, y - 1, x + 17, y + 17, PERGAMENT_HELL);
        g.fill(x - 1, y - 1, x + 16, y + 16, HOLZ);
        g.fill(x, y, x + 16, y + 16, 0xFFB79A68);
    }

    /** Vertiefte Flaeche fuer Anzeigen. */
    public static void feld(final GuiGraphics g, final int x, final int y, final int b, final int h, final int farbe)
    {
        g.fill(x, y, x + b, y + h, HOLZ);
        g.fill(x + 1, y + 1, x + b, y + h, PERGAMENT_HELL);
        g.fill(x + 1, y + 1, x + b - 1, y + h - 1, farbe);
    }

    public static void text(final GuiGraphics g, final Component t, final float x, final float y, final float groesse, final int farbe)
    {
        text(g, t.getVisualOrderText(), x, y, groesse, farbe);
    }

    public static void text(final GuiGraphics g, final FormattedCharSequence t, final float x, final float y, final float groesse, final int farbe)
    {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(groesse, groesse, 1);
        g.drawString(font(), t, 0, 0, farbe, false);
        g.pose().popPose();
    }

    /** Text, der bei Platzmangel kleiner wird statt ueberzulaufen. */
    public static void passend(final GuiGraphics g, final Component t, final float x, final float y, final float breite, final float groesse, final int farbe)
    {
        final float b = font().width(t) * groesse;
        final float f = b > breite ? groesse * breite / b : groesse;
        if (pruefer != null && f < 0.99F)
        {
            pruefer.accept(t.getString(), f);
        }
        text(g, t, x, y + (groesse - f) * 4, f, farbe);
    }

    public static void mittig(final GuiGraphics g, final Component t, final float mitte, final float y, final float breite, final float groesse, final int farbe)
    {
        final float b = Math.min(breite, font().width(t) * groesse);
        passend(g, t, mitte - b / 2, y, breite, groesse, farbe);
    }

    public static List<FormattedCharSequence> umbruch(final Component t, final float breite, final float groesse)
    {
        return font().split(t, (int) (breite / groesse));
    }

    public static Font font()
    {
        return Minecraft.getInstance().font;
    }
}
