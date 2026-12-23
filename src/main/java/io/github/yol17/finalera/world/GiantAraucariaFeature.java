package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/** Araucaria centenaria: tronco de dos por dos con raíces, y la copa muy por encima del resto del bosque. */
public class GiantAraucariaFeature extends TreeShape {
    public GiantAraucariaFeature() {
        super(ModBlocks.ARAUCARIA_LOG, ModBlocks.ARAUCARIA_WOOD, ModBlocks.ARAUCARIA_LEAVES);
    }

    @Override
    protected int height(RandomSource random) {
        return 27 + random.nextInt(9);
    }

    @Override
    protected void grow(Plan plan, int height) {
        for (int dx = 0; dx <= 1; dx++) {
            for (int dz = 0; dz <= 1; dz++) {
                // En las pendientes baja hasta tocar el suelo.
                for (int y = -4; y < height; y++) {
                    plan.log(plan.base.offset(dx, y, dz), Direction.Axis.Y);
                }
            }
        }
        for (int dx = -1; dx <= 2; dx++) {
            for (int dz = -1; dz <= 2; dz++) {
                boolean outside = dx < 0 || dx > 1 || dz < 0 || dz > 1;
                boolean corner = (dx < 0 || dx > 1) && (dz < 0 || dz > 1);
                int root = outside ? plan.random.nextInt(corner ? 2 : 4) : 0;
                for (int y = -3; y < root; y++) {
                    plan.root(plan.base.offset(dx, y, dz));
                }
            }
        }
        BlockPos top = plan.base.above(height);
        double turn = plan.random.nextDouble() * Math.PI;
        for (int tier = 0; tier < 4; tier++) {
            int branches = tier == 0 ? 4 : 6;
            int length = Math.min(9, 4 + tier * 2);
            for (int i = 0; i < branches; i++) {
                double angle = turn + tier * 0.5 + i * Math.PI * 2.0 / branches + (plan.random.nextDouble() - 0.5) * 0.3;
                BlockPos from = top.offset(Math.cos(angle) > 0.0 ? 1 : 0, -1 - tier * 3, Math.sin(angle) > 0.0 ? 1 : 0);
                BlockPos tip = plan.branch(from, angle, length - plan.random.nextInt(2), 2);
                plan.clump(tip.above(), tier == 0 ? 1.8 : 2.5, 1.2);
            }
        }
        plan.clump(top, 2.4, 1.6);
    }
}
