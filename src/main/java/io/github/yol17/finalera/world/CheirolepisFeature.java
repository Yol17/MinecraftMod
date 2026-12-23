package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** Conífera extinta de lugares secos: baja, de copa abierta y a veces con dos troncos. */
public class CheirolepisFeature extends TreeShape {
    public CheirolepisFeature() {
        super(ModBlocks.CHEIROLEPIS_LOG, ModBlocks.CHEIROLEPIS_WOOD, ModBlocks.CHEIROLEPIS_LEAVES);
    }

    @Override
    protected int height(RandomSource random) {
        return 4 + random.nextInt(5);
    }

    @Override
    protected void grow(Plan plan, int height) {
        plan.trunk(height);
        double turn = plan.random.nextDouble() * Math.PI * 2.0;
        int branches = 2 + plan.random.nextInt(3);
        for (int i = 0; i < branches; i++) {
            BlockPos from = plan.base.above(Math.max(2, height - 1 - plan.random.nextInt(3)));
            BlockPos tip = plan.branch(from, turn + i * Math.PI * 2.0 / branches, 2 + plan.random.nextInt(2), 2);
            plan.clump(tip.above(), 2.0, 1.4);
        }
        plan.clump(plan.base.above(height), 2.1, 1.7);
    }
}
