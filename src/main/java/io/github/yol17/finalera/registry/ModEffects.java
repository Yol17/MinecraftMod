package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, FinalEra.MOD_ID);

    /** Barro en los ojos: tapa la pantalla. Se lava con agua. */
    public static final DeferredHolder<MobEffect, MobEffect> MUD_EYES = EFFECTS.register("mud_eyes", MudEyes::new);
    /** Aguantó un rayo y lo lleva encima. */
    public static final DeferredHolder<MobEffect, MobEffect> CHARGED = EFFECTS.register("charged", Charged::new);

    private static final class MudEyes extends MobEffect {
        private MudEyes() {
            super(MobEffectCategory.HARMFUL, 0x4A3828);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int left, int level) {
            return left % 5 == 0;
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int level) {
            return !entity.isInWaterRainOrBubble();
        }
    }

    private static final class Charged extends MobEffect {
        private Charged() {
            super(MobEffectCategory.BENEFICIAL, 0x8CD8FF);
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int left, int level) {
            return left % 3 == 0;
        }

        /** Se nota por las chispas y el zumbido, y se apaga de a poco. */
        @Override
        public boolean applyEffectTick(LivingEntity entity, int level) {
            if (entity.level() instanceof ServerLevel world) {
                int left = entity.getEffect(CHARGED) == null ? 0 : entity.getEffect(CHARGED).getDuration();
                world.sendParticles(ParticleTypes.ELECTRIC_SPARK, entity.getX(), entity.getY() + 1.0, entity.getZ(), left > 50 ? 7 : 3, 0.4, 0.6, 0.4, 0.08);
                if (left % 12 < 3) {
                    world.playSound(null, entity.getX(), entity.getY(), entity.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, entity.getSoundSource(), 1.0F, left > 50 ? 1.8F : 1.1F);
                }
            }
            return true;
        }
    }

    private ModEffects() {
    }
}
