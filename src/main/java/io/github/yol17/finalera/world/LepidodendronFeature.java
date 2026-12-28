package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Árbol de escamas. De joven es un poste sin ramas, forrado de hojas largas; de grande las pierde, y recién al final de su vida
 * la punta se abre en dos, y cada rama en dos más. Las raíces también se abren de a dos.
 */
public class LepidodendronFeature extends TreeShape {
    public LepidodendronFeature() {
        super(ModBlocks.LEPIDODENDRON_LOG, ModBlocks.LEPIDODENDRON_WOOD, ModBlocks.LEPIDODENDRON_LEAVES);
    }

    /** Hacían bosques parejos en la turba, y raleaban en los bordes de los ríos. */
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (CaveSites.isSunken(context.level(), context.origin())) {
            return false;
        }
        BlockPos pos = context.origin();
        return (!context.level().getBiome(pos).is(ModBiomes.COAL_SWAMP) || EraTrees.mire(pos.getX(), pos.getZ()) > -0.25 || context.random().nextInt(5) == 0) && super.place(context);
    }

    @Override
    protected int height(RandomSource random) {
        return random.nextInt(3) == 0 ? 6 + random.nextInt(7) : 17 + random.nextInt(12);
    }

    @Override
    protected void grow(Plan plan, int height) {
        plan.trunk(height);
        if (height < 14) {
            // Joven: hojas en toda la mitad de arriba, más largas en la punta.
            for (int y = height / 2; y < height; y++) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    plan.leaf(plan.base.above(y).relative(side));
                }
            }
            plan.clump(plan.base.above(height), 1.7, 2.4);
            return;
        }
        double turn = plan.random.nextDouble() * Math.PI;
        // Los más viejos tienen el tronco de dos por dos.
        boolean old = height > 25;
        if (old) {
            for (int i = 1; i < 4; i++) {
                for (int y = -1; y < height - 5; y++) {
                    plan.log(plan.base.offset(i & 1, y, i >> 1), Direction.Axis.Y);
                }
            }
        }
        plan.stigmaria(turn, old ? 6 : 4);
        if (plan.random.nextInt(3) == 0) {
            plan.vine(2, height * 2 / 3, old);
        }
        int first = old ? 4 : 3;
        for (int i = 0; i < 2; i++) {
            double angle = turn + i * Math.PI;
            BlockPos fork = plan.branch(plan.base.above(height - 1), angle, first, 2);
            for (int j = -1; j <= 1; j += 2) {
                BlockPos next = plan.branch(fork, angle + j * 0.8, 2, 1);
                if (height < 22) {
                    plan.clump(next.above(), 1.7, 1.7);
                    continue;
                }
                for (int k = -1; k <= 1; k += 2) {
                    BlockPos tip = plan.branch(next, angle + j * 0.8 + k * 0.7, 2, 1);
                    plan.clump(tip.above(), 1.6, 1.6);
                }
            }
        }
    }
}
