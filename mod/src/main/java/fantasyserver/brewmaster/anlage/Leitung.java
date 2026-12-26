package fantasyserver.brewmaster.anlage;

import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.EnumProperty;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Rohrnetz auf einer Seite einer Pumpe: alle verbundenen Rohre und Ventile und die Grossgeraete daran, die naechsten zuerst. */
public record Leitung(List<BlockPos> rohre, List<GeraetBlockEntity> geraete)
{
    /** Was gerade durch ein Rohr fliesst. */
    public enum Fluss implements StringRepresentable
    {
        LEER, SUD, WASSER;

        @Override
        public String getSerializedName()
        {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Fluss> FLUSS = EnumProperty.create("fluss", Fluss.class);
    private static final int HOECHSTENS = 256;

    private record Schritt(BlockPos pos, Direction seite)
    {
    }

    /** Kann ein Rohr an dieser Seite des Blocks ansetzen? */
    public static boolean anschluss(final BlockState s, final Direction seite)
    {
        return switch (s.getBlock())
        {
            case RohrBlock r -> true;
            case VentilBlock v -> s.getValue(VentilBlock.ACHSE) == seite.getAxis();
            case PumpeBlock p -> s.getValue(PumpeBlock.RICHTUNG).getAxis() == seite.getAxis();
            case GrossGeraetBlock g -> GrossGeraetBlock.stutzen(s, seite);
            default -> false;
        };
    }

    public static Leitung suche(final Level level, final BlockPos pumpe, final Direction richtung)
    {
        final Leitung l = new Leitung(new ArrayList<>(), new ArrayList<>());
        l.verfolge(level, List.of(new Schritt(pumpe.relative(richtung), richtung.getOpposite())), Set.of(pumpe));
        return l;
    }

    private void verfolge(final Level level, final List<Schritt> von, final Set<BlockPos> tabu)
    {
        final Set<BlockPos> gesehen = new HashSet<>(tabu);
        final Deque<Schritt> offen = new ArrayDeque<>(von);
        while (!offen.isEmpty() && rohre.size() < HOECHSTENS)
        {
            final Schritt a = offen.poll();
            if (!level.isLoaded(a.pos()))
            {
                continue;
            }
            final BlockState s = level.getBlockState(a.pos());
            if (!anschluss(s, a.seite()))
            {
                continue;
            }
            if (s.getBlock() instanceof GrossGeraetBlock g)
            {
                final GeraetBlockEntity e = g.geraet(level, a.pos(), s);
                if (e != null && !geraete.contains(e))
                {
                    geraete.add(e);
                }
                continue;
            }
            if (s.getBlock() instanceof PumpeBlock || s.getBlock() instanceof VentilBlock && !s.getValue(VentilBlock.OFFEN) || !gesehen.add(a.pos()))
            {
                continue;
            }
            rohre.add(a.pos());
            for (final Direction d : Direction.values())
            {
                if (d != a.seite() && anschluss(s, d) && !gesehen.contains(a.pos().relative(d)))
                {
                    offen.add(new Schritt(a.pos().relative(d), d.getOpposite()));
                }
            }
        }
    }

    public void zeige(final Level level, final Fluss f)
    {
        for (final BlockPos p : rohre)
        {
            final BlockState s = level.getBlockState(p);
            if (s.hasProperty(FLUSS) && s.getValue(FLUSS) != f)
            {
                level.setBlock(p, s.setValue(FLUSS, f), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }

    /** Nach einer Unterbrechung steht alles still. Eine laufende Pumpe zeigt den Fluss gleich darauf wieder an. */
    public static void beruhige(final Level level, final BlockPos pos)
    {
        if (level.isClientSide())
        {
            return;
        }
        for (final Direction d : Direction.values())
        {
            final BlockState n = level.isLoaded(pos.relative(d)) ? level.getBlockState(pos.relative(d)) : null;
            if (n != null && n.hasProperty(FLUSS) && n.getValue(FLUSS) != Fluss.LEER)
            {
                suche(level, pos, d).zeige(level, Fluss.LEER);
            }
        }
    }

    static boolean verbunden(final BlockGetter level, final BlockPos pos, final Direction d)
    {
        return anschluss(level.getBlockState(pos.relative(d)), d.getOpposite());
    }
}
