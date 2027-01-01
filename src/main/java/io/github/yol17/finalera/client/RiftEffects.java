package io.github.yol17.finalera.client;

import io.github.yol17.finalera.block.entity.RiftTearBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Lo que se escapa por la rajadura: gotas, esporas, ruido de tormenta y un tirón suave. */
public final class RiftEffects {
    /** Devuelve cuánto se tiene que abrir. */
    public static float around(Level level, RiftTearBlockEntity tear) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return 0.3F;
        }
        Vec3 heart = tear.heart();
        Vec3 way = heart.subtract(player.position().add(0.0, player.getBbHeight() * 0.5, 0.0));
        double distance = way.length();
        if (distance < 48.0 && StormCloud.isFresh()) {
            io.github.yol17.finalera.client.fall.FallArt.prepare();
        }
        if (distance < 24.0) {
            leak(level, heart, distance);
        }
        if (distance < RiftTearBlockEntity.REACH && !player.isSpectator() && !player.isPassenger()) {
            // Agachado se aguanta en el lugar.
            if (!player.getAbilities().flying && !player.isShiftKeyDown()) {
                Vec3 push = new Vec3(way.x, 0.0, way.z).normalize().scale(RiftTearBlockEntity.pull(distance));
                player.setDeltaMovement(player.getDeltaMovement().add(push));
            }
            if (StormCloud.isFresh()) {
                TravelEffects.fall();
            }
        }
        return Mth.clamp((float) (1.0 - (distance - 4.5) / 8.0), 0.28F, 1.0F);
    }

    private static void leak(Level level, Vec3 heart, double distance) {
        RandomSource random = level.random;
        for (int i = 0; i < 2; i++) {
            Vec3 from = heart.add(0.1, random.nextDouble() * 2.6 - 1.0, (random.nextDouble() - 0.5) * 1.4);
            if (random.nextInt(6) == 0) {
                level.addParticle(ParticleTypes.FALLING_WATER, from.x + random.nextDouble() * 0.7, from.y, from.z, 0.0, 0.0, 0.0);
            }
            if (random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.SPLASH, from.x, from.y, from.z, 0.12 + random.nextDouble() * 0.15, 0.05, (random.nextDouble() - 0.5) * 0.1);
            }
        }
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, heart.x + random.nextDouble() * 4.0, heart.y + random.nextDouble() * 2.5 - 0.6, heart.z + (random.nextDouble() - 0.5) * 3.0, 0.0, 0.0, 0.0);
        }
        long time = level.getGameTime();
        if (time % 9L == 0L) {
            level.playLocalSound(heart.x, heart.y, heart.z, SoundEvents.WEATHER_RAIN, SoundSource.BLOCKS, 0.22F, 0.9F + random.nextFloat() * 0.2F, false);
        }
        if (random.nextInt(170) == 0) {
            level.playLocalSound(heart.x, heart.y, heart.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.BLOCKS, 0.35F, 0.6F + random.nextFloat() * 0.2F, false);
        }
        if (distance < 8.0 && random.nextInt(60) == 0) {
            level.playLocalSound(heart.x, heart.y, heart.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 0.8F, 0.5F, false);
        }
    }

    private RiftEffects() {
    }
}
