package fantasyserver.brewmaster.anlage;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.geraet.GeraetArt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Map;

/** Umrisse der Grossgeraete je Block. Die Masse schreibt werkzeuge/modelle.py zusammen mit den Modellen. */
final class Formen
{
    private static final Map<GeraetArt, VoxelShape[][]> ALLE = new EnumMap<>(GeraetArt.class);

    static
    {
        try (var ein = Formen.class.getResourceAsStream("/brewmaster_formen.json"))
        {
            if (ein != null)
            {
                final JsonObject o = JsonParser.parseReader(new InputStreamReader(ein, StandardCharsets.UTF_8)).getAsJsonObject();
                for (final GeraetArt art : GeraetArt.values())
                {
                    if (o.has(art.getSerializedName()))
                    {
                        ALLE.put(art, lies(o.getAsJsonArray(art.getSerializedName())));
                    }
                }
            }
        }
        catch (final Exception e)
        {
            Brewmaster.LOGGER.warn("Umrisse der Grossgeraete nicht lesbar, es gelten volle Bloecke", e);
        }
    }

    private Formen()
    {
    }

    private static VoxelShape[][] lies(final JsonArray teile)
    {
        final VoxelShape[][] f = new VoxelShape[4][GrossGeraetBlock.TEILE];
        for (int t = 0; t < GrossGeraetBlock.TEILE; t++)
        {
            final JsonElement e = t < teile.size() ? teile.get(t) : null;
            for (int r = 0; r < 4; r++)
            {
                f[r][t] = Shapes.block();
            }
            if (e != null && e.isJsonArray())
            {
                final JsonArray a = e.getAsJsonArray();
                final double x0 = a.get(0).getAsDouble();
                final double y0 = a.get(1).getAsDouble();
                final double z0 = a.get(2).getAsDouble();
                final double x1 = a.get(3).getAsDouble();
                final double y1 = a.get(4).getAsDouble();
                final double z1 = a.get(5).getAsDouble();
                // Sued, West, Nord, Ost: die Reihenfolge von Direction.get2DDataValue
                f[Direction.NORTH.get2DDataValue()][t] = Block.box(x0, y0, z0, x1, y1, z1);
                f[Direction.EAST.get2DDataValue()][t] = Block.box(16 - z1, y0, x0, 16 - z0, y1, x1);
                f[Direction.SOUTH.get2DDataValue()][t] = Block.box(16 - x1, y0, 16 - z1, 16 - x0, y1, 16 - z0);
                f[Direction.WEST.get2DDataValue()][t] = Block.box(z0, y0, 16 - x1, z1, y1, 16 - x0);
            }
        }
        return f;
    }

    static VoxelShape form(final GeraetArt art, final Direction front, final int teil)
    {
        final VoxelShape[][] f = ALLE.get(art);
        return f == null ? Shapes.block() : f[front.get2DDataValue()][teil];
    }
}
