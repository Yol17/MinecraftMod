package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** Araucaria: las viejas pierden las ramas de abajo y les queda una sombrilla de penachos; las jóvenes son cónicas. */
public class AraucariaFeature extends TreeShape {
    public AraucariaFeature() {
        super(ModBlocks.ARAUCARIA_LOG, ModBlocks.ARAUCARIA_LEAVES);
    }

    @Override
    protected int height(RandomSource random) {
        return random.nextInt(4) == 0 ? 6 + random.nextInt(4) : 12 + random.nextInt(11);
    }

    @Override
    protected void grow(Plan plan, int height) {
        plan.trunk(height);
        BlockPos top = plan.base.above(height);
        if (height < 11) {
            for (int y = height; y >= 2; y -= 2) {
                double reach = Math.min(3.4, 1.2 + (height - y) * 0.45);
                plan.clump(plan.base.above(y), reach, 1.0);
            }
            plan.leaf(top.above());
            return;
        }
        double turn = plan.random.nextDouble() * Math.PI;
        // Tres pisos de ramas que se curvan hacia arriba, cada una con su penacho.
        for (int tier = 0; tier < 3; tier++) {
            int branches = 5 + plan.random.nextInt(2) - tier / 2;
            int length = new int[] {3, 5, 4}[tier];
            for (int i = 0; i < branches; i++) {
                double angle = turn + tier * 0.5 + i * Math.PI * 2.0 / branches + (plan.random.nextDouble() - 0.5) * 0.3;
                BlockPos tip = plan.branch(top.below(1 + tier * 2), angle, length - plan.random.nextInt(2), 1);
                plan.clump(tip.above(), tier == 1 ? 2.3 : 1.9, 1.2);
            }
        }
        plan.clump(top, 2.2, 1.6);
        if (height > 15 && plan.random.nextInt(2) == 0) {
            BlockPos tip = plan.branch(plan.base.above(height - 8), plan.random.nextDouble() * Math.PI * 2.0, 3, 1);
            plan.clump(tip.above(), 1.8, 1.1);
        }
        if (plan.random.nextInt(4) == 0) {
            BlockPos wound = plan.base.above(1 + plan.random.nextInt(2));
            plan.level.setBlock(wound, ModBlocks.RESIN_LOG.get().defaultBlockState(), 2);
        }
    }
}
