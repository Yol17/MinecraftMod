package io.github.yol17.finalera.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Un mosquito. Muchos juntos hacen la nube que se ve sobre el agua al atardecer. */
public class GnatParticle extends TextureSheetParticle {
    private final double midX;
    private final double midY;
    private final double midZ;
    private final float[] pace = new float[6];

    GnatParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        midX = x;
        midY = y;
        midZ = z;
        for (int i = 0; i < pace.length; i++) {
            pace[i] = i < 3 ? 0.12F + random.nextFloat() * 0.3F : random.nextFloat() * Mth.TWO_PI;
        }
        quadSize = 0.022F + random.nextFloat() * 0.014F;
        lifetime = 50 + random.nextInt(50);
        hasPhysics = false;
        alpha = 0.0F;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        alpha = Mth.clamp(Math.min(age, lifetime - age) / 8.0F, 0.0F, 0.9F);
        setPos(midX + Mth.sin(age * pace[0] + pace[3]) * 0.5, midY + Mth.sin(age * pace[1] + pace[4]) * 0.3, midZ + Mth.sin(age * pace[2] + pace[5]) * 0.5);
        if (age == 1) {
            xo = x;
            yo = y;
            zo = z;
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new GnatParticle(level, x, y, z, sprites);
        }
    }
}
