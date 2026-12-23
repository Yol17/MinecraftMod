package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** Haya austral: ya había a fines del Cretácico y sigue en los bosques patagónicos. */
public class NothofagusFeature extends TreeShape {
    public NothofagusFeature() {
        super(ModBlocks.NOTHOFAGUS_LOG, ModBlocks.NOTHOFAGUS_WOOD, ModBlocks.NOTHOFAGUS_LEAVES);
    }

    @Override
    protected int height(RandomSource random) {
        return 8 + random.nextInt(7);
    }

    @Override
    protected void grow(Plan plan, int height) {
        plan.trunk(height);
        double turn = plan.random.nextDouble() * Math.PI * 2.0;
        // Pisos de follaje chatos y desparejos, cada vez más cortos hacia arriba.
        for (int y = height / 2 - 1; y < height; y += 2) {
            double reach = 1.0 - (y - height / 2.0) / height;
            for (int i = 0; i < 3; i++) {
                BlockPos tip = plan.branch(plan.base.above(y), turn + y * 1.1 + i * Math.PI * 2.0 / 3.0, Math.max(1, (int) Math.round(reach * 3.5)), 1);
                plan.clump(tip, 1.9, 0.9);
            }
        }
        plan.clump(plan.base.above(height), 1.8, 1.5);
    }
}
