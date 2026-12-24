package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/** Pariente del lepidodendro: más baja y gruesa, casi sin ramas, con un penacho de hojas largas como pasto. */
public class SigillariaFeature extends TreeShape {
    public SigillariaFeature() {
        super(ModBlocks.SIGILLARIA_LOG, ModBlocks.SIGILLARIA_WOOD, ModBlocks.SIGILLARIA_LEAVES);
    }

    @Override
    protected int height(RandomSource random) {
        return 7 + random.nextInt(5);
    }

    @Override
    protected void grow(Plan plan, int height) {
        plan.trunk(height);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            plan.root(plan.base.relative(side));
            if (plan.random.nextBoolean()) {
                plan.root(plan.base.relative(side).above());
            }
        }
        plan.clump(plan.base.above(height), 2.4, 1.6);
        // Hojas que cuelgan alrededor de la punta.
        for (Direction side : Direction.Plane.HORIZONTAL) {
            plan.leaf(plan.base.above(height - 2).relative(side, 2));
            plan.leaf(plan.base.above(height - 1).relative(side, 2));
            plan.leaf(plan.base.above(height - 1).relative(side));
        }
    }
}
