package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;

/** Palmera de las lagunas: tronco inclinado y hojas que caen. */
public class PalmFeature extends TreeShape {
    public PalmFeature() {
        super(ModBlocks.PALM_LOG, ModBlocks.PALM_LEAVES);
    }

    @Override
    protected int height(RandomSource random) {
        return 6 + random.nextInt(5);
    }

    @Override
    protected void grow(Plan plan, int height) {
        Direction lean = Direction.Plane.HORIZONTAL.getRandomDirection(plan.random);
        BlockPos pos = plan.base;
        for (int y = 0; y < height; y++) {
            plan.log(pos, Direction.Axis.Y);
            if (y == height / 2 && plan.random.nextInt(3) > 0) {
                pos = pos.relative(lean);
                plan.log(pos, Direction.Axis.Y);
            }
            pos = pos.above();
        }
        plan.leaf(pos);
        int[][] fronds = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        for (int[] frond : fronds) {
            boolean diagonal = frond[0] != 0 && frond[1] != 0;
            int length = diagonal ? 3 : 4;
            for (int i = 1; i <= length; i++) {
                int drop = i <= 1 ? 0 : i == length ? 2 : i - 2;
                plan.leaf(pos.offset(frond[0] * i, -drop, frond[1] * i));
                if (diagonal && i < length) {
                    plan.leaf(pos.offset(frond[0] * (i + 1), -drop, frond[1] * i));
                }
            }
        }
    }
}
