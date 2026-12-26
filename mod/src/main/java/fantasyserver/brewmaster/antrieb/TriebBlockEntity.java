package fantasyserver.brewmaster.antrieb;

import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Traegt die Drehbewegung im Bild. Bei Wasserrad und Stirlingmotor sieht sie nach, ob sich die Kraft geaendert hat. */
public class TriebBlockEntity extends BlockEntity
{
    private static final int TAKT = 20;
    /** Hin und wieder ohne Anlass rechnen: Ein Teil des Triebwerks kann in einem Chunk liegen, der erst spaeter geladen wurde. */
    private static final int AUFFRISCHEN = 10;

    private int zuletzt = Integer.MIN_VALUE;
    private int runde;

    public TriebBlockEntity(final BlockPos pos, final BlockState state)
    {
        super(Inhalt.TRIEB_BE.get(), pos, state);
    }

    void pruefe(final Level level, final BlockPos pos, final java.util.function.IntSupplier kraft)
    {
        if (zuletzt != Integer.MIN_VALUE && (level.getGameTime() + (pos.hashCode() & 0xFFFF)) % TAKT != 0)
        {
            return;
        }
        final int jetzt = kraft.getAsInt();
        if (jetzt != zuletzt || ++runde >= AUFFRISCHEN)
        {
            zuletzt = jetzt;
            runde = 0;
            Triebwerk.aktualisiere(level, pos);
        }
    }
}
