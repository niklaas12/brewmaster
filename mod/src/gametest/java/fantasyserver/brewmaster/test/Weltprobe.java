package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/** Oeffnet Chunks aus der Kopie einer alten Welt und zaehlt, was darin von Braumeister und Botanik steht. Aufruf: werkzeuge/welt.sh */
@EventBusSubscriber(modid = Brewmaster.MOD_ID)
public final class Weltprobe
{
    private Weltprobe()
    {
    }

    @SubscribeEvent
    public static void gestartet(final ServerStartedEvent e) throws IOException
    {
        if (System.getProperty("brewmaster.weltprobe") == null)
        {
            return;
        }
        final ServerLevel l = e.getServer().overworld();
        final Map<String, Integer> zahl = new TreeMap<>();
        int chunks = 0;
        for (final String z : Files.readAllLines(Path.of("chunks.txt")))
        {
            final String[] t = z.split(" ");
            final LevelChunk c = l.getChunk(Integer.parseInt(t[0]), Integer.parseInt(t[1]));
            chunks++;
            for (final BlockPos p : BlockPos.betweenClosed(c.getPos().getMinBlockX(), l.getMinBuildHeight(), c.getPos().getMinBlockZ(), c.getPos().getMaxBlockX(), 200, c.getPos().getMaxBlockZ()))
            {
                final BlockState s = c.getBlockState(p);
                final var id = BuiltInRegistries.BLOCK.getKey(s.getBlock());
                if (id.getNamespace().equals(Brewmaster.MOD_ID) || id.getNamespace().equals("botanik"))
                {
                    zahl.merge(id.toString(), 1, Integer::sum);
                    if (l.getBlockEntity(p) instanceof GeraetBlockEntity g)
                    {
                        Brewmaster.LOGGER.info("WELT {} {}", id, g.saveWithoutMetadata(l.registryAccess()));
                    }
                }
            }
        }
        zahl.forEach((k, n) -> Brewmaster.LOGGER.info("WELT {} x {}", k, n));
        Brewmaster.LOGGER.info("WELT fertig, {} Chunks", chunks);
        e.getServer().halt(false);
    }
}
