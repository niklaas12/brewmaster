package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Aromen;
import fantasyserver.brewmaster.gebraeu.Brennwerte;
import fantasyserver.brewmaster.gebraeu.Darrrechner;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.gebraeu.Getraenkeart;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.gebraeu.Weinwerte;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Texte zu Suden und Aromen, gleich fuer Tooltips, Menues, Jade und Braubuch. */
public final class Anzeige
{
    private Anzeige()
    {
    }

    public static List<Component> sud(final Sud s)
    {
        final List<Component> l = new ArrayList<>();
        if (s.phase() < Sud.GEBRANNT)
        {
            l.add(Component.translatable("tooltip.brewmaster.extrakt", zahl(s.extrakt())).withStyle(ChatFormatting.GRAY));
        }
        l.add(farbe(s));
        if (s.phase() == Sud.GEBRANNT)
        {
            if (s.rezept().brand().kater())
            {
                l.add(Component.translatable("tooltip.brewmaster.kater").withStyle(ChatFormatting.RED));
            }
        }
        else if (s.art() != Getraenkeart.BIER)
        {
            l.add(Component.translatable("tooltip.brewmaster.gerbstoff", Math.round(s.bitter())).withStyle(ChatFormatting.GRAY));
        }
        else if (s.phase() >= Sud.GEKOCHT)
        {
            l.add(Component.translatable("tooltip.brewmaster.bitter", Math.round(s.bitter())).withStyle(ChatFormatting.GRAY));
        }
        if (s.phase() >= Sud.VERGOREN)
        {
            l.add(Component.translatable("tooltip.brewmaster.alkohol", zahl(s.alkohol())).withStyle(ChatFormatting.GRAY));
        }
        final Aromen a = s.aromen().plus(Aroma.BITTER, s.bitter() / 4).prozent();
        l.add(aromen(a, 3));
        return l;
    }

    /** "Wuerze", "Most", "Honigwasser" oder "Jungwein". */
    public static Component phase(final Sud s)
    {
        return s.phase() == Sud.GEBRANNT ? Component.translatable("sud.brewmaster.schnaps") : Component.translatable("sud.brewmaster." + (s.art() == Getraenkeart.BIER ? "phase." : s.art() == Getraenkeart.MET ? "met." : "most.") + s.phase());
    }

    /** Farbe einer Ware in EBC. */
    public static Component farbe(final double ebc)
    {
        return farbe(Getraenkeart.BIER, ebc, 0, Darrrechner.rgb(ebc));
    }

    public static Component farbe(final Sud s)
    {
        return farbe(s.art(), s.ebc(), s.herkunft().rot(), s.rgb());
    }

    public static Component farbe(final Gebraeu g)
    {
        return farbe(g.typ(), g.ebc(), g.wein().rot(), g.rgb());
    }

    /** Beim Bier als Zahl in EBC, sonst als Wort. */
    private static Component farbe(final Getraenkeart art, final double ebc, final float rot, final int rgb)
    {
        final Component probe = Component.literal("\u25A0").withColor(rgb);
        return (art == Getraenkeart.BIER ? Component.translatable("tooltip.brewmaster.farbe", probe, Math.round(ebc))
                : Component.translatable("tooltip.brewmaster.weinfarbe", probe, art == Getraenkeart.SCHNAPS ? Component.translatable("schnapsfarbe.brewmaster." + Brennwerte.farbe(ebc, rot)) : weinfarbe(art, rot))).withStyle(ChatFormatting.GRAY);
    }

    public static Component weinfarbe(final Getraenkeart art, final float rot)
    {
        return Component.translatable("weinfarbe.brewmaster." + Weinwerte.farbe(art, rot));
    }

    /** Die Zahlen des Etiketts: Alkohol und Bittere, bei Flaschen Alkohol und Suesse. */
    public static MutableComponent werte(final Gebraeu g)
    {
        if (g.typ() == Getraenkeart.SCHNAPS)
        {
            final MutableComponent c = Component.translatable("tooltip.brewmaster.schnapswerte", zahl(g.alkohol()), g.brand().durchgaenge());
            return g.wein().rest() < 1.8 ? c : c.append(", ").append(Component.translatable("suesse.brewmaster." + g.wein().suesse()));
        }
        return g.typ() == Getraenkeart.BIER ? Component.translatable("tooltip.brewmaster.werte", zahl(g.alkohol()), g.bitter())
                : Component.translatable("tooltip.brewmaster.weinwerte", zahl(g.alkohol()), Component.translatable("suesse.brewmaster." + g.wein().suesse()));
    }

    /** Die staerksten Aromen, z. B. "malzig 52 %, bitter 20 %". */
    public static MutableComponent aromen(final Aromen prozent, final int hoechstens)
    {
        final MutableComponent c = Component.empty();
        Arrays.stream(Aroma.values()).filter(a -> prozent.wert(a) >= 1).sorted((a, b) -> Float.compare(prozent.wert(b), prozent.wert(a))).limit(hoechstens)
                .forEach(a -> c.append(c.getSiblings().isEmpty() ? "" : ", ").append(a.text().append(" " + Math.round(prozent.wert(a)) + " %").withColor(a.farbe())));
        return c;
    }

    public static String zahl(final double x)
    {
        return String.format(Locale.GERMAN, "%.1f", x);
    }

    /** 210 -> "3:30". */
    public static String zeit(final int sekunden)
    {
        return sekunden / 60 + ":" + String.format(Locale.ROOT, "%02d", sekunden % 60);
    }
}
