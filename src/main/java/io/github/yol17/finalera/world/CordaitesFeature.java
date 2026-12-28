package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Abuelo de las coníferas, de los lugares más secos: tronco derecho y ramas con hojas anchas como cintas. */
public class CordaitesFeature extends TreeShape {
    public CordaitesFeature() {
        super(ModBlocks.CORDAITES_LOG, ModBlocks.CORDAITES_WOOD, ModBlocks.CORDAITES_LEAVES);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (CaveSites.isSunken(context.level(), context.origin())) {
            return false;
        }
        BlockPos pos = context.origin();
        if (context.level().getBiome(pos).is(ModBiomes.COAL_SWAMP) && EraTrees.mire(pos.getX(), pos.getZ()) > 0.1 && context.random().nextInt(5) > 0) {
            return false;
        }
        return EraTrees.canLiveIn(context.level(), context.origin()) && super.place(context);
    }

    @Override
    protected int height(RandomSource random) {
        return 9 + random.nextInt(6);
    }

    @Override
    protected void grow(Plan plan, int height) {
        plan.trunk(height);
        double turn = plan.random.nextDouble() * Math.PI * 2.0;
        int branches = 4 + plan.random.nextInt(3);
        for (int i = 0; i < branches; i++) {
            BlockPos from = plan.base.above(height - 1 - i * 5 / branches - plan.random.nextInt(2));
            BlockPos tip = plan.branch(from, turn + i * 2.4, 2 + plan.random.nextInt(2), 1);
            plan.clump(tip, 1.7, 1.2);
        }
        plan.clump(plan.base.above(height), 1.8, 1.8);
    }
}
