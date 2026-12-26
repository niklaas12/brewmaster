package fantasyserver.brewmaster.client;

import fantasyserver.brewmaster.braubuch.Wissen;
import net.minecraft.client.Minecraft;

/** Oeffnet das Braubuch. Eigene Klasse, damit der Server nie eine Bildschirmklasse laedt. */
public final class BuchOeffner
{
    private BuchOeffner()
    {
    }

    public static void oeffne(final Wissen w)
    {
        Minecraft.getInstance().setScreen(new BuchScreen(w));
    }
}
