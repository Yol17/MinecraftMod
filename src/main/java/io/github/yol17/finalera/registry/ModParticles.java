package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> TYPES = DeferredRegister.create(Registries.PARTICLE_TYPE, FinalEra.MOD_ID);
    /** Un mosquito de la nube: da vueltas alrededor de donde nació. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> GNAT = TYPES.register("gnat", () -> new SimpleParticleType(false));

    private ModParticles() {
    }
}
