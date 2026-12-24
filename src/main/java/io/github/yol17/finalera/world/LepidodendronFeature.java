package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/** Árbol de escamas: un poste altísimo y pelado que recién arriba se abre en dos y otra vez en dos. */
public class LepidodendronFeature extends TreeShape {
    public LepidodendronFeature() {
        super(ModBlocks.LEPIDODENDRON_LOG, ModBlocks.LEPIDODENDRON_WOOD, ModBlocks.LEPIDODENDRON_LEAVES);
    }

    @Override
    protected int height(RandomSource random) {
        return 11 + random.nextInt(9);
    }

    @Override
    protected void grow(Plan plan, int height) {
        plan.trunk(height);
        // Raíces cortas en cruz, como los moldes que quedan en las minas de carbón.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (plan.random.nextInt(3) > 0) {
                plan.root(plan.base.relative(side));
            }
        }
        // Los jóvenes son un solo penacho.
        if (height < 14) {
            plan.clump(plan.base.above(height), 1.7, 3.2);
            return;
        }
        double turn = plan.random.nextDouble() * Math.PI;
        for (int i = 0; i < 2; i++) {
            BlockPos fork = plan.branch(plan.base.above(height - 1), turn + i * Math.PI, 2, 2);
            for (int j = -1; j <= 1; j += 2) {
                BlockPos tip = plan.branch(fork, turn + i * Math.PI + j * 0.9, 2, 1);
                plan.clump(tip.above(), 1.6, 1.9);
            }
        }
    }
}
