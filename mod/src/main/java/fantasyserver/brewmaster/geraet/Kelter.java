package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.Config;
import fantasyserver.brewmaster.gebraeu.Braurechner;
import fantasyserver.brewmaster.gebraeu.Kelterrechner;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.zutat.Zutaten;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/** Presst Trauben und Obst zu Most. Die Standzeit auf den Schalen bringt Farbe und Gerbstoff, der Druck mehr Saft. */
public class Kelter extends GeraetBlockEntity
{
    /** So lange dauert das Pressen selbst, auch ohne Standzeit. */
    private static final int PRESSEN = 30;

    public Kelter(final BlockPos pos, final BlockState state)
    {
        super(Inhalt.KELTER_BE.get(), GeraetArt.KELTER, pos, state);
    }

    @Override
    public String hindernis()
    {
        return laeuft() ? "laeuft" : sud != null ? "voll" : leer(0, lager.getSlots()) ? "obst" : null;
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
        sud = presse(zutaten(), posten, regler[0], regler[1], fassung() / (double) Sud.KRUEGE);
        portionen = fassung();
        laufe(Config.ticks((PRESSEN + regler[0]) * 20.0));
    }

    /** Der Most aus dieser Menge Obst, verteilt auf so viele einfache Sude. */
    static Sud presse(final Zutaten z, final List<Posten> posten, final int standzeit, final int druck, final double volumen)
    {
        return Kelterrechner.presse(posten.stream().map(p -> new Braurechner.Schuettung(z.verarbeitet(p.ware()), p.ware().klasse(), p.menge() / volumen)).toList(), standzeit, druck)
                .mitRezept(Rezept.LEER.mitKelter(posten.stream().map(p -> genormt(p, volumen)).toList(), standzeit, druck));
    }

    /** Vorschau fuer das Menue: was dieses Obst ergeben wuerde. */
    public Sud vorschau()
    {
        final List<Posten> posten = new ArrayList<>();
        for (int i = 0; i < lager.getSlots(); i++)
        {
            final int n = lager.getStackInSlot(i).getCount();
            zutaten().ware(lager.getStackInSlot(i)).ifPresent(w -> posten.add(new Posten(w, n)));
        }
        return presse(zutaten(), posten, regler[0], regler[1], fassung() / (double) Sud.KRUEGE);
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
        if (r.gekeltert())
        {
            stelle(0, r.standzeit());
            stelle(1, r.druck());
        }
        return r.gekeltert();
    }
}
