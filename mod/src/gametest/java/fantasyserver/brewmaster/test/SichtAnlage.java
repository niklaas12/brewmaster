package fantasyserver.brewmaster.test;

import fantasyserver.brewmaster.anlage.GrossGeraetBlock;
import fantasyserver.brewmaster.anlage.Grossbau;
import fantasyserver.brewmaster.anlage.PumpeBlock;
import fantasyserver.brewmaster.anlage.VentilBlock;
import fantasyserver.brewmaster.antrieb.StirlingBlock;
import fantasyserver.brewmaster.antrieb.WasserradBlock;
import fantasyserver.brewmaster.antrieb.WelleBlock;
import fantasyserver.brewmaster.gebraeu.Sud;
import fantasyserver.brewmaster.geraet.GeraetArt;
import fantasyserver.brewmaster.geraet.GeraetBlock;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.hefe.Hefen;
import fantasyserver.brewmaster.hefe.Hefeprobe;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Baut fuer die Sichtpruefung eine Brauerei aus vier Grossgeraeten mit Pumpen, Stirlingmotor und Wasserrad auf. */
final class SichtAnlage
{
    private static final int Y = -60;

    private SichtAnlage()
    {
    }

    private static void setze(final ServerLevel l, final int x, final int y, final int z, final BlockState s)
    {
        final BlockPos p = new BlockPos(x, Y + y, z);
        l.setBlock(p, Block.updateFromNeighbourShapes(s, l, p), 3);
    }

    private static GeraetBlockEntity gross(final ServerLevel l, final int x, final GeraetArt art)
    {
        final BlockPos kern = new BlockPos(x, Y, 0);
        for (int t = 0; t < GrossGeraetBlock.TEILE; t++)
        {
            l.setBlock(kern.offset(GrossGeraetBlock.versatz(t, Direction.SOUTH)), Grossbau.gross(art).defaultBlockState().setValue(GrossGeraetBlock.TEIL, t).setValue(GeraetBlock.RICHTUNG, Direction.SOUTH), 3);
        }
        return (GeraetBlockEntity) l.getBlockEntity(kern);
    }

    static void baue(final ServerLevel l)
    {
        final Mischung.Daten d = Mischung.Daten.aus(fantasyserver.brewmaster.inhalt.Register.alle(l.registryAccess(), fantasyserver.brewmaster.inhalt.Register.BRAUPROFIL),
                fantasyserver.brewmaster.inhalt.Register.alle(l.registryAccess(), fantasyserver.brewmaster.inhalt.Register.ZUTAT),
                fantasyserver.brewmaster.inhalt.Register.alle(l.registryAccess(), fantasyserver.brewmaster.inhalt.Register.HEFE),
                fantasyserver.brewmaster.inhalt.Register.alle(l.registryAccess(), fantasyserver.brewmaster.inhalt.Register.STIL));
        final Sud hell = Meisterbiere.alle().get("helles").vergoren(d);
        final Sud wuerze = new Sud(Sud.WUERZE, 12, 0.7F, hell.aromen(), 0, 14, 60, 0, 0, 0, hell.rezept());
        l.setBlock(new BlockPos(62, Y - 1, 0), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        l.setBlock(new BlockPos(70, Y - 1, 0), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        final GeraetBlockEntity maische = gross(l, 62, GeraetArt.MAISCHBOTTICH);
        maische.fuelle(wuerze, 64, "Test");
        // Der Kessel ist leer und wird aus dem Maischbottich gefuellt
        gross(l, 70, GeraetArt.SUDKESSEL);
        final GeraetBlockEntity gaer = gross(l, 78, GeraetArt.GAERBOTTICH);
        gaer.fuelle(new Sud(Sud.GEKOCHT, 12, 0.7F, hell.aromen(), 25, 14, 60, 0, 0, 0, hell.rezept()), 48, "Test");
        gaer.lager().setStackInSlot(0, Hefen.stack(new Hefeprobe(fantasyserver.brewmaster.Brewmaster.id("obergaerig"), 2), 3));
        gaer.starte(null);
        gross(l, 84, GeraetArt.REIFEFASS).fuelle(Meisterbiere.alle().get("stout").vergoren(d), 40, "Test");
        // Leitung vom Maischbottich zum Kessel, die Pumpe in der Mitte
        final BlockState rohr = Inhalt.ROHR.get().defaultBlockState();
        for (final int x : new int[]{64, 65, 67, 68})
        {
            setze(l, x, 0, 0, rohr);
        }
        setze(l, 66, 0, 0, Inhalt.PUMPE.get().defaultBlockState().setValue(PumpeBlock.RICHTUNG, Direction.EAST));
        setze(l, 72, 0, 0, rohr);
        setze(l, 73, 0, 0, Inhalt.VENTIL.get().defaultBlockState().setValue(VentilBlock.ACHSE, Direction.Axis.X));
        setze(l, 74, 0, 0, Inhalt.PUMPE.get().defaultBlockState().setValue(PumpeBlock.RICHTUNG, Direction.EAST));
        setze(l, 75, 0, 0, rohr);
        setze(l, 76, 0, 0, rohr);
        setze(l, 72, 1, 0, rohr);
        // Antrieb: hinten der Motor, auf der anderen Seite das Wasserrad
        final BlockState wz = Inhalt.WELLE.get().defaultBlockState().setValue(WelleBlock.ACHSE, Direction.Axis.Z);
        final BlockState wx = Inhalt.WELLE.get().defaultBlockState().setValue(WelleBlock.ACHSE, Direction.Axis.X);
        for (final int z : new int[]{-1, -2, -3, -5})
        {
            setze(l, 66, 0, z, wz);
        }
        setze(l, 66, 0, -4, Inhalt.GETRIEBE.get().defaultBlockState());
        l.setBlock(new BlockPos(66, Y - 1, -6), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        setze(l, 66, 0, -6, Inhalt.STIRLINGMOTOR.get().defaultBlockState().setValue(StirlingBlock.RICHTUNG, Direction.SOUTH));
        setze(l, 66, 1, -4, Inhalt.WELLE.get().defaultBlockState().setValue(WelleBlock.ACHSE, Direction.Axis.Y));
        setze(l, 66, 2, -4, Inhalt.GETRIEBE.get().defaultBlockState());
        setze(l, 65, 2, -4, wx);
        setze(l, 64, 2, -4, wx);
        setze(l, 63, 2, -4, Inhalt.WASSERRAD.get().defaultBlockState().setValue(WasserradBlock.ACHSE, Direction.Axis.X));
        // Schacht aus Glas, in dem das Wasser am Rad vorbei faellt
        for (int y = 0; y <= 4; y++)
        {
            for (final int[] q : new int[][]{{62, -3}, {64, -3}, {63, -2}})
            {
                setze(l, q[0], y, q[1], Blocks.GLASS.defaultBlockState());
            }
        }
        setze(l, 63, 4, -4, Blocks.GLASS.defaultBlockState());
        setze(l, 63, 0, -4, Blocks.GLASS.defaultBlockState());
        setze(l, 63, 4, -3, Blocks.WATER.defaultBlockState());

        // Zwei Geraete in Arbeit: hier drehen sich die Ruehrwerke
        l.setBlock(new BlockPos(92, Y - 1, 0), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        l.setBlock(new BlockPos(97, Y - 1, 0), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        final GeraetBlockEntity ruehrt = gross(l, 92, GeraetArt.MAISCHBOTTICH);
        ruehrt.lager().setStackInSlot(0, new ItemStack(Items.WHEAT, 64));
        ruehrt.fuelleWasser();
        ruehrt.starte(null);
        final GeraetBlockEntity kocht = gross(l, 97, GeraetArt.SUDKESSEL);
        kocht.fuelle(wuerze, 64, "Test");
        kocht.starte(null);
        final GeraetBlockEntity presst = gross(l, 103, GeraetArt.KELTER);
        presst.lager().setStackInSlot(0, new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("vinery:red_grape")), 64));
        presst.starte(null);
        l.setBlock(new BlockPos(108, Y - 1, 0), Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
        final GeraetBlockEntity brennt = gross(l, 108, GeraetArt.BRENNBLASE);
        brennt.fuelle(Meisterbiere.weine().get("weisswein").vergoren(d), 64, "Test");
        brennt.fuelleWasser();
        brennt.starte(null);
    }
}
