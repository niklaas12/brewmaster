package fantasyserver.brewmaster.anlage;

import fantasyserver.brewmaster.geraet.GeraetArt;
import fantasyserver.brewmaster.geraet.GeraetBlock;
import fantasyserver.brewmaster.geraet.GeraetBlockEntity;
import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Baut aus einem Wuerfel Kupferblech und einem einfachen Geraet ein Grossgeraet und zerlegt es wieder. */
public final class Grossbau
{
    private static boolean zerlegt;

    private Grossbau()
    {
    }

    @Nullable
    public static GrossGeraetBlock gross(final GeraetArt art)
    {
        return switch (art)
        {
            case MAISCHBOTTICH -> Inhalt.GROSS_MAISCHBOTTICH.get();
            case SUDKESSEL -> Inhalt.GROSS_SUDKESSEL.get();
            case GAERBOTTICH -> Inhalt.GROSS_GAERBOTTICH.get();
            case REIFEFASS -> Inhalt.GROSS_REIFEFASS.get();
            case KELTER -> Inhalt.GROSS_KELTER.get();
            case BRENNBLASE -> Inhalt.GROSS_BRENNBLASE.get();
            default -> null;
        };
    }

    public static Block einfach(final GeraetArt art)
    {
        return switch (art)
        {
            case MAISCHBOTTICH -> Inhalt.MAISCHBOTTICH.get();
            case SUDKESSEL -> Inhalt.SUDKESSEL.get();
            case GAERBOTTICH -> Inhalt.GAERBOTTICH.get();
            case REIFEFASS -> Inhalt.REIFEFASS.get();
            case KELTER -> Inhalt.KELTER.get();
            case BRENNBLASE -> Inhalt.BRENNBLASE.get();
            case RUETTELPULT -> Inhalt.RUETTELPULT.get();
            case MALZTENNE -> Inhalt.MALZTENNE.get();
            case DARRE -> Inhalt.DARRE.get();
        };
    }

    /** Das einfache Geraet in der Hand, aus dem ein Grossgeraet werden kann. */
    @Nullable
    public static GeraetArt kernart(final ItemStack hand)
    {
        return hand.getItem() instanceof BlockItem b && b.getBlock() instanceof GeraetBlock g && !(g instanceof GrossGeraetBlock) && gross(g.art()) != null ? g.art() : null;
    }

    /** Die Plaetze des Wuerfels, an denen kein Kupferblech steht. */
    public static List<BlockPos> fehlend(final Level level, final BlockPos kern, final Direction front)
    {
        final List<BlockPos> l = new ArrayList<>();
        for (int t = 0; t < GrossGeraetBlock.TEILE; t++)
        {
            final BlockPos p = kern.offset(GrossGeraetBlock.versatz(t, front));
            if (!level.getBlockState(p).is(Inhalt.KESSELBLECH.get()))
            {
                l.add(p);
            }
        }
        return l;
    }

    /** Der angeklickte Block kann jeder der 27 sein. Es zaehlt der Wuerfel, dem am wenigsten fehlt, bei Gleichstand der mit dem Klick naeher an der Frontmitte. */
    public static boolean forme(final ServerLevel level, final BlockPos geklickt, final Direction seite, final Player wer, final ItemStack hand, final GeraetArt art)
    {
        if (hand.has(DataComponents.BLOCK_ENTITY_DATA))
        {
            wer.displayClientMessage(Component.translatable("hindernis.brewmaster.kern_gefuellt"), true);
            return false;
        }
        final Direction front = seite.getAxis().isHorizontal() ? seite : wer.getDirection().getOpposite();
        BlockPos kern = null;
        List<BlockPos> fehlt = null;
        int rang = 0;
        for (int t = 0; t < GrossGeraetBlock.TEILE; t++)
        {
            final BlockPos k = geklickt.subtract(GrossGeraetBlock.versatz(t, front));
            final List<BlockPos> f = fehlend(level, k, front);
            final int r = f.size() * 10 + Math.abs(t % 3 - 1) + Math.abs(t / 9 - 1) + t / 3 % 3;
            if (kern == null || r < rang)
            {
                kern = k;
                fehlt = f;
                rang = r;
            }
        }
        if (!fehlt.isEmpty())
        {
            wer.displayClientMessage(Component.translatable("hindernis.brewmaster.wuerfel", fehlt.size()), true);
            fehlt.forEach(p -> level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0));
            return false;
        }
        final GrossGeraetBlock b = gross(art);
        for (int t = 0; t < GrossGeraetBlock.TEILE; t++)
        {
            level.setBlock(kern.offset(GrossGeraetBlock.versatz(t, front)), b.defaultBlockState().setValue(GrossGeraetBlock.TEIL, t).setValue(GeraetBlock.RICHTUNG, front), Block.UPDATE_ALL);
        }
        for (int t = 0; t < GrossGeraetBlock.TEILE; t++)
        {
            level.invalidateCapabilities(kern.offset(GrossGeraetBlock.versatz(t, front)));
        }
        hand.consume(1, wer);
        level.playSound(null, kern.above(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 0.7F, 0.8F);
        wer.displayClientMessage(Component.translatable("meldung.brewmaster.gross_gebaut", b.getName()), true);
        return true;
    }

    /**
     * Macht aus dem Grossgeraet wieder Kupferblech. Das einfache Geraet faellt vor die Front. Es behaelt, was in ein einfaches Geraet passt,
     * der Rest des Suds laeuft aus.
     */
    static void zerlege(final Level level, final BlockPos kern, final Direction front, final GrossGeraetBlock block)
    {
        if (zerlegt || level.isClientSide())
        {
            return;
        }
        zerlegt = true;
        try
        {
            final BlockPos vorn = kern.relative(front, 2);
            if (level.getBlockEntity(kern) instanceof GeraetBlockEntity g)
            {
                final ItemStack stueck = new ItemStack(einfach(block.art()));
                if (g.gefuellt())
                {
                    g.kuerze();
                    g.saveToItem(stueck, level.registryAccess());
                }
                else
                {
                    g.inhalt().forEach(s -> Block.popResource(level, vorn, s.copy()));
                }
                Block.popResource(level, vorn, stueck);
            }
            for (int t = 0; t < GrossGeraetBlock.TEILE; t++)
            {
                final BlockPos p = kern.offset(GrossGeraetBlock.versatz(t, front));
                if (level.getBlockState(p).is(block))
                {
                    level.setBlock(p, Inhalt.KESSELBLECH.get().defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        finally
        {
            zerlegt = false;
        }
    }
}
