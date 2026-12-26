package fantasyserver.brewmaster.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;

/** Schieber mit Feinstellung: ziehen, Mausrad oder die Knoepfe an den Enden. Mit Umschalt in Zehnerschritten. */
class ReglerWidget extends AbstractWidget
{
    private static final int KNOPF = 9;
    private static final int BAHN_Y = 10;
    private static final int BAHN_H = 9;
    /** So lange gilt nach einer Aenderung der eigene Wert, bis der Server geantwortet hat. */
    private static final long GEDULD = 1500;

    private final int min;
    private final int max;
    private final int schritt;
    private final IntSupplier quelle;
    private final IntConsumer ziel;
    private final IntFunction<Component> beschriftung;
    private int eigener;
    private long geaendert;
    private boolean zieht;
    private boolean offen;

    ReglerWidget(final int x, final int y, final int breite, final int min, final int max, final int schritt, final IntSupplier quelle, final IntConsumer ziel,
                 final IntFunction<Component> beschriftung)
    {
        super(x, y, breite, BAHN_Y + BAHN_H, Component.empty());
        this.min = min;
        this.max = max;
        this.schritt = schritt;
        this.quelle = quelle;
        this.ziel = ziel;
        this.beschriftung = beschriftung;
    }

    private int wert()
    {
        return System.currentTimeMillis() - geaendert < GEDULD ? eigener : quelle.getAsInt();
    }

    private void setze(final int roh)
    {
        final int w = min + Math.round((Math.max(min, Math.min(max, roh)) - min) / (float) schritt) * schritt;
        if (w != wert())
        {
            offen = true;
        }
        eigener = w;
        geaendert = System.currentTimeMillis();
    }

    /** Hoechstens einmal je Tick an den Server, auch wenn der Schieber beim Ziehen ueber viele Werte laeuft. */
    void melde()
    {
        if (offen)
        {
            offen = false;
            ziel.accept(eigener);
        }
    }

    private void schiebe(final double mx)
    {
        final double f = (mx - getX() - KNOPF - 2) / (width - 2.0 * KNOPF - 4);
        setze(min + (int) Math.round(Math.max(0, Math.min(1, f)) * (max - min)));
    }

    private int weite()
    {
        return schritt * (Screen.hasShiftDown() ? 10 : 1);
    }

    @Override
    protected void renderWidget(final GuiGraphics g, final int mx, final int my, final float delta)
    {
        final int w = wert();
        final int x = getX();
        final int y = getY() + BAHN_Y;
        Zeichner.passend(g, beschriftung.apply(w), x, getY() + 1, width, 1, active ? Zeichner.TINTE : Zeichner.BLASS);
        knopf(g, x, y, "-", mx, my);
        knopf(g, x + width - KNOPF, y, "+", mx, my);
        final int bahn = x + KNOPF + 1;
        final int breite = width - 2 * KNOPF - 2;
        Zeichner.feld(g, bahn, y + 3, breite, 3, Zeichner.PERGAMENT_DUNKEL);
        final int hier = bahn + 1 + Math.round((breite - 5) * (w - min) / (float) (max - min));
        g.fill(hier - 1, y, hier + 4, y + BAHN_H, Zeichner.HOLZ_DUNKEL);
        g.fill(hier, y + 1, hier + 3, y + BAHN_H - 1, active ? isHoveredOrFocused() ? Zeichner.GOLD : Zeichner.HOLZ_HELL : Zeichner.BLASS);
    }

    private void knopf(final GuiGraphics g, final int x, final int y, final String zeichen, final int mx, final int my)
    {
        final boolean darauf = active && mx >= x && mx < x + KNOPF && my >= y && my < y + BAHN_H;
        g.fill(x, y, x + KNOPF, y + BAHN_H, Zeichner.HOLZ_DUNKEL);
        g.fill(x + 1, y + 1, x + KNOPF - 1, y + BAHN_H - 1, darauf ? Zeichner.HOLZ_HELL : Zeichner.HOLZ);
        g.drawString(Zeichner.font(), zeichen, x + 2, y + 1, active ? Zeichner.PERGAMENT_HELL : Zeichner.BLASS, false);
    }

    @Override
    public void onClick(final double mx, final double my)
    {
        if (my < getY() + BAHN_Y)
        {
            return;
        }
        if (mx < getX() + KNOPF)
        {
            setze(wert() - weite());
        }
        else if (mx >= getX() + width - KNOPF)
        {
            setze(wert() + weite());
        }
        else
        {
            zieht = true;
            schiebe(mx);
        }
    }

    @Override
    protected void onDrag(final double mx, final double my, final double dx, final double dy)
    {
        if (zieht)
        {
            schiebe(mx);
        }
    }

    @Override
    public void onRelease(final double mx, final double my)
    {
        zieht = false;
    }

    @Override
    public boolean mouseScrolled(final double mx, final double my, final double h, final double v)
    {
        if (!active || !isMouseOver(mx, my) || v == 0)
        {
            return false;
        }
        setze(wert() + (v > 0 ? weite() : -weite()));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.6F, 0.1F));
        return true;
    }

    @Override
    public boolean keyPressed(final int taste, final int code, final int mod)
    {
        if (active && (taste == 263 || taste == 262))
        {
            setze(wert() + (taste == 262 ? weite() : -weite()));
            return true;
        }
        return false;
    }

    @Override
    protected void updateWidgetNarration(final NarrationElementOutput n)
    {
        n.add(NarratedElementType.TITLE, beschriftung.apply(wert()));
    }
}
