package io.github.yol17.finalera.registry;

import io.github.yol17.finalera.world.SeaGardenFeature;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.world.AraucariaFeature;
import io.github.yol17.finalera.world.CarcassFeature;
import io.github.yol17.finalera.world.CheirolepisFeature;
import io.github.yol17.finalera.world.FallenLogFeature;
import io.github.yol17.finalera.world.GiantAraucariaFeature;
import io.github.yol17.finalera.world.CalamitesFeature;
import io.github.yol17.finalera.world.EraRocks;
import io.github.yol17.finalera.world.EraTrees;
import io.github.yol17.finalera.world.GinkgoFeature;
import io.github.yol17.finalera.world.LepidodendronFeature;
import io.github.yol17.finalera.world.SigillariaFeature;
import io.github.yol17.finalera.world.CordaitesFeature;
import io.github.yol17.finalera.world.HerdFeature;
import io.github.yol17.finalera.world.HollowStumpFeature;
import io.github.yol17.finalera.world.NestColonyFeature;
import io.github.yol17.finalera.world.NothofagusFeature;
import io.github.yol17.finalera.world.LagoonFeature;
import io.github.yol17.finalera.world.PalmFeature;
import io.github.yol17.finalera.world.PastSurfaceFeature;
import io.github.yol17.finalera.world.PetrifiedLogFeature;
import io.github.yol17.finalera.world.TarPitFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, FinalEra.MOD_ID);

    public static final DeferredHolder<Feature<?>, CheirolepisFeature> CHEIROLEPIS = FEATURES.register("cheirolepis", CheirolepisFeature::new);

    static {
        FEATURES.register("past_surface", PastSurfaceFeature::new);
        FEATURES.register("lagoon", LagoonFeature::new);
        FEATURES.register("cave_dressing", io.github.yol17.finalera.world.CaveDressingFeature::new);
        FEATURES.register("cave_filling", io.github.yol17.finalera.world.CaveFillingFeature::new);
        FEATURES.register("buried_bones", io.github.yol17.finalera.world.BuriedBonesFeature::new);
        FEATURES.register("cave_site_dig", () -> new io.github.yol17.finalera.world.CaveSiteFeature(io.github.yol17.finalera.world.CaveSiteFeature.Pass.DIG));
        FEATURES.register("cave_site_dress", () -> new io.github.yol17.finalera.world.CaveSiteFeature(io.github.yol17.finalera.world.CaveSiteFeature.Pass.DRESS));
        FEATURES.register("cave_site_sign", () -> new io.github.yol17.finalera.world.CaveSiteFeature(io.github.yol17.finalera.world.CaveSiteFeature.Pass.SIGN));
        FEATURES.register("hollow_stump", HollowStumpFeature::new);
        FEATURES.register("sea_garden", SeaGardenFeature::new);
        FEATURES.register("araucaria", AraucariaFeature::new);
        FEATURES.register("fallen_log", FallenLogFeature::new);
        FEATURES.register("giant_araucaria", GiantAraucariaFeature::new);
        FEATURES.register("petrified_log", PetrifiedLogFeature::new);
        FEATURES.register("lepidodendron", LepidodendronFeature::new);
        FEATURES.register("calamites", CalamitesFeature::new);
        FEATURES.register("palm", () -> new PalmFeature(ModBlocks.PALM_TRUNK, ModBlocks.PALM_CROWN));
        FEATURES.register("psaronius", () -> new PalmFeature(ModBlocks.PSARONIUS_TRUNK, ModBlocks.PSARONIUS_CROWN));
        FEATURES.register("walchia", EraTrees.Walchia::new);
        FEATURES.register("dead_lepidodendron", EraTrees.Dead::new);
        FEATURES.register("charred_tree", EraTrees.Charred::new);
        FEATURES.register("dicroidium", EraTrees.Dicroidium::new);
        FEATURES.register("podocarp", EraTrees.Podocarp::new);
        FEATURES.register("sequoia", EraTrees.Sequoia::new);
        FEATURES.register("hoodoo", EraRocks.Hoodoo::new);
        FEATURES.register("spheres", EraRocks.Spheres::new);
        FEATURES.register("basalt_columns", EraRocks.BasaltColumns::new);
        FEATURES.register("hot_spring", EraRocks.HotSpring::new);
        FEATURES.register("sigillaria", SigillariaFeature::new);
        FEATURES.register("cordaites", CordaitesFeature::new);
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
