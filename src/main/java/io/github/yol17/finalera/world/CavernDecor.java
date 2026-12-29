package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.AncientFossilBlock;
import io.github.yol17.finalera.block.CurtainBlock;
import io.github.yol17.finalera.block.ColumnBlock;
import io.github.yol17.finalera.block.FormationBlock;
import io.github.yol17.finalera.block.RubbleBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Lo de adentro de las cuatro cavernas grandes: la roca de cada una y lo que crece encima. */
public final class CavernDecor {
    /** Qué fósiles tiene esa caverna y dónde está la primera parte de cada uno. */
    public static java.util.Map<BlockPos, AncientFossilBlock> fossilsIn(CaveSite site) {
        java.util.Map<BlockPos, AncientFossilBlock> found = new java.util.LinkedHashMap<>();
        slabs(site).forEach(slab -> found.put(slab.first, slab.fossil));
        return found;
    }

    // ---- La roca

    /** La piedra de esa pared, o nulo si queda la que estaba. */
    static BlockState wall(CaveSite site, int x, int y, int z, BlockState old) {
        double roll = site.roll(x, y, z, 30);
        boolean floor = site.open(x, y + 1, z);
        return switch (site.kind) {
            case LAKE -> lake(site, x, y, z, roll, floor);
            case COLUMNS -> hall(site, x, y, z, floor);
            case SKYLIGHT -> collapse(site, x, y, z, roll, floor, old);
            default -> strata(x, y, z, floor);
        };
    }

    /** Lutita negra en el fondo, para que el agua se vea oscura; arriba, piedra gris con fajas. */
    private static BlockState lake(CaveSite site, int x, int y, int z, double roll, boolean floor) {
        if (y <= CaveSite.LAKE_LEVEL) {
            boolean rich = Dunes.noise(x / 6.0 + site.shift, z / 6.0) > 0.25;
            return (roll < (rich ? 0.22 : 0.05) ? ModBlocks.SIDERITE_NODULE : ModBlocks.BLACK_SHALE).get().defaultBlockState();
        }
        boolean band = Math.floorMod((int) Math.floor(y + Dunes.noise(x / 23.0, z / 23.0 + site.shift) * 2.0), 7) < 2;
        return band ? ModBlocks.BLACK_SHALE.get().defaultBlockState() : (Dunes.noise(x / 7.0, z / 7.0 + y / 3.0) > 0.3 ? Blocks.ANDESITE : Blocks.STONE).defaultBlockState();
    }

    /** Caliza, y encima la que fue dejando el agua. */
    private static BlockState hall(CaveSite site, int x, int y, int z, boolean floor) {
        boolean pillar = site.isPillar(x, y, z);
        double flow = Dunes.noise(x / 5.0 + site.shift, z / 5.0 + y / 9.0);
        return pillar || flow > (floor ? -0.1 : 0.35) ? Blocks.DRIPSTONE_BLOCK.defaultBlockState() : flow < -0.55 ? Blocks.CALCITE.defaultBlockState() : ModBlocks.FUSULINID_LIMESTONE.get().defaultBlockState();
    }

    /** Abajo del agujero llegan la lluvia y la luz: barro y musgo. Lejos sigue siendo una cueva. */
    private static BlockState collapse(CaveSite site, int x, int y, int z, double roll, boolean floor, BlockState old) {
        double far = Math.hypot(x - site.heart.getX(), z - site.heart.getZ());
        if (floor && y < site.mouth.getY() - 1) {
            double damp = Dunes.noise(x / 5.0 + site.shift, z / 5.0) * 0.5 + roll * 0.3;
            if (far < 13.0 + damp * 6.0) {
                return (damp > 0.24 ? Blocks.MUD : damp < -0.18 && roll < 0.6 ? Blocks.STONE : Blocks.MOSS_BLOCK).defaultBlockState();
            }
        }
        if (y >= site.mouth.getY() - 3) {
            return null;
        }
        return !old.getFluidState().isEmpty() || old.getBlock() instanceof FallingBlock || old.isAir() ? ModBlocks.BLACK_SHALE.get().defaultBlockState() : null;
    }

    /**
     * De abajo hacia arriba, de lo más viejo a lo más nuevo: la caliza de un mar del Silúrico, el fango rojo de los ríos del
     * Devónico y la lutita negra del último mar del Devónico.
     */
    private static BlockState strata(int x, int y, int z, boolean floor) {
        double level = y + Dunes.noise(x / 40.0, z / 40.0) * 1.3;
        if (level < -36.0) {
            // El fondo es el mismo fondo de aquel mar, con sus conchas.
            return Dunes.noise(x / 6.0 + 30.0, z / 6.0) > (floor ? -0.25 : 0.35) ? ModBlocks.PETRIFIED_SEABED.get().defaultBlockState() : (floor ? Blocks.TUFF : Blocks.DEEPSLATE).defaultBlockState();
        }
        if (level < -29.0) {
            return Math.floorMod((int) Math.floor(level), 4) == 0 ? Blocks.TUFF.defaultBlockState() : ModBlocks.RED_MUDSTONE.get().defaultBlockState();
        }
        return Math.floorMod((int) Math.floor(level), 5) == 0 ? Blocks.DEEPSLATE.defaultBlockState() : ModBlocks.BLACK_SHALE.get().defaultBlockState();
    }

    // ---- Lo que crece

    static void dress(WorldGenLevel level, CaveSite site, BlockPos ceiling, BlockPos floor) {
        switch (site.kind) {
            case LAKE -> shore(level, site, ceiling, floor);
            case COLUMNS -> pillars(level, site, ceiling, floor);
            case SKYLIGHT -> garden(level, site, ceiling, floor);
            default -> { }
        }
    }

    private static void drip(WorldGenLevel level, CaveSite site, BlockPos ceiling, int room, double chance, int longest) {
        double roll = site.roll(ceiling.getX(), 0, ceiling.getZ(), 31);
        if (roll < chance * (0.6 + Math.max(0.0, Dunes.noise(ceiling.getX() / 6.0 + site.shift, ceiling.getZ() / 6.0)) * 1.6)) {
            CaveDressingFeature.spike(level, ceiling, true, 1 + (int) (site.roll(ceiling.getX(), 1, ceiling.getZ(), 31) * Math.max(1, Math.min(longest, room / 2))));
        }
    }

    private static void shore(WorldGenLevel level, CaveSite site, BlockPos ceiling, BlockPos floor) {
        int water = CaveSite.LAKE_LEVEL;
        drip(level, site, ceiling, ceiling.getY() - Math.max(water, floor.getY()), 0.13, 5);
        double roll = site.roll(floor.getX(), 2, floor.getZ(), 31);
        if (floor.getY() <= water) {
            boolean bed = Dunes.noise(floor.getX() / 7.0 + 50.0, floor.getZ() / 7.0 + site.shift) > 0.05;
            if (level.getBlockState(floor).is(Blocks.WATER) && CaveSiteFeature.isRock(level, floor.below(), Direction.UP) && roll < (bed ? 0.16 : 0.03)) {
                CaveSiteFeature.set(level, floor, ModBlocks.NACRE_BED.get().defaultBlockState().setValue(FormationBlock.WATERLOGGED, true));
            }
        } else if (roll < 0.07 && level.isEmptyBlock(floor)) {
            CaveDressingFeature.spike(level, floor, false, 1 + (int) (roll * 40.0));
        }
    }

    private static void pillars(WorldGenLevel level, CaveSite site, BlockPos ceiling, BlockPos floor) {
        int x = ceiling.getX();
        int z = ceiling.getZ();
        int room = ceiling.getY() - floor.getY() + 1;
        double roll = site.roll(x, 3, z, 31);
        BlockPos bed = floor.below();
        boolean solid = CaveSiteFeature.isRock(level, ceiling.above(), Direction.DOWN) && CaveSiteFeature.isRock(level, bed, Direction.UP);
        // Columnas finas, de punta a punta.
        if (solid && room > 3 && roll < site.slender) {
            for (int y = 0; y < room; y++) {
                CaveSiteFeature.set(level, floor.above(y), ModBlocks.CAVE_COLUMN.get().defaultBlockState().setValue(ColumnBlock.TOP, y == room - 1).setValue(ColumnBlock.BOTTOM, y == 0));
            }
            return;
        }
        // Cortinas: siguen una línea del techo, y caen más donde pasa más agua.
        double line = Dunes.noise(x / 11.0 + site.shift, z / 11.0);
        if (Math.abs(line) < 0.085 && room > 7 && CaveSiteFeature.isRock(level, ceiling.above(), Direction.DOWN)) {
            double alongX = Math.abs(Dunes.noise((x + 1) / 11.0 + site.shift, z / 11.0) - line);
            double alongZ = Math.abs(Dunes.noise(x / 11.0 + site.shift, (z + 1) / 11.0) - line);
            int fall = 2 + (int) Math.round((Dunes.noise(x / 5.0, z / 5.0 + site.shift) + 1.0) * Math.min(3.0, room / 5.0));
            for (int y = 0; y < fall && level.isEmptyBlock(ceiling.below(y)); y++) {
                CaveSiteFeature.set(level, ceiling.below(y), ModBlocks.STONE_CURTAIN.get().defaultBlockState().setValue(CurtainBlock.AXIS, alongX > alongZ ? Direction.Axis.Z : Direction.Axis.X).setValue(CurtainBlock.HEM, y == fall - 1));
            }
        } else {
            drip(level, site, ceiling, room, 0.22, 7);
        }
        if (!level.isEmptyBlock(floor) || !CaveSiteFeature.isRock(level, bed, Direction.UP)) {
            return;
        }
        // Charcos con perlas, hundidos en el piso y cerrados por los cuatro lados.
        boolean closed = CaveSiteFeature.isBasinCell(site, x, z) && !site.open(x, bed.getY() - 1, z);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            closed = closed && !site.open(x + side.getStepX(), bed.getY(), z + side.getStepZ());
        }
        double lone = site.roll(x, 4, z, 31);
        if (closed) {
            CaveSiteFeature.set(level, bed.below(), Blocks.DRIPSTONE_BLOCK.defaultBlockState());
            CaveSiteFeature.set(level, bed, lone < 0.4 ? ModBlocks.CAVE_PEARLS.get().defaultBlockState().setValue(FormationBlock.WATERLOGGED, true) : Blocks.WATER.defaultBlockState());
        } else if (lone < 0.09) {
            CaveDressingFeature.spike(level, floor, false, 1 + (int) (lone * 45.0));
        }
    }

    private static void garden(WorldGenLevel level, CaveSite site, BlockPos ceiling, BlockPos floor) {
        int x = floor.getX();
        int z = floor.getZ();
        double far = Math.hypot(x - site.heart.getX(), z - site.heart.getZ());
        double roll = site.roll(x, 5, z, 31);
        if (far > 11.0 && floor.getY() < site.mouth.getY() - 4) {
            drip(level, site, ceiling, ceiling.getY() - floor.getY(), 0.08, 3);
        }
        if (floor.getY() >= site.mouth.getY() - 2) {
            return;
        }
        BlockState ground = level.getBlockState(floor.below());
        if (level.getBlockState(floor).is(ModBlocks.LOOSE_ROCKS.get()) || !level.isEmptyBlock(floor)) {
            return;
        }
        if (ground.is(BlockTags.DIRT)) {
            // Los helechos se amontonan donde da la luz y ralean hacia lo oscuro.
            double thick = 0.62 - far * 0.028;
            if (roll < thick) {
                BlockState plant = roll < thick * 0.16 ? ModBlocks.TREE_FERN.get().defaultBlockState() : roll < thick * 0.28 ? ModBlocks.SPHENOPHYLLUM.get().defaultBlockState() : Blocks.FERN.defaultBlockState();
                if (plant.canSurvive(level, floor)) {
                    CaveSiteFeature.set(level, floor, plant);
                }
            }
        } else if (roll < 0.10 && site.trail(x, z) == Integer.MIN_VALUE && CaveSiteFeature.isRock(level, floor.below(), Direction.UP)) {
            CaveSiteFeature.set(level, floor, ModBlocks.LOOSE_ROCKS.get().defaultBlockState().setValue(RubbleBlock.ROCK, RubbleBlock.Rock.STONE));
        }
    }

    // ---- Los fósiles del mar petrificado

    /** Una losa en la pared: la primera parte y para dónde mira. */
    record Slab(AncientFossilBlock fossil, BlockPos first, Direction facing) {
    }

    /** Las mismas para cualquier chunk que pregunte, porque salen solo de las cuentas de la cueva. */
    static List<Slab> slabs(CaveSite site) {
        List<Slab> found = new ArrayList<>();
        // El más raro primero: hay uno solo, y en una de cada tres cavernas.
        List<AncientFossilBlock> wanted = new ArrayList<>();
        if (site.roll(0, 0, 0, 40) < 0.34) {
            wanted.add(ModBlocks.AMERICASPIS_FOSSIL.get());
        }
        wanted.addAll(List.of(ModBlocks.DUNKLEOSTEUS_FOSSIL.get(), ModBlocks.HYNERPETON_FOSSIL.get(), ModBlocks.EURYPTERUS_FOSSIL.get(), ModBlocks.BOTHRIOLEPIS_FOSSIL.get(), ModBlocks.EURYPTERUS_FOSSIL.get(),
                ModBlocks.BOTHRIOLEPIS_FOSSIL.get(), ModBlocks.EURYPTERUS_FOSSIL.get(), ModBlocks.BOTHRIOLEPIS_FOSSIL.get(), ModBlocks.DUNKLEOSTEUS_FOSSIL.get(), ModBlocks.EURYPTERUS_FOSSIL.get()));
        for (int i = 0; i < wanted.size(); i++) {
            for (int attempt = 0; attempt < 40; attempt++) {
                Slab slab = slab(site, wanted.get(i), i, attempt);
                if (slab != null && found.stream().noneMatch(other -> other.first.closerThan(slab.first, 8.0))) {
                    found.add(slab);
                    break;
                }
            }
        }
        return found;
    }

    private static Slab slab(CaveSite site, AncientFossilBlock fossil, int number, int attempt) {
        // Cada uno en la capa de su época.
        int low = fossil == ModBlocks.DUNKLEOSTEUS_FOSSIL.get() ? -28 : fossil == ModBlocks.BOTHRIOLEPIS_FOSSIL.get() || fossil == ModBlocks.HYNERPETON_FOSSIL.get() ? -34 : -39;
        int spread = fossil.height > 1 && low == -39 ? 1 : 3;
        int y = low + (int) (site.roll(number, attempt, 1, 41) * spread);
        Direction way = Direction.from2DDataValue((int) (site.roll(number, attempt, 2, 41) * 4.0));
        // El más raro, siempre en la punta de una galería.
        int tips = site.nodes.size();
        int halls = site.halls.size();
        int place = (int) (site.roll(number, attempt, 3, 41) * (fossil.parts() == 1 ? tips : tips + halls * 2 + 5));
        boolean arm = place < tips;
        BlockPos from = arm ? site.nodes.get(place) : place < tips + halls * 2 ? site.halls.get((place - tips) / 2) : site.heart;
        int side = (int) ((site.roll(number, attempt, 4, 41) - 0.5) * (arm ? 8.0 : 38.0));
        BlockPos start = from.atY(y).relative(way.getClockWise(), side);
        Direction facing = way.getOpposite();
        int nearest = 99;
        int farthest = 0;
        for (int part = 0; part < fossil.parts(); part++) {
            BlockPos cell = fossil.cell(start, facing, part);
            if (!site.open(cell.getX(), cell.getY(), cell.getZ())) {
                return null;
            }
            int far = 0;
            while (far < 44 && site.open(cell.getX() + way.getStepX() * far, cell.getY(), cell.getZ() + way.getStepZ() * far)) {
                far++;
            }
            nearest = Math.min(nearest, far);
            farthest = Math.max(farthest, far);
        }
        // La pared tiene que ser bastante pareja, y sin otra galería justo atrás.
        if (farthest > 40 || farthest - nearest > 4 || nearest < 3) {
            return null;
        }
        int plane = (nearest + farthest) / 2;
        return new Slab(fossil, start.relative(way, plane), facing);
    }

    static void fossils(WorldGenLevel level, CaveSite site, int startX, int startZ) {
        for (Slab slab : slabs(site)) {
            Direction back = slab.facing.getOpposite();
            Direction right = slab.facing.getCounterClockWise();
            for (int across = -1; across <= slab.fossil.width; across++) {
                for (int up = -1; up <= slab.fossil.height; up++) {
                    boolean inside = across >= 0 && across < slab.fossil.width && up >= 0 && up < slab.fossil.height;
                    BlockPos cell = slab.first.relative(right, across).above(up);
                    // Adelante queda libre, y atrás y alrededor, roca.
                    for (int deep = -3; deep <= 3; deep++) {
                        BlockPos pos = cell.relative(back, deep);
                        if (pos.getX() < startX || pos.getX() > startX + 15 || pos.getZ() < startZ || pos.getZ() > startZ + 15) {
                            continue;
                        }
                        if (deep == 0 && inside) {
                            CaveSiteFeature.set(level, pos, slab.fossil.defaultBlockState().setValue(AncientFossilBlock.FACING, slab.facing).setValue(AncientFossilBlock.PART, up * slab.fossil.width + across));
                        } else if (deep < 0 && inside) {
                            CaveSiteFeature.set(level, pos, Blocks.AIR.defaultBlockState());
                        } else if (deep >= 0 && site.open(pos.getX(), pos.getY(), pos.getZ())) {
                            CaveSiteFeature.set(level, pos, strata(pos.getX(), pos.getY(), pos.getZ(), false));
                        }
                    }
                }
            }
        }
    }

    private CavernDecor() {
    }
}
