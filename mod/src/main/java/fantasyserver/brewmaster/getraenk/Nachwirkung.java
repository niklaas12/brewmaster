package fantasyserver.brewmaster.getraenk;

import fantasyserver.brewmaster.inhalt.Inhalt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** Eigene Effekte: fuer die Eigenheiten wilder Zutaten, fuer blumigen Met und bitteren Schnaps. */
public final class Nachwirkung
{
    private Nachwirkung()
    {
    }

    /** Chorus: alle paar Sekunden ein kurzer Sprung an einen sicheren Ort daneben. Nie beim Schleichen, Reiten oder Fallen. */
    public static class Sprunghaft extends MobEffect
    {
        private static final int TAKT = 300;
        private static final double WEITE = 8;
        private static final double HOEHE = 3;

        public Sprunghaft()
        {
            super(MobEffectCategory.NEUTRAL, 0x8E678D);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(final int dauer, final int stufe)
        {
            return dauer % TAKT == 0;
        }

        @Override
        public boolean applyEffectTick(final LivingEntity e, final int stufe)
        {
            if (!(e.level() instanceof ServerLevel level) || e.isShiftKeyDown() || e.isPassenger() || !e.onGround())
            {
                return true;
            }
            final Vec3 vorher = e.position();
            for (int i = 0; i < 8; i++)
            {
                final double x = e.getX() + (e.getRandom().nextDouble() - 0.5) * WEITE;
                final double z = e.getZ() + (e.getRandom().nextDouble() - 0.5) * WEITE;
                if (Math.abs(x - vorher.x) + Math.abs(z - vorher.z) > 1.5 && e.randomTeleport(x, e.getY() + 1, z, true))
                {
                    if (Math.abs(e.getY() - vorher.y) > HOEHE)
                    {
                        // Der Sprung sucht den naechsten Boden und kann in eine Schlucht fuehren
                        e.teleportTo(vorher.x, vorher.y, vorher.z);
                        continue;
                    }
                    level.playSound(null, vorher.x, vorher.y, vorher.z, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.6F, 1);
                    e.resetFallDistance();
                    break;
                }
            }
            return true;
        }
    }

    /** Blumiger Met: Bienen werden nicht boese ({@link #bieneZielt}), und ab und zu waechst eine Pflanze in der Naehe weiter, als waere sie bestaeubt. */
    public static class Bienenfreund extends MobEffect
    {
        private static final int TAKT = 200;
        private static final int VERSUCHE = 12;

        public Bienenfreund()
        {
            super(MobEffectCategory.BENEFICIAL, 0xF2B632);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(final int dauer, final int stufe)
        {
            return dauer % (TAKT / (1 + Math.min(1, stufe))) == 0;
        }

        @Override
        public boolean applyEffectTick(final LivingEntity e, final int stufe)
        {
            if (e.level() instanceof ServerLevel level)
            {
                for (int i = 0; i < VERSUCHE; i++)
                {
                    if (bestaeube(level, e.blockPosition().offset(e.getRandom().nextInt(9) - 4, e.getRandom().nextInt(3) - 1, e.getRandom().nextInt(9) - 4)))
                    {
                        break;
                    }
                }
            }
            return true;
        }

        /** Laesst eine Pflanze eine Stufe wachsen, wenn auch Bienen das koennten. */
        public static boolean bestaeube(final ServerLevel level, final BlockPos p)
        {
            final BlockState s = level.getBlockState(p);
            if (!s.is(BlockTags.BEE_GROWABLES) || !(s.getBlock() instanceof CropBlock || s.getBlock() instanceof StemBlock || s.getBlock() instanceof SweetBerryBushBlock))
            {
                return false;
            }
            for (final Property<?> x : s.getProperties())
            {
                if (x instanceof IntegerProperty alter && x.getName().equals("age") && s.getValue(alter) < alter.getPossibleValues().stream().mapToInt(Integer::intValue).max().orElse(0))
                {
                    level.setBlock(p, s.setValue(alter, s.getValue(alter) + 1), 2);
                    level.levelEvent(2011, p, 15);
                    return true;
                }
            }
            return false;
        }
    }

    /** Bitterer Schnaps: Gift haelt sich nicht im Koerper. */
    public static class Magenputzer extends MobEffect
    {
        private static final int TAKT = 20;

        public Magenputzer()
        {
            super(MobEffectCategory.BENEFICIAL, 0x7A8A3C);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(final int dauer, final int stufe)
        {
            return dauer % TAKT == 0;
        }

        @Override
        public boolean applyEffectTick(final LivingEntity e, final int stufe)
        {
            if (!e.level().isClientSide())
            {
                e.removeEffect(MobEffects.POISON);
            }
            return true;
        }
    }

    /** Bienen suchen sich niemanden zum Ziel, der blumigen Met getrunken hat. */
    public static void bieneZielt(final LivingChangeTargetEvent e)
    {
        if (e.getEntity() instanceof Bee && e.getNewAboutToBeSetTarget() != null && e.getNewAboutToBeSetTarget().hasEffect(Inhalt.BIENENFREUND))
        {
            e.setCanceled(true);
        }
    }

    /** Netherpfeffer: kleine Flammen aus dem Mund, nur Optik. */
    public static class Feuerzunge extends MobEffect
    {
        public Feuerzunge()
        {
            super(MobEffectCategory.NEUTRAL, 0xD9541E);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(final int dauer, final int stufe)
        {
            return dauer % 40 < 8;
        }

        @Override
        public boolean applyEffectTick(final LivingEntity e, final int stufe)
        {
            if (e.level() instanceof ServerLevel level)
            {
                final Vec3 blick = e.getLookAngle();
                final Vec3 mund = e.getEyePosition().add(blick.scale(0.5)).subtract(0, 0.15, 0);
                level.sendParticles(ParticleTypes.SMALL_FLAME, mund.x, mund.y, mund.z, 0, blick.x, blick.y, blick.z, 0.12);
            }
            return true;
        }
    }
}
