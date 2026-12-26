package fantasyserver.brewmaster.hefe;

import fantasyserver.brewmaster.Brewmaster;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import fantasyserver.botanik.klima.Klima;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Hefestaemme nachschlagen und in der Umgebung finden. */
public final class Hefen
{
    /** Ohne Hefe siedelt sich dieser Stamm von selbst an. */
    public static final ResourceLocation WILD = Brewmaster.id("wildhefe");
    public static final ResourceLocation BACKHEFE = Brewmaster.id("backhefe");
    private static final int UMKREIS = 4;

    private Hefen()
    {
    }

    /** Welche Hefe dieses Item ist. Hefe anderer Mods zaehlt immer als 1. Generation. */
    public static Optional<Hefeprobe> probe(final HolderLookup.Provider reg, final ItemStack stack)
    {
        if (stack.isEmpty())
        {
            return Optional.empty();
        }
        final Hefeprobe h = stack.get(Inhalt.HEFEPROBE.get());
        if (h != null)
        {
            return Optional.of(h);
        }
        final String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return Register.alle(reg, Register.HEFE).entrySet().stream().filter(e -> e.getValue().gegenstand().filter(id::equals).isPresent()).findFirst()
                .map(e -> new Hefeprobe(e.getKey(), 1));
    }

    public static ItemStack stack(final Hefeprobe h, final int zahl)
    {
        final ItemStack s = new ItemStack(Inhalt.HEFE.get(), zahl);
        s.set(Inhalt.HEFEPROBE.get(), h);
        return s;
    }

    public static MutableComponent name(final ResourceLocation stamm)
    {
        return Component.translatableWithFallback("hefe." + stamm.getNamespace() + "." + stamm.getPath(), stamm.getPath());
    }

    /** Welche Staemme an diesem Ort leben, mit ihrem Gewicht. */
    public static Map<ResourceLocation, Integer> amOrt(final Level level, final BlockPos pos)
    {
        final int temperatur = Klima.temperatur(level, pos);
        final boolean himmel = level.canSeeSky(pos.above());
        final Map<ResourceLocation, Integer> m = new HashMap<>();
        Register.alle(level.registryAccess(), Register.HEFE).forEach((id, h) -> h.fund().ifPresent(f -> {
            if (temperatur >= f.minTemperatur() && temperatur <= f.maxTemperatur() && (f.hoehle().isEmpty() || f.hoehle().get() != himmel)
                    && (f.naehe().isEmpty() || inDerNaehe(level, pos, f.naehe())))
            {
                m.put(id, f.gewicht());
            }
        }));
        return m;
    }

    private static boolean inDerNaehe(final Level level, final BlockPos pos, final List<String> bloecke)
    {
        final List<java.util.function.Predicate<BlockState>> gesucht = new java.util.ArrayList<>();
        for (final String b : bloecke)
        {
            if (b.startsWith("#"))
            {
                final TagKey<net.minecraft.world.level.block.Block> tag = TagKey.create(Registries.BLOCK, ResourceLocation.parse(b.substring(1)));
                gesucht.add(s -> s.is(tag));
            }
            else
            {
                BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(b)).ifPresent(x -> gesucht.add(s -> s.is(x)));
            }
        }
        for (final BlockPos p : BlockPos.betweenClosed(pos.offset(-UMKREIS, -2, -UMKREIS), pos.offset(UMKREIS, 3, UMKREIS)))
        {
            final BlockState s = level.getBlockState(p);
            if (s.isAir())
            {
                continue;
            }
            if (gesucht.stream().anyMatch(g -> g.test(s)))
            {
                return true;
            }
        }
        return false;
    }

    /** Wuerfelt nach Gewicht. Findet sich nichts, ist es Backhefe. */
    public static ResourceLocation fange(final Level level, final BlockPos pos, final RandomSource zufall)
    {
        final Map<ResourceLocation, Integer> m = amOrt(level, pos);
        int wurf = zufall.nextInt(Math.max(1, m.values().stream().mapToInt(i -> i).sum()));
        for (final Map.Entry<ResourceLocation, Integer> e : m.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList())
        {
            wurf -= e.getValue();
            if (wurf < 0)
            {
                return e.getKey();
            }
        }
        return BACKHEFE;
    }
}
