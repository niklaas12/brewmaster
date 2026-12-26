package fantasyserver.brewmaster.geraet;

import fantasyserver.brewmaster.Config;
import fantasyserver.brewmaster.gebraeu.Brand;
import fantasyserver.brewmaster.gebraeu.Brennrechner;
import fantasyserver.brewmaster.gebraeu.Posten;
import fantasyserver.brewmaster.gebraeu.Rezept;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Brennt vergorenen Sud zu Schnaps. Aus zwei Portionen wird eine, und das Kuehlwasser ist danach verbraucht. */
public class Brennblase extends GeraetBlockEntity
{
    public static final int DURCHGAENGE = 0;
    public static final int FEUER = 1;
    public static final int VORLAUF = 2;
    public static final int NACHLAUF = 3;

    public Brennblase(final BlockPos pos, final BlockState state)
    {
        super(Inhalt.BRENNBLASE_BE.get(), GeraetArt.BRENNBLASE, pos, state);
    }

    @Override
    protected boolean nimmtPhase(final Sud s)
    {
        return s.phase() == Sud.VERGOREN;
    }

    @Override
    public boolean abgabebereit()
    {
        return sud != null && !laeuft() && sud.phase() == Sud.GEBRANNT;
    }

    @Override
    public String hindernis()
    {
        return laeuft() ? "laeuft" : sud == null ? "vergorenes" : sud.phase() != Sud.VERGOREN ? "gebrannt" : !Brennrechner.geeignet(sud) ? "alkohol" : portionen < Brennrechner.AUSBEUTE ? "zu_wenig"
                : wasser <= 0 ? "kuehlwasser" : !Waerme.unter(this) ? "waerme" : null;
    }

    private Sud rechne(final List<Posten> korb)
    {
        final double v = volumen();
        final Brand b = new Brand(regler[DURCHGAENGE], regler[FEUER], regler[VORLAUF], regler[NACHLAUF], korb.stream().map(p -> genormt(p, v)).toList());
        return Brennrechner.brenne(sud, b, korb.stream().map(p -> new Brennrechner.Korbgabe(zutaten().verarbeitet(p.ware()).profil(), p.ware().klasse(), p.menge() / v)).toList());
    }

    /** Der Schnaps, den diese Einstellungen ergeben, fuer das Menue. Fertiger Schnaps bleibt, wie er ist. */
    @Nullable
    public Sud vorschau()
    {
        if (sud == null || sud.phase() != Sud.VERGOREN)
        {
            return sud;
        }
        final List<Posten> korb = new ArrayList<>();
        for (int i = 0; i < lager.getSlots(); i++)
        {
            final int n = lager.getStackInSlot(i).getCount();
            zutaten().ware(lager.getStackInSlot(i)).ifPresent(w -> korb.add(new Posten(w, n)));
        }
        return rechne(korb);
    }

    /** Gerechnet wird gleich zu Beginn, denn der Korb ist dann verbraucht. Herausnehmen laesst sich der Schnaps erst am Ende. */
    @Override
    protected void beginne()
    {
        final List<Posten> korb = new ArrayList<>();
        for (int i = 0; i < lager.getSlots(); i++)
        {
            final Posten p = verbrauche(i);
            if (p != null)
            {
                korb.add(p);
            }
        }
        sud = rechne(korb);
        portionen /= Brennrechner.AUSBEUTE;
        wasser--;
        laufe(Config.ticks(Brennrechner.sekunden(regler[DURCHGAENGE], regler[FEUER]) * 20.0));
    }

    @Override
    protected void vollende()
    {
    }

    @Override
    public boolean uebernimm(final Rezept r)
    {
        if (r.brand().da())
        {
            stelle(DURCHGAENGE, r.brand().durchgaenge());
            stelle(FEUER, r.brand().feuer());
            stelle(VORLAUF, r.brand().vorlauf());
            stelle(NACHLAUF, r.brand().nachlauf());
        }
        return r.brand().da();
    }
}
