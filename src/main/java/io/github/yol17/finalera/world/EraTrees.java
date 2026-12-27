package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModBlocks;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Los árboles que definen las paradas entre el Carbonífero y el Cretácico. */
public final class EraTrees {
    /** Manchas de bosque que se quemaron hace poco. */
    static boolean burnt(int x, int z) {
        return Dunes.noise(x / 75.0 + 900.0, z / 75.0) > 0.22;
    }

    /** Los pedazos de bosque húmedo que quedaron, cada vez más chicos y más lejos uno del otro. */
    static boolean island(int x, int z) {
        return Dunes.noise(x / 95.0 - 400.0, z / 95.0 + 250.0) > 0.28;
    }

    /** Qué tan encharcado está ese lugar del pantano: alto en la turba, bajo en los bordes firmes de los ríos. */
    static double mire(int x, int z) {
        return Dunes.noise(x / 64.0 + 1300.0, z / 64.0 - 500.0) + 0.15;
    }

    /** En la época del derrumbe, si esa planta de lugares húmedos puede estar ahí. */
    static boolean canLiveIn(WorldGenLevel level, BlockPos pos) {
        return !level.getBiome(pos).is(ModBiomes.BURNT_UPLAND) || island(pos.getX(), pos.getZ()) && !burnt(pos.getX(), pos.getZ());
    }

    /** El bosque de árboles de escamas, muerto de pie. */
    public static class Dead extends TreeShape {
        public Dead() {
            super(ModBlocks.LEPIDODENDRON_LOG, ModBlocks.LEPIDODENDRON_WOOD, ModBlocks.LEPIDODENDRON_LEAVES);
        }

        @Override
        protected int height(RandomSource random) {
            return random.nextInt(4) == 0 ? 2 + random.nextInt(3) : 6 + random.nextInt(12);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            int x = context.origin().getX();
            int z = context.origin().getZ();
            return !island(x, z) && !burnt(x, z) && super.place(context);
        }

        @Override
        protected void grow(Plan plan, int height) {
            plan.trunk(height);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (plan.random.nextBoolean()) {
                    plan.root(plan.base.relative(side));
                }
            }
            if (height > 9) {
                double turn = plan.random.nextDouble() * Math.PI;
                for (int i = 0; i < 1 + plan.random.nextInt(2); i++) {
                    plan.branch(plan.base.above(height - 1), turn + i * Math.PI, 2 + plan.random.nextInt(2), 2);
                }
            }
            plan.foliage.clear();
        }
    }

    private abstract static class Alive extends TreeShape {
        Alive(Supplier<? extends Block> log, Supplier<? extends Block> wood, Supplier<? extends Block> leaves) {
            super(log, wood, leaves);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            BlockPos pos = context.origin();
            // En el valle de ceniza, solo donde hay tierra: nada crece arriba de un hongo de piedra.
            if (level.getBiome(pos).is(ModBiomes.ASH_VALLEY) && level.getBlockState(pos.below()).is(net.minecraft.tags.BlockTags.TERRACOTTA)) {
                return false;
            }
            return !(level.getBiome(pos).is(ModBiomes.BURNT_UPLAND) && burnt(pos.getX(), pos.getZ())) && super.place(context);
        }
    }

    /** De las primeras coníferas: ramas en pisos bien separados, como la araucaria de las macetas. */
    public static class Walchia extends Alive {
        public Walchia() {
            super(ModBlocks.WALCHIA_LOG, ModBlocks.WALCHIA_WOOD, ModBlocks.WALCHIA_LEAVES);
        }

        @Override
        protected int height(RandomSource random) {
            return 7 + random.nextInt(8);
        }

        @Override
        protected void grow(Plan plan, int height) {
            plan.trunk(height);
            double turn = plan.random.nextDouble() * Math.PI;
            for (int y = height - 2, length = 1; y >= 3; y -= 2, length = Math.min(4, length + 1)) {
                for (int i = 0; i < 5; i++) {
                    double angle = turn + y * 0.6 + i * Math.PI * 2.0 / 5.0;
                    BlockPos tip = plan.branch(plan.base.above(y), angle, length, 0);
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        plan.leaf(tip.relative(side));
                    }
                    plan.leaf(tip.relative(Direction.getNearest(Math.cos(angle), 0.0, Math.sin(angle))).below());
                }
            }
            plan.clump(plan.base.above(height), 1.0, 1.6);
        }
    }

    /** Lo que queda después del fuego. */
    public static class Charred extends TreeShape {
        public Charred() {
            super(ModBlocks.CHARRED_LOG, ModBlocks.CHARRED_LOG, ModBlocks.WALCHIA_LEAVES);
        }

        @Override
        protected int height(RandomSource random) {
            return 2 + random.nextInt(7);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            return burnt(context.origin().getX(), context.origin().getZ()) && super.place(context);
        }

        @Override
        protected void grow(Plan plan, int height) {
            plan.trunk(height);
            if (height > 5) {
                double angle = plan.random.nextDouble() * Math.PI * 2.0;
                BlockPos from = plan.base.above(height - 2);
                plan.log(from.offset((int) Math.round(Math.cos(angle)), 0, (int) Math.round(Math.sin(angle))), Direction.Axis.Y);
            }
            // Sin hojas: las ramas ponen algunas, y acá se quemaron.
            plan.foliage.clear();
        }
    }

    /** Helecho con semillas del sur: el tronco se abre en dos, y cada rama en dos más. */
    public static class Dicroidium extends Alive {
        public Dicroidium() {
            super(ModBlocks.DICROIDIUM_LOG, ModBlocks.DICROIDIUM_WOOD, ModBlocks.DICROIDIUM_LEAVES);
        }

        @Override
        protected int height(RandomSource random) {
            return 4 + random.nextInt(4);
        }

        @Override
        protected void grow(Plan plan, int height) {
            plan.trunk(height);
            double turn = plan.random.nextDouble() * Math.PI;
            for (int i = 0; i < 2; i++) {
                BlockPos fork = plan.branch(plan.base.above(height - 1), turn + i * Math.PI, 2, 2);
                for (int j = -1; j <= 1; j += 2) {
                    BlockPos tip = plan.branch(fork, turn + i * Math.PI + j * 0.8, 2, 1);
                    plan.clump(tip.above(), 2.1, 1.1);
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        plan.leaf(tip.relative(side, 2));
                    }
                }
            }
        }
    }

    /** Copa redonda y tupida, para aprovechar la poca luz del bosque polar. */
    public static class Podocarp extends Alive {
        public Podocarp() {
            super(ModBlocks.PODOCARP_LOG, ModBlocks.PODOCARP_WOOD, ModBlocks.PODOCARP_LEAVES);
        }

        @Override
        protected int height(RandomSource random) {
            return 8 + random.nextInt(7);
        }

        @Override
        protected void grow(Plan plan, int height) {
            plan.trunk(height);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if (plan.random.nextBoolean()) {
                    plan.root(plan.base.relative(side));
                }
            }
            double turn = plan.random.nextDouble() * Math.PI * 2.0;
            for (int i = 0; i < 5; i++) {
                BlockPos from = plan.base.above(height - 2 - i * height / 11);
                BlockPos tip = plan.branch(from, turn + i * 2.4, 2 + i % 2, 1);
                plan.clump(tip.above(), 2.3, 1.7);
            }
            plan.clump(plan.base.above(height), 2.6, 2.0);
        }
    }

    /** El gigante de la época: tronco de cuatro bloques y copa angosta en punta. */
    public static class Sequoia extends Alive {
        public Sequoia() {
            super(ModBlocks.SEQUOIA_LOG, ModBlocks.SEQUOIA_WOOD, ModBlocks.SEQUOIA_LEAVES);
        }

        @Override
        protected int height(RandomSource random) {
            return 20 + random.nextInt(14);
        }

        @Override
        protected void grow(Plan plan, int height) {
            for (int dx = 0; dx <= 1; dx++) {
                for (int dz = 0; dz <= 1; dz++) {
                    for (int y = -3; y < height - (dx + dz) * 2; y++) {
                        plan.log(plan.base.offset(dx, y, dz), Direction.Axis.Y);
                    }
                }
            }
            for (int dx = -1; dx <= 2; dx++) {
                for (int dz = -1; dz <= 2; dz++) {
                    boolean outside = dx < 0 || dx > 1 || dz < 0 || dz > 1;
                    int root = outside ? plan.random.nextInt(3) : 0;
                    for (int y = -3; y < root; y++) {
                        plan.root(plan.base.offset(dx, y, dz));
                    }
                }
            }
            int bare = height / 3;
            for (int y = height - 2, i = 0; y > bare; y -= 2, i++) {
                int length = 1 + Math.min(3, (height - y) / 5);
                for (int arm = 0; arm < 3; arm++) {
                    double angle = i * 1.1 + arm * Math.PI * 2.0 / 3.0;
                    BlockPos from = plan.base.offset(Math.cos(angle) > 0.0 ? 1 : 0, y, Math.sin(angle) > 0.0 ? 1 : 0);
                    BlockPos tip = plan.branch(from, angle, length, 0);
                    plan.clump(tip, 1.5, 1.0);
                }
            }
            plan.clump(plan.base.above(height), 1.3, 2.4);
        }
    }

    private EraTrees() {
    }
}
