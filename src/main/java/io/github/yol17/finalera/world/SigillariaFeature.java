package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Pariente del lepidodendro: más baja y gruesa, con la punta entera o abierta una sola vez, y un penacho de hojas largas como pasto. */
public class SigillariaFeature extends TreeShape {
    public SigillariaFeature() {
        super(ModBlocks.SIGILLARIA_LOG, ModBlocks.SIGILLARIA_WOOD, ModBlocks.SIGILLARIA_LEAVES);
    }

    /** Prefería el barro firme de los bordes de los ríos a la turba. */
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (CaveSites.isSunken(context.level(), context.origin())) {
            return false;
        }
        BlockPos pos = context.origin();
        return (!context.level().getBiome(pos).is(ModBiomes.COAL_SWAMP) || EraTrees.mire(pos.getX(), pos.getZ()) < 0.2 || context.random().nextInt(5) == 0) && super.place(context);
    }

    @Override
    protected int height(RandomSource random) {
        return 8 + random.nextInt(8);
    }

    @Override
    protected void grow(Plan plan, int height) {
        plan.trunk(height);
        double turn = plan.random.nextDouble() * Math.PI;
        plan.stigmaria(turn, 3);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (plan.random.nextBoolean()) {
                plan.root(plan.base.relative(side).above());
            }
        }
        if (plan.random.nextInt(4) == 0) {
            plan.vine(2, height - 3, false);
        }
        if (height > 11 && plan.random.nextInt(3) > 0) {
            for (int i = 0; i < 2; i++) {
                tuft(plan, plan.branch(plan.base.above(height - 2), turn + i * Math.PI, 3, 3));
            }
        } else {
            tuft(plan, plan.base.above(height - 1));
        }
    }

    /** Hojas de un metro que se doblan por su propio peso. */
    private static void tuft(Plan plan, BlockPos tip) {
        plan.clump(tip.above(), 2.2, 1.5);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            plan.leaf(tip.relative(side));
            plan.leaf(tip.relative(side, 2));
            plan.leaf(tip.relative(side, 2).below());
            if (plan.random.nextBoolean()) {
                plan.leaf(tip.relative(side, 2).below(2));
            }
        }
    }
}
