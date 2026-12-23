package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** Ginkgo de hojas amarillas, salpicado en los lugares abiertos. */
public class GinkgoFeature extends TreeShape {
    public GinkgoFeature() {
        super(ModBlocks.GINKGO_LOG, ModBlocks.GINKGO_WOOD, ModBlocks.GINKGO_LEAVES);
    }

    @Override
    protected int height(RandomSource random) {
        return 7 + random.nextInt(5);
    }

    @Override
    protected void grow(Plan plan, int height) {
        plan.trunk(height);
        double turn = plan.random.nextDouble() * Math.PI * 2.0;
        // Ramas abiertas y empinadas, con la copa más ancha al medio.
        for (int i = 0; i < 6; i++) {
            BlockPos tip = plan.branch(plan.base.above(3 + i * (height - 4) / 6), turn + i * 2.4, i < 4 ? 3 : 2, 2);
            plan.clump(tip.above(), 1.7, 1.5);
        }
        plan.clump(plan.base.above(height), 1.7, 2.0);
    }
}
