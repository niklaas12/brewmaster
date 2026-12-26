package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.Config;
import fantasyserver.brewmaster.gebraeu.Braurechner;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Macht aus Schuettung und Wasser Wuerze. Kuehl gemaischt wird das Bier stark und trocken, heiss suess und vollmundig. */
public class Maischbottich extends GeraetBlockEntity
{
    public Maischbottich(final BlockPos pos, final BlockState state)
    {
        super(Inhalt.MAISCHBOTTICH_BE.get(), GeraetArt.MAISCHBOTTICH, pos, state);
    }

    @Override
    public String hindernis()
    {
        return laeuft() ? "laeuft" : sud != null ? "voll" : wasser <= 0 ? "wasser" : leer(0, lager.getSlots()) ? "schuettung" : !Waerme.unter(this) ? "waerme" : null;
    }

    @Override
    protected void beginne()
    {
        final List<Posten> posten = new ArrayList<>();
        for (int i = 0; i < lager.getSlots(); i++)
        {
            final Posten p = verbrauche(i);
            if (p != null)
            {
                posten.add(p);
            }
        }
        sud = rechne(posten, regler[0], regler[1]);
        portionen = fassung();
        wasser--;
        laufe(Config.ticks(regler[1] * 20.0));
    }

    private Sud rechne(final List<Posten> posten, final int temperatur, final int sekunden)
    {
        // Die Schuettung verteilt sich auf den ganzen Bottich
        final double v = fassung() / (double) Sud.KRUEGE;
        return Braurechner.maische(posten.stream().map(p -> new Braurechner.Schuettung(zutaten().verarbeitet(p.ware()), p.ware().klasse(), p.menge() / v)).toList(), temperatur, sekunden)
                .mitRezept(Rezept.LEER.mitMaische(posten.stream().map(p -> genormt(p, v)).toList(), temperatur, sekunden));
    }

    /** Vorschau fuer das Menue: was diese Schuettung ergeben wuerde. */
    public Sud vorschau()
    {
        final List<Posten> posten = new ArrayList<>();
        for (int i = 0; i < lager.getSlots(); i++)
        {
            final int n = lager.getStackInSlot(i).getCount();
            zutaten().ware(lager.getStackInSlot(i)).ifPresent(w -> posten.add(new Posten(w, n)));
        }
        return rechne(posten, regler[0], regler[1]);
    }

    @Override
    protected void vollende()
    {
    }

    @Override
    public boolean abgabebereit()
    {
        return sud != null && !laeuft();
    }

    @Override
    public boolean uebernimm(final Rezept r)
    {
        final boolean gemaischt = !r.gekeltert() && r.maischSekunden() > 0;
        if (gemaischt)
        {
            stelle(0, r.maischTemperatur());
            stelle(1, r.maischSekunden());
        }
        return gemaischt;
    }
}
