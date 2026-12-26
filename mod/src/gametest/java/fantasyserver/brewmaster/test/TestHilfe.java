package fantasyserver.brewmaster.test;

import com.mojang.authlib.GameProfile;
import fantasyserver.botanik.Botanik;
import fantasyserver.botanik.sorte.Erbgut;
import fantasyserver.botanik.zucht.PflanzeBlock;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.inhalt.Register;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

import java.util.Optional;
import java.util.UUID;

/** Gemeinsame Helfer fuer GameTests. */
final class TestHilfe
{
    private TestHilfe()
    {
    }

    /** Freie Flaeche hoch ueber dem Testfeld. Jeder Test nimmt eine eigene Hoehe. */
    static BlockPos platz(final GameTestHelper h, final int oben)
    {
        final BlockPos p = h.absolutePos(new BlockPos(0, 0, 0)).above(oben);
        for (final BlockPos q : BlockPos.betweenClosed(p.offset(-3, -1, -3), p.offset(3, 6, 3)))
        {
            h.getLevel().setBlock(q, (q.getY() < p.getY() ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        }
        return p;
    }

    static Mischung.Daten daten(final GameTestHelper h)
    {
        final var reg = h.getLevel().registryAccess();
        return Mischung.Daten.aus(Register.alle(reg, Register.BRAUPROFIL), Register.alle(reg, Register.ZUTAT), Register.alle(reg, Register.HEFE), Register.alle(reg, Register.STIL));
    }

    /** Echter Spieler im Ueberlebensmodus. Danach {@link #weg} aufrufen. */
    static ServerPlayer spieler(final GameTestHelper h, final BlockPos p)
    {
        final CommonListenerCookie keks = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "test-brauer"), false);
        final ServerPlayer s = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), keks.gameProfile(), keks.clientInformation());
        final Connection verbindung = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(verbindung);
        // Alle Kanaele gelten als ausgehandelt, sonst stuerzen Mods ab, die beim Betreten ungeprueft Pakete schicken
        NetworkRegistry.configureMockConnection(verbindung);
        h.getLevel().getServer().getPlayerList().placeNewPlayer(verbindung, s, keks);
        s.setGameMode(GameType.SURVIVAL);
        s.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 2.5, 0, 0);
        s.getInventory().clearContent();
        s.removeAllEffects();
        return s;
    }

    static void weg(final GameTestHelper h, final ServerPlayer s)
    {
        h.getLevel().getServer().getPlayerList().remove(s);
    }

    /** Rechtsklick auf die Oberseite eines Blocks, wie im Spiel. */
    static void klick(final ServerPlayer s, final BlockPos pos, final ItemStack hand)
    {
        s.setItemInHand(InteractionHand.MAIN_HAND, hand);
        s.gameMode.useItemOn(s, s.level(), hand, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    /** Ernte einer Sorte aus Botanik, alle Werte des Saatguts gleich. */
    static ItemStack ernte(final String sorte, final int wert, final int zahl)
    {
        return PflanzeBlock.ernte(ServerLifecycleHooks.getCurrentServer().registryAccess(), new Erbgut(Botanik.id(sorte), Optional.empty(), wert, wert, wert, wert), zahl);
    }

    @SuppressWarnings("unchecked")
    static <T extends GeraetBlockEntity> T stelle(final GameTestHelper h, final BlockPos p, final Block b)
    {
        h.getLevel().setBlock(p, b.defaultBlockState(), 3);
        return (T) h.getLevel().getBlockEntity(p);
    }

    static void pruefe(final boolean gut, final String text)
    {
        if (!gut)
        {
            throw new net.minecraft.gametest.framework.GameTestAssertException(text);
        }
    }

    static void gleich(final Object soll, final Object ist, final String text)
    {
        pruefe(soll.equals(ist), text + ": erwartet " + soll + ", ist " + ist);
    }

    /**
     * Laedt die Umgebung und fuehrt den Test erst aus, wenn Wesen dort gefunden werden und ticken. Direkt nach {@link TestChunks#laden}
     * ist das unter Last noch nicht so: Dann findet die Umkreissuche frisch gesetzte Wesen nicht, und der Test wackelt.
     */
    static net.minecraft.gametest.framework.GameTestSequence sobaldGeladen(final GameTestHelper h, final BlockPos p, final int r, final Runnable test)
    {
        TestChunks.laden(h, p, r);
        return h.startSequence().thenWaitUntil(() -> {
            for (int x = p.getX() - r >> 4; x <= p.getX() + r >> 4; x++)
            {
                for (int z = p.getZ() - r >> 4; z <= p.getZ() + r >> 4; z++)
                {
                    final boolean geladen = h.getLevel().isPositionEntityTicking(new BlockPos(x << 4, p.getY(), z << 4));
                    if (!geladen)
                    {
                        verschnaufen(h);
                    }
                    h.assertTrue(geladen, "Chunks noch nicht geladen");
                }
            }
        }).thenExecute(test);
    }

    /**
     * In {@code thenWaitUntil}: Stimmt das Licht schon? Es wird in einem eigenen Thread berechnet. Der Server tickt im Test ungebremst und
     * liesse ihm unter Last sonst zu wenig Zeit, bevor die Frist des Tests ablaeuft.
     */
    static void lichtDa(final GameTestHelper h, final boolean stimmt, final String sonst)
    {
        if (!stimmt)
        {
            verschnaufen(h);
        }
        h.assertTrue(stimmt, sonst);
    }

    private static int zuletztVerschnauft = -1;

    /**
     * Haelt den Server hoechstens einmal je Tick kurz an. Er tickt im Test ungebremst, das Laden der Chunks braucht aber echte Zeit:
     * Unter Last laeuft sonst die Frist des Tests ab, bevor die Chunks da sind.
     */
    private static void verschnaufen(final GameTestHelper h)
    {
        final int tick = h.getLevel().getServer().getTickCount();
        if (tick != zuletztVerschnauft)
        {
            zuletztVerschnauft = tick;
            java.util.concurrent.locks.LockSupport.parkNanos(25_000_000L);
        }
    }
}
