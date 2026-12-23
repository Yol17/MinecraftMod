package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.world.AraucariaFeature;
import io.github.yol17.finalera.world.CarcassFeature;
import io.github.yol17.finalera.world.CheirolepisFeature;
import io.github.yol17.finalera.world.FallenLogFeature;
import io.github.yol17.finalera.world.GinkgoFeature;
import io.github.yol17.finalera.world.HerdFeature;
import io.github.yol17.finalera.world.NestColonyFeature;
import io.github.yol17.finalera.world.NothofagusFeature;
import io.github.yol17.finalera.world.LagoonFeature;
import io.github.yol17.finalera.world.PalmFeature;
import io.github.yol17.finalera.world.PastSurfaceFeature;
import io.github.yol17.finalera.world.TarPitFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, FinalEra.MOD_ID);

    static {
        FEATURES.register("past_surface", PastSurfaceFeature::new);
        FEATURES.register("lagoon", LagoonFeature::new);
        FEATURES.register("araucaria", AraucariaFeature::new);
        FEATURES.register("fallen_log", FallenLogFeature::new);
        FEATURES.register("cheirolepis", CheirolepisFeature::new);
        FEATURES.register("palm", PalmFeature::new);
        FEATURES.register("carcass", CarcassFeature::new);
        FEATURES.register("herd", HerdFeature::new);
        FEATURES.register("nothofagus", NothofagusFeature::new);
        FEATURES.register("ginkgo", GinkgoFeature::new);
        FEATURES.register("tar_pit", TarPitFeature::new);
        FEATURES.register("nest_colony", NestColonyFeature::new);
    }

    private ModFeatures() {
    }
}
