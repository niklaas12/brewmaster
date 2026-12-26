package fantasyserver.brewmaster.getraenk;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fantasyserver.brewmaster.Config;
import fantasyserver.brewmaster.gebraeu.Aroma;
import fantasyserver.brewmaster.gebraeu.Gebraeu;
import fantasyserver.brewmaster.inhalt.Inhalt;
import fantasyserver.brewmaster.inhalt.Register;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.satisfy.brewery.core.registry.ArmorSetRegistry;
import net.satisfy.brewery.platform.PlatformHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Was beim Trinken passiert: eine Hauptwirkung nach Leitaroma, ab guter Guete eine schwache Nebenwirkung, hoechstens eine Eigenheit und der
 * Rausch. Ein neues Gebraeu loest das vorige ab.
 */
public final class Trunk
{
    private static final ResourceLocation RAUSCH = ResourceLocation.fromNamespaceAndPath("brewery", "drunk");
    /** Eigenheit aller Flaschen mit Kohlensaeure. */
    public static final String PERLAGE = "perlage";
    private static final float RAUSCHFREI = 0.5F;
    private static final float STARK = 10;
    private static final float HOCHPROZENTIG = 40;
    /** Kater durch Vorlauf: kurze Uebelkeit, kein Schaden. */
    private static final int KATER = 240;
    private static final int RAUSCH_HOECHSTENS = 5;

    private Trunk()
    {
    }

    /** Eine laufende Wirkung des letzten Gebraeus. */
    public record Rest(ResourceLocation effekt, int stufe, int dauer)
    {
        public static final Codec<Rest> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.fieldOf("effekt").forGetter(Rest::effekt),
                Codec.INT.fieldOf("stufe").forGetter(Rest::stufe),
                Codec.INT.optionalFieldOf("dauer", 0).forGetter(Rest::dauer)
        ).apply(i, Rest::new));
    }

    /** Alle Effekte eines Gebraeus ohne den Rausch, gleich fuer Trinken, Tooltip und Tests. */
    public static List<MobEffectInstance> wirkungen(final HolderLookup.Provider reg, final Gebraeu g)
    {
        final List<MobEffectInstance> l = new ArrayList<>();
        final Aroma leit = g.aromen().leit();
        final Aroma zweites = g.aromen().zweites();
        for (final Wirkung w : Register.alle(reg, Register.WIRKUNG).values())
        {
            if (!w.art().equals(g.art()))
            {
                continue;
            }
            if (w.aroma().filter(a -> a == leit).isPresent())
            {
                w.effekte().forEach(e -> effekt(l, e, Math.min(g.stufe(), e.hoechststufe()), g.dauer()));
            }
            else if (g.hatNebenwirkung() && w.aroma().filter(a -> a == zweites).isPresent())
            {
                w.effekte().forEach(e -> effekt(l, e, 0, g.dauer() / 2));
            }
            else if (w.eigenheit().isPresent() && (w.eigenheit().equals(g.eigenheit()) || g.wein().perlage().da() && w.eigenheit().get().equals(PERLAGE)))
            {
                w.effekte().forEach(e -> effekt(l, e, 0, g.dauer() / 2));
            }
        }
        return l;
    }

    private static void effekt(final List<MobEffectInstance> l, final Wirkung.Effekt e, final int stufe, final int dauer)
    {
        holder(e.effekt()).ifPresent(h -> {
            if (l.stream().noneMatch(i -> i.is(h)))
            {
                l.add(new MobEffectInstance(h, Math.max(20, Math.min(Gebraeu.HOECHSTDAUER, Math.round(dauer * e.dauer()))), stufe));
            }
        });
    }

    private static Optional<Holder.Reference<MobEffect>> holder(final ResourceLocation id)
    {
        return BuiltInRegistries.MOB_EFFECT.getHolder(ResourceKey.create(Registries.MOB_EFFECT, id));
    }

    public static void trinke(final LivingEntity wer, final Gebraeu g)
    {
        for (final Rest r : wer.getData(Inhalt.GETRUNKEN.get()))
        {
            // Nur entfernen, was vom letzten Gebraeu stammen kann. Die Restdauer zaehlt, nicht die Uhrzeit: Die laeuft weiter, waehrend der Spieler weg ist
            holder(r.effekt()).ifPresent(h -> {
                final MobEffectInstance da = wer.getEffect(h);
                if (da != null && da.getAmplifier() == r.stufe() && !da.isInfiniteDuration() && da.getDuration() <= r.dauer())
                {
                    wer.removeEffect(h);
                }
            });
        }
        final List<Rest> neu = new ArrayList<>();
        for (final MobEffectInstance e : wirkungen(wer.level().registryAccess(), g))
        {
            if (wer.addEffect(new MobEffectInstance(e)))
            {
                neu.add(new Rest(e.getEffect().unwrapKey().orElseThrow().location(), e.getAmplifier(), e.getDuration()));
            }
        }
        wer.setData(Inhalt.GETRUNKEN.get(), List.copyOf(neu));
        if (g.brand().kater())
        {
            wer.addEffect(new MobEffectInstance(MobEffects.CONFUSION, KATER));
        }
        berausche(wer, g.alkohol());
    }

    /** Wie viele Stufen Rausch ein Krug bringt. */
    public static int rausch(final float alkohol)
    {
        return alkohol < RAUSCHFREI ? 0 : alkohol < STARK ? 1 : alkohol < HOCHPROZENTIG ? 2 : 3;
    }

    /** Rausch wie bei der Brauerei von LetsDo, samt deren Einstellung und dem Braufest-Gewand. */
    private static void berausche(final LivingEntity wer, final float alkohol)
    {
        final int mehr = rausch(alkohol);
        if (mehr == 0 || !Config.RAUSCH.get() || !PlatformHelper.isDrunkennessEnabled() || !(wer instanceof Player) || ArmorSetRegistry.hasHarddrinking(wer))
        {
            return;
        }
        holder(RAUSCH).ifPresent(h -> {
            final MobEffectInstance da = wer.getEffect(h);
            final int stufe = Math.min(RAUSCH_HOECHSTENS, (da == null ? -1 : da.getAmplifier()) + mehr);
            final int max = stufe <= 1 ? 9600 : stufe == 2 ? 6000 : stufe == 3 ? 3600 : 2400;
            wer.addEffect(new MobEffectInstance(h, wer.getRandom().nextInt(1800, max), stufe));
        });
    }
}
