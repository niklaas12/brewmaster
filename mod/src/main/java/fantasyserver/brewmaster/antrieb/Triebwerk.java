package fantasyserver.brewmaster.antrieb;

import fantasyserver.brewmaster.anlage.PumpeBlockEntity;
import fantasyserver.brewmaster.geraet.Ruettelpult;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/**
 * Verteilt die Kraft von Wasserraedern und Stirlingmotoren auf Pumpen. Gerechnet wird nur, wenn sich an einem Triebwerk etwas aendert.
 * Alle verbundenen Teile drehen sich gleich schnell, die Kraft teilt sich auf die Pumpen auf. Ein Ruettelpult braucht kaum etwas und zaehlt nicht mit.
 */
public final class Triebwerk
{
    /** 0 steht, 1 bis 3 dreht immer schneller, 4 bis 6 ebenso andersherum. */
    public static final IntegerProperty TEMPO = IntegerProperty.create("tempo", 0, 6);
    public static final int STUFEN = 3;
    private static final int HOECHSTENS = 512;
    /** Nur an die Spieler schicken, keine Nachbarn anstossen. */
    private static final int LEISE = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Ein Block, der Drehung weitergibt, erzeugt oder verbraucht. */
    public interface Teil
    {
        /** Greift an dieser Seite eine Welle an? */
        boolean greift(BlockState state, Direction seite);

        /** Erzeugte Kraft. Das Vorzeichen ist die Drehrichtung. */
        default int leistung(final Level level, final BlockPos pos, final BlockState state)
        {
            return 0;
        }
    }

    private Triebwerk()
    {
    }

    public static void aktualisiere(final Level level, final BlockPos start)
    {
        if (level.isClientSide() || !(level.getBlockState(start).getBlock() instanceof Teil))
        {
            return;
        }
        final Set<BlockPos> netz = new HashSet<>();
        final Deque<BlockPos> offen = new ArrayDeque<>();
        netz.add(start.immutable());
        offen.add(start.immutable());
        int summe = 0;
        int pumpen = 0;
        int richtung = 0;
        while (!offen.isEmpty())
        {
            final BlockPos p = offen.poll();
            final BlockState s = level.getBlockState(p);
            final Teil t = (Teil) s.getBlock();
            final int l = t.leistung(level, p, s);
            summe += Math.abs(l);
            richtung = richtung == 0 ? Integer.signum(l) : richtung;
            pumpen += level.getBlockEntity(p) instanceof PumpeBlockEntity ? 1 : 0;
            for (final Direction d : Direction.values())
            {
                final BlockPos n = p.relative(d);
                if (netz.size() < HOECHSTENS && t.greift(s, d) && !netz.contains(n) && level.isLoaded(n))
                {
                    final BlockState ns = level.getBlockState(n);
                    if (ns.getBlock() instanceof Teil nt && nt.greift(ns, d.getOpposite()))
                    {
                        netz.add(n);
                        offen.add(n);
                    }
                }
            }
        }
        final float anteil = summe / (float) Math.max(1, pumpen);
        final int stufe = summe == 0 ? 0 : anteil < 2 ? 1 : anteil < 4 ? 2 : STUFEN;
        final int tempo = stufe > 0 && richtung < 0 ? stufe + STUFEN : stufe;
        for (final BlockPos p : netz)
        {
            final BlockState s = level.getBlockState(p);
            if (s.hasProperty(TEMPO) && s.getValue(TEMPO) != tempo)
            {
                level.setBlock(p, s.setValue(TEMPO, tempo), LEISE);
            }
            if (level.getBlockEntity(p) instanceof PumpeBlockEntity pumpe)
            {
                pumpe.treibe(anteil);
            }
            else if (level.getBlockEntity(p) instanceof Ruettelpult pult)
            {
                pult.treibe(summe > 0);
            }
        }
    }

    /** Nach dem Abbau eines Teils: Was daran hing, neu berechnen. */
    public static void trenne(final Level level, final BlockPos pos, final BlockState alt)
    {
        if (alt.getBlock() instanceof Teil t)
        {
            for (final Direction d : Direction.values())
            {
                if (t.greift(alt, d) && level.isLoaded(pos.relative(d)))
                {
                    aktualisiere(level, pos.relative(d));
                }
            }
        }
    }

    /** Umdrehung in Grad, fuer die Bilder. */
    public static float winkel(final BlockState s, final long zeit, final float teil)
    {
        final int t = s.hasProperty(TEMPO) ? s.getValue(TEMPO) : 0;
        if (t == 0)
        {
            return 0;
        }
        final int stufe = (t - 1) % STUFEN + 1;
        // 720 Ticks sind immer ganze Umdrehungen: So bleibt die Zeit klein genug fuer genaue Winkel
        final float w = (zeit % 720 + teil) * stufe * 2.5F;
        return t > STUFEN ? -w : w;
    }
}
