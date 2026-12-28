package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.FormationBlock;
import io.github.yol17.finalera.block.RootBlock;
import io.github.yol17.finalera.block.RubbleBlock;
import io.github.yol17.finalera.block.TrackBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModTags;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

/**
 * Lo común de las cuevas del Carbonífero, en cualquier roca y hasta el fondo. En vez de probar lugares al azar, junta los huecos
 * de cada chunk en pedazos de unos ocho bloques y a cada uno le pone varias cosas distintas: así ninguna cueva queda pelada.
 * Los cristales y las demás rarezas siguen a cargo de {@link CaveDressingFeature}.
 */
public class CaveFillingFeature extends Feature<NoneFeatureConfiguration> {
    /** Lo que tardó en total y en cuántos chunks: lo mira la prueba de rendimiento. */
    public static final AtomicLong NANOS = new AtomicLong();
    public static final AtomicLong CHUNKS = new AtomicLong();
    /** Alto de cada pedazo, para que una cueva muy alta tenga cosas arriba y abajo. */
    private static final int BAND = 12;

    /** Un tramo hueco de una columna, de piso a techo. */
    private record Run(int x, int z, int low, int high, boolean wet) {
        int room() {
            return high - low + 1;
        }

        BlockPos floor() {
            return new BlockPos(x, low, z);
        }

        BlockPos roof() {
            return new BlockPos(x, high, z);
        }
    }

    private enum Thing { RUBBLE, MUD, SEEP, RUST, ROOTS, BOULDERS, RIPPLES, LOG, ROOTED, FERNS, VEIN }

    public CaveFillingFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        long start = System.nanoTime();
        boolean any = new Filling(context.level(), context.random(), context.origin().getX() & ~15, context.origin().getZ() & ~15).fill();
        NANOS.addAndGet(System.nanoTime() - start);
        CHUNKS.incrementAndGet();
        return any;
    }

    private static final class Filling {
        private final WorldGenLevel level;
        private final RandomSource random;
        private final int startX;
        private final int startZ;
        private final int[] ground = new int[256];
        private final boolean range;
        private final Holder<Biome> biome;
        private boolean veined;

        Filling(WorldGenLevel level, RandomSource random, int startX, int startZ) {
            this.level = level;
            this.random = random;
            this.startX = startX;
            this.startZ = startZ;
            biome = level.getBiome(new BlockPos(startX + 8, 64, startZ + 8));
            range = ModBiomes.isRange(biome);
        }

        boolean fill() {
            List<List<Run>> corners = scan();
            boolean any = false;
            List<Run> all = new ArrayList<>();
            for (List<Run> corner : corners) {
                all.addAll(corner);
                for (List<Run> group : split(corner)) {
                    any |= furnish(group);
                }
            }
            if (!all.isEmpty()) {
                rarities(all);
            }
            return any;
        }

        private static boolean isOpen(BlockState state) {
            return state.isAir() || state.is(Blocks.WATER);
        }

        /** Los huecos de cada cuarto del chunk. Las secciones macizas se saltean enteras, y son casi todas. */
        private List<List<Run>> scan() {
            List<List<Run>> corners = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
            ChunkAccess chunk = level.getChunk(startX >> 4, startZ >> 4);
            boolean[] hollow = new boolean[chunk.getSectionsCount()];
            for (int i = 0; i < hollow.length; i++) {
                LevelChunkSection section = chunk.getSection(i);
                hollow[i] = section.hasOnlyAir() || section.maybeHas(Filling::isOpen);
            }
            int bottom = level.getMinBuildHeight() + 2;
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    int top = CaveRoof.ground(level, startX + dx, startZ + dz) - 4;
                    ground[dx * 16 + dz] = top + 4;
                    int high = Integer.MIN_VALUE;
                    for (int y = top; y >= bottom; y--) {
                        int index = chunk.getSectionIndex(y);
                        if (!hollow[index] && high == Integer.MIN_VALUE) {
                            y = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(index));
                            continue;
                        }
                        boolean open = isOpen(chunk.getSection(index).getBlockState(dx, y & 15, dz));
                        if (open && high == Integer.MIN_VALUE) {
                            high = y;
                        } else if (!open && high != Integer.MIN_VALUE) {
                            // Un hueco cortado por el límite de arriba no tiene techo a la vista: no es del todo cueva.
                            if (high < top && high > y + 1) {
                                boolean wet = !chunk.getSection(chunk.getSectionIndex(y + 1)).getBlockState(dx, y + 1 & 15, dz).isAir();
                                corners.get(dx / 8 * 2 + dz / 8).add(new Run(startX + dx, startZ + dz, y + 1, high, wet));
                            }
                            high = Integer.MIN_VALUE;
                        }
                    }
                }
            }
            return corners;
        }

        /** Separa por cueva: dos columnas van juntas si se tocan y sus huecos se superponen. */
        private List<List<Run>> split(List<Run> runs) {
            List<List<Run>> groups = new ArrayList<>();
            boolean[] taken = new boolean[runs.size()];
            for (int i = 0; i < runs.size(); i++) {
                if (taken[i]) {
                    continue;
                }
                taken[i] = true;
                List<Run> cave = new ArrayList<>(List.of(runs.get(i)));
                for (int next = 0; next < cave.size(); next++) {
                    Run here = cave.get(next);
                    for (int j = i + 1; j < runs.size(); j++) {
                        Run other = runs.get(j);
                        if (!taken[j] && Math.abs(other.x - here.x) + Math.abs(other.z - here.z) == 1 && other.low <= here.high && here.low <= other.high) {
                            taken[j] = true;
                            cave.add(other);
                        }
                    }
                }
                java.util.TreeMap<Integer, List<Run>> bands = new java.util.TreeMap<>();
                cave.forEach(run -> bands.computeIfAbsent(Math.floorDiv(run.low, BAND), key -> new ArrayList<>()).add(run));
                groups.addAll(bands.values());
            }
            return groups;
        }

        private boolean furnish(List<Run> group) {
            int wanted = group.size() >= 20 ? 5 : group.size() >= 6 ? 4 : group.size() >= 2 ? 3 : 1;
            veined = random.nextInt(range ? 3 : 7) == 0;
            List<Thing> things = new ArrayList<>(EnumSet.allOf(Thing.class));
            Util.shuffle(things, random);
            // Lo propio de cada roca primero; lo que va en cualquiera completa.
            things.sort(java.util.Comparator.comparingInt(thing -> thing.ordinal() >= Thing.ROOTS.ordinal() ? 0 : 1));
            int placed = 0;
            int special = 0;
            for (Thing thing : things) {
                boolean own = thing.ordinal() >= Thing.ROOTS.ordinal();
                if (placed >= wanted || own && special >= 2) {
                    continue;
                }
                for (int tries = 0; tries < 7; tries++) {
                    if (put(thing, group, group.get(random.nextInt(group.size())))) {
                        placed++;
                        special += own ? 1 : 0;
                        break;
                    }
                }
            }
            return placed > 0;
        }

        private boolean put(Thing thing, List<Run> group, Run run) {
            return switch (thing) {
                case RUBBLE -> rubble(group, run);
                case MUD -> mud(group, run);
                case SEEP -> seep(group, run);
                case RUST -> rust(run);
                case ROOTS -> roots(group, run);
                case BOULDERS -> boulders(group, run);
                case RIPPLES -> floors(group, run, Blocks.SANDSTONE, ModBlocks.RIPPLED_SANDSTONE.get(), 3.6);
                case LOG -> log(run);
                case ROOTED -> exposed(run, Blocks.CLAY, ModBlocks.ROOTED_CLAY.get(), 3, 0.7F);
                case FERNS -> exposed(run, ModBlocks.BLACK_SHALE.get(), ModBlocks.FERN_SHALE.get(), 2, 0.22F);
                case VEIN -> vein(run);
            };
        }

        private boolean isMine(BlockPos pos) {
            return pos.getX() >= startX && pos.getX() < startX + 16 && pos.getZ() >= startZ && pos.getZ() < startZ + 16;
        }

        /** Roca del lugar que se puede cambiar sin sacar nada valioso. */
        private static boolean isPlain(BlockState state) {
            return state.is(ModTags.NATURAL_GROUND) && !state.is(net.neoforged.neoforge.common.Tags.Blocks.ORES) && !state.is(ModTags.FORMATIONS) && !state.is(ModBlocks.CRACKED_ROCK.get()) && !state.is(ModBlocks.ROASTED_SIDERITE_NODULE.get()) && !state.is(ModBlocks.SCORCHED_GROUND.get()) && !state.is(ModBlocks.SIDERITE_NODULE.get())
                    && !state.is(ModBlocks.FOSSIL_NODULE.get()) && !state.is(ModBlocks.ANTHRACITE_ORE.get()) && !state.is(ModBlocks.PYRITE_ORE.get());
        }

        private boolean isFree(BlockPos pos) {
            return isOpen(level.getBlockState(pos));
        }

        private void set(BlockPos pos, BlockState state) {
            level.setBlock(pos, state, 2);
        }

        private static double apart(Run a, Run b) {
            return Math.hypot(a.x - b.x, a.z - b.z);
        }

        private static RubbleBlock.Rock rockOf(BlockState state) {
            Block block = state.getBlock();
            return block == ModBlocks.BLACK_SHALE.get() || block == ModBlocks.FERN_SHALE.get() || block == ModBlocks.SIDERITE_NODULE.get() ? RubbleBlock.Rock.SHALE
                    : block == Blocks.SANDSTONE || block == ModBlocks.RIPPLED_SANDSTONE.get() || block == ModBlocks.CAST_LOG.get() ? RubbleBlock.Rock.SANDSTONE
                    : block == ModBlocks.FUSULINID_LIMESTONE.get() ? RubbleBlock.Rock.LIMESTONE : block == ModBlocks.CLINKER.get() ? RubbleBlock.Rock.CLINKER
                    : block == Blocks.GRANITE ? RubbleBlock.Rock.GRANITE : block == Blocks.ANDESITE ? RubbleBlock.Rock.ANDESITE : block == Blocks.TUFF ? RubbleBlock.Rock.TUFF
                    : block == Blocks.CALCITE ? RubbleBlock.Rock.CALCITE : block == Blocks.DEEPSLATE ? RubbleBlock.Rock.DEEPSLATE : RubbleBlock.Rock.STONE;
        }

        /** Piedras sueltas, de la roca del techo: de ahí cayeron. En la lutita son lajas. */
        private boolean rubble(List<Run> group, Run run) {
            RubbleBlock.Rock rock = rockOf(level.getBlockState(run.roof().above()));
            int done = 0;
            int most = 2 + random.nextInt(4);
            for (Run other : group) {
                if (done < most && (other == run || apart(other, run) < 3.5 && random.nextInt(3) == 0) && isFree(other.floor()) && level.getBlockState(other.floor().below()).isFaceSturdy(level, other.floor().below(), Direction.UP)) {
                    set(other.floor(), ModBlocks.LOOSE_ROCKS.get().defaultBlockState().setValue(RubbleBlock.ROCK, rock).setValue(RubbleBlock.WATERLOGGED, other.wet));
                    done++;
                }
            }
            return done > 0;
        }

        private boolean mud(List<Run> group, Run run) {
            return floors(group, run, null, Blocks.MUD, 1.3 + random.nextDouble() * 1.4);
        }

        /** Cambia el piso en una mancha redondeada. {@code from} nulo: cualquier roca común. */
        private boolean floors(List<Run> group, Run run, Block from, Block to, double reach) {
            int done = 0;
            for (Run other : group) {
                BlockPos bed = other.floor().below();
                BlockState old = level.getBlockState(bed);
                if (apart(other, run) <= reach + random.nextDouble() * 0.6 && Math.abs(other.low - run.low) < 4 && (from == null ? isPlain(old) && !old.is(to) : old.is(from))) {
                    set(bed, to.defaultBlockState());
                    done++;
                }
            }
            return done > 0;
        }

        private boolean seep(List<Run> group, Run run) {
            int done = 0;
            for (Run other : group) {
                boolean here = other == run || apart(other, run) < 4.0 && random.nextInt(14) == 0;
                BlockPos roof = other.roof();
                if (here && done < 3 && other.room() > 1 && level.isEmptyBlock(roof) && level.getBlockState(roof.above()).isFaceSturdy(level, roof.above(), Direction.DOWN)) {
                    set(roof, ModBlocks.SEEP.get().defaultBlockState().setValue(FormationBlock.FACING, Direction.DOWN));
                    done++;
                }
            }
            return done > 0;
        }

        /** Chorreaduras de óxido: donde el agua sale cargada de hierro, en paredes, piso o techo. */
        private boolean rust(Run run) {
            int done = 0;
            int middle = run.low + random.nextInt(Math.min(4, run.room()));
            for (int i = 0; i < 26 && done < 5; i++) {
                BlockPos pos = new BlockPos(run.x + random.nextInt(5) - 2, middle + random.nextInt(4) - 1, run.z + random.nextInt(5) - 2);
                Direction facing = Direction.getRandom(random);
                BlockPos rock = pos.relative(facing.getOpposite());
                if (isMine(pos) && isFree(pos) && level.getBlockState(rock).is(ModTags.NATURAL_GROUND) && level.getBlockState(rock).isFaceSturdy(level, rock, facing)) {
                    set(pos, ModBlocks.RUST_STAIN.get().defaultBlockState().setValue(FormationBlock.FACING, facing).setValue(FormationBlock.WATERLOGGED, !level.isEmptyBlock(pos)));
                    done++;
                }
            }
            return done > 0;
        }

        /** Las raíces de los árboles escama llegan hasta acá: solo cerca de la superficie y donde arriba hay bosque. */
        private boolean roots(List<Run> group, Run run) {
            if (range || biome.is(ModBiomes.CRINOID_SEA) || biome.is(ModBiomes.COAL_LAGOON)) {
                return false;
            }
            int done = 0;
            for (Run other : group) {
                int depth = ground[(other.x - startX) * 16 + other.z - startZ] - other.high;
                BlockPos roof = other.roof();
                if (depth > 18 || done >= 6 || other != run && (apart(other, run) > 4.0 || random.nextInt(4) != 0) || !level.isEmptyBlock(roof)
                        || !level.getBlockState(roof.above()).isFaceSturdy(level, roof.above(), Direction.DOWN)) {
                    continue;
                }
                int length = Math.min(other.room(), 1 + random.nextInt(4));
                for (int i = 0; i < length && level.isEmptyBlock(roof.below(i)); i++) {
                    boolean tip = i == length - 1 || !level.isEmptyBlock(roof.below(i + 1));
                    set(roof.below(i), ModBlocks.STIGMARIA_ROOT.get().defaultBlockState().setValue(RootBlock.TIP, tip));
                }
                done++;
            }
            return done > 0;
        }

        /** Un derrumbe viejo contra la pared. Solo donde sobra lugar, para no cortar el paso. */
        private boolean boulders(List<Run> group, Run run) {
            if (group.size() < 24 || run.room() < 5 || random.nextInt(range ? 2 : 4) != 0) {
                return false;
            }
            Direction wall = null;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos beside = run.floor().relative(side);
                if (isMine(beside) && !isFree(beside) && isFree(run.floor().relative(side.getOpposite(), 3)) && isFree(run.floor().relative(side.getOpposite(), 3).above())) {
                    wall = side;
                }
            }
            BlockState rock = level.getBlockState(run.roof().above());
            if (wall == null || !isPlain(rock) || rock.getBlock() instanceof net.minecraft.world.level.block.FallingBlock) {
                return false;
            }
            int done = 0;
            for (Run other : group) {
                double from = Math.hypot(other.x - run.x, other.z - run.z) + random.nextDouble() * 0.7;
                int tall = from < 0.8 ? 2 : from < 1.9 ? 1 : 0;
                if (Math.abs(other.low - run.low) > 1 || other.room() < tall + 3) {
                    continue;
                }
                for (int i = 0; i < tall && isFree(other.floor().above(i)); i++) {
                    set(other.floor().above(i), rock);
                    done++;
                }
                if (tall == 0 && from < 3.6 && random.nextBoolean() && isFree(other.floor()) && level.getBlockState(other.floor().below()).isFaceSturdy(level, other.floor().below(), Direction.UP)) {
                    set(other.floor(), ModBlocks.LOOSE_ROCKS.get().defaultBlockState().setValue(RubbleBlock.ROCK, rockOf(rock)).setValue(RubbleBlock.WATERLOGGED, other.wet));
                }
            }
            return done > 2;
        }

        /** Un tronco acostado en la arenisca del río, vuelto piedra. Queda a ras del piso o asomando de la pared. */
        private boolean log(Run run) {
            BlockPos bed = run.floor().below();
            if (!level.getBlockState(bed).is(Blocks.SANDSTONE) && !level.getBlockState(bed).is(ModBlocks.RIPPLED_SANDSTONE.get())) {
                return false;
            }
            Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int done = 0;
            for (int i = 0; i < 4 + random.nextInt(3); i++) {
                BlockPos pos = bed.relative(way, i);
                if (!isMine(pos) || !isPlain(level.getBlockState(pos)) && !level.getBlockState(pos).is(ModBlocks.RIPPLED_SANDSTONE.get())) {
                    break;
                }
                set(pos, ModBlocks.CAST_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, way.getAxis()));
                done++;
            }
            return done > 0;
        }

        private boolean touchesAir(BlockPos pos) {
            for (Direction side : Direction.values()) {
                if (isOpen(level.getBlockState(pos.relative(side)))) {
                    return true;
                }
            }
            return false;
        }

        /** Cambia la roca que asoma alrededor, en piso, paredes y techo. */
        private boolean exposed(Run run, Block from, Block to, int reach, float chance) {
            int done = 0;
            int most = 9;
            int middle = random.nextBoolean() ? run.low : run.high;
            for (BlockPos pos : BlockPos.betweenClosed(run.x - reach, middle - 2, run.z - reach, run.x + reach, middle + 2, run.z + reach)) {
                if (done < most && isMine(pos) && level.getBlockState(pos).is(from) && random.nextFloat() < chance && touchesAir(pos)) {
                    set(pos.immutable(), to.defaultBlockState());
                    done++;
                }
            }
            return done > 0;
        }

        /** Una veta de cuarzo blanco: un plano que corta la roca en cualquier dirección, así cruza paredes, techo y piso. */
        private boolean vein(Run run) {
            if (!veined || !range && run.low > 12) {
                return false;
            }
            // Una por pedazo y no en todos: si cruzan muchas, deja de verse la veta.
            veined = false;
            double turn = random.nextDouble() * Math.PI;
            double lean = (random.nextDouble() - 0.5) * 1.6;
            double nx = Math.cos(turn) * Math.cos(lean);
            double ny = Math.sin(lean);
            double nz = Math.sin(turn) * Math.cos(lean);
            int middle = (run.low + Math.min(run.high, run.low + 5)) / 2;
            int done = 0;
            for (BlockPos pos : BlockPos.betweenClosed(Math.max(startX, run.x - 7), middle - 6, Math.max(startZ, run.z - 7), Math.min(startX + 15, run.x + 7), middle + 6, Math.min(startZ + 15, run.z + 7))) {
                double off = (pos.getX() - run.x) * nx + (pos.getY() - middle) * ny + (pos.getZ() - run.z) * nz;
                if (Math.abs(off + Dunes.noise(pos.getX() / 5.0, pos.getZ() / 5.0 + pos.getY() / 5.0) * 0.8) < 0.5 && isMine(pos) && isPlain(level.getBlockState(pos)) && touchesAir(pos)) {
                    set(pos.immutable(), ModBlocks.MILKY_QUARTZ.get().defaultBlockState());
                    done++;
                }
            }
            return done > 2;
        }

        // ---- Lo que hay que descubrir

        private void rarities(List<Run> all) {
            if (!range && random.nextInt(6) == 0) {
                for (int i = 0; i < 30 && !trunk(all.get(random.nextInt(all.size()))); i++) {
                }
            }
            if (!range && random.nextInt(5) == 0) {
                for (int i = 0; i < 40 && !tracks(all.get(random.nextInt(all.size()))); i++) {
                }
            }
            for (int i = 0; i < 3; i++) {
                crack(all.get(random.nextInt(all.size())), random.nextInt(4) == 0);
            }
            if (random.nextInt(8) == 0) {
                for (int i = 0; i < 20 && !creature(all.get(random.nextInt(all.size()))); i++) {
                }
            }
            if (random.nextInt(6) == 0 && !range) {
                Run run = all.get(random.nextInt(all.size()));
                if (level.isEmptyBlock(run.floor()) && level.getBlockState(run.floor().below()).isFaceSturdy(level, run.floor().below(), Direction.UP)) {
                    set(run.floor(), ModBlocks.EXUVIA.get().defaultBlockState());
                }
            }
        }

        /** La pared de al lado: hacia dónde queda, o nulo. */
        private Direction wallOf(Run run, int y, int deep) {
            for (Direction side : Direction.Plane.HORIZONTAL.shuffledCopy(random)) {
                boolean solid = true;
                for (int i = 1; i <= deep; i++) {
                    BlockPos pos = new BlockPos(run.x, y, run.z).relative(side, i);
                    solid &= isMine(pos) && level.getBlockState(pos).is(ModTags.NATURAL_GROUND);
                }
                if (solid) {
                    return side;
                }
            }
            return null;
        }

        /** Un tronco que quedó parado cuando lo tapó la arena, como los de Joggins: hueco, y a veces con lo que cayó adentro. */
        private boolean trunk(Run run) {
            if (run.low < 24 || run.room() < 3 || run.wet) {
                return false;
            }
            Direction side = wallOf(run, run.low, 4);
            if (side == null) {
                return false;
            }
            BlockPos core = run.floor().relative(side, 2);
            int tall = 4 + random.nextInt(3);
            for (BlockPos pos : BlockPos.betweenClosed(core.offset(-1, -1, -1), core.offset(1, tall, 1))) {
                if (!isMine(pos) || pos.getY() <= run.low + 1 && !level.getBlockState(pos).is(ModTags.NATURAL_GROUND)) {
                    return false;
                }
            }
            BlockState bark = ModBlocks.CAST_LOG.get().defaultBlockState();
            for (BlockPos pos : BlockPos.betweenClosed(core.offset(-1, 0, -1), core.offset(1, tall, 1))) {
                if (pos.getX() == core.getX() && pos.getZ() == core.getZ()) {
                    set(pos.immutable(), (pos.getY() < core.getY() + tall ? Blocks.AIR : Blocks.SANDSTONE).defaultBlockState());
                } else {
                    set(pos.immutable(), bark);
                }
            }
            // La corteza se rompió del lado de la cueva: por ahí se mira adentro.
            BlockPos window = core.relative(side.getOpposite());
            set(window.above(), Blocks.AIR.defaultBlockState());
            if (random.nextBoolean()) {
                set(window.above(2), Blocks.AIR.defaultBlockState());
            }
            if (random.nextInt(5) < 2) {
                set(core, ModBlocks.FOSSIL_NODULE.get().defaultBlockState());
            } else {
                set(core, ModBlocks.LOOSE_ROCKS.get().defaultBlockState().setValue(RubbleBlock.ROCK, RubbleBlock.Rock.SANDSTONE));
            }
            return true;
        }

        /** Un rastro que cruza el techo. En las minas de carbón aparecen así, en la capa que tapó el barro. */
        private boolean tracks(Run run) {
            Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            int length = 4 + random.nextInt(4);
            for (int i = 0; i < length; i++) {
                BlockPos pos = run.roof().relative(way, i);
                BlockState above = level.getBlockState(pos.above());
                if (!isMine(pos) || !level.isEmptyBlock(pos) && !level.getBlockState(pos).is(ModBlocks.SEEP.get()) || !above.is(ModBlocks.BLACK_SHALE.get()) && !above.is(Blocks.SANDSTONE) && !above.is(ModBlocks.FERN_SHALE.get())) {
                    if (i < 4) {
                        return false;
                    }
                    length = i;
                }
            }
            for (int i = 0; i < length; i++) {
                set(run.roof().relative(way, i), ModBlocks.FOOTPRINTS.get().defaultBlockState().setValue(TrackBlock.FACING, way));
            }
            return true;
        }

        /** Una grieta angosta que entra en la pared. Devuelve el fondo, o nulo si ahí no da. */
        private BlockPos crack(Run run, boolean long_) {
            Direction side = run.wet || run.room() < 3 ? null : wallOf(run, run.low + 1, 4);
            if (side == null) {
                return null;
            }
            int deep = long_ ? 3 : 2;
            BlockPos end = null;
            for (int i = 1; i <= deep; i++) {
                // Se va cerrando hacia adentro.
                int tall = i == 1 ? 3 : i == 2 ? 2 : 1;
                for (int y = 0; y < tall; y++) {
                    BlockPos pos = run.floor().relative(side, i).above(y);
                    if (!isPlain(level.getBlockState(pos)) || !sealed(pos, side)) {
                        return end;
                    }
                    set(pos, Blocks.AIR.defaultBlockState());
                    end = y == 0 ? pos : end;
                }
            }
            return end;
        }

        /** Que al abrir no se venga agua, lava ni arena. */
        private boolean sealed(BlockPos pos, Direction ahead) {
            for (Direction side : new Direction[] {ahead, ahead.getClockWise(), ahead.getCounterClockWise(), Direction.UP, Direction.DOWN}) {
                BlockState state = level.getBlockState(pos.relative(side));
                if (!state.getFluidState().isEmpty() || state.getBlock() instanceof net.minecraft.world.level.block.FallingBlock) {
                    return false;
                }
            }
            return true;
        }

        /** Como mucho un animal o dos por chunk, y pocas veces. Son los del bioma de arriba, más el escorpión, que es de las cuevas. */
        private boolean creature(Run run) {
            if (run.room() < 2 || !level.isEmptyBlock(run.floor()) || !level.getBlockState(run.floor().below()).isFaceSturdy(level, run.floor().below(), Direction.UP)) {
                return false;
            }
            boolean shore = BlockPos.findClosestMatch(run.floor(), 5, 2, pos -> isMine(pos) && level.getBlockState(pos).is(Blocks.WATER)).isPresent();
            EntityType<? extends Mob> wading = biome.is(ModBiomes.COAL_SWAMP) || biome.is(ModBiomes.CALAMITES_MARSH) ? random.nextInt(4) == 0 && biome.is(ModBiomes.CALAMITES_MARSH) ? ModEntities.PHLEGETHONTIA.get() : ModEntities.AMPHIBAMUS.get()
                    : biome.is(ModBiomes.LAST_REFUGE) ? ModEntities.ACTIOBATES.get() : null;
            if (shore && wading != null) {
                return spawn(wading, run.floor());
            }
            int pick = random.nextInt(10);
            if (pick == 0 && run.room() > 2 && run.low > 30 && (biome.is(ModBiomes.COAL_SWAMP) || biome.is(ModBiomes.LAST_REFUGE))) {
                return spawn(ModEntities.ARTHROPLEURA.get(), run.floor());
            }
            EntityType<? extends Mob> spider = biome.is(ModBiomes.COAL_SWAMP) ? ModEntities.EOPHRYNUS.get() : biome.is(ModBiomes.PANGEA_RANGE) ? ModEntities.ARTHROLYCOSA.get() : null;
            // Los bichos, en una grieta.
            BlockPos nook = crack(run, true);
            return nook != null && spawn(spider != null && pick < 5 ? spider : ModEntities.EOSCORPIUS.get(), nook);
        }

        private boolean spawn(EntityType<? extends Mob> type, BlockPos pos) {
            Mob mob = type.create(level.getLevel());
            if (mob == null) {
                return false;
            }
            mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, random.nextFloat() * 360.0F, 0.0F);
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.CHUNK_GENERATION, null);
            // No se renueva: si no se quedara, desaparecería antes de que alguien llegue.
            mob.setPersistenceRequired();
            level.addFreshEntityWithPassengers(mob);
            return true;
        }
    }
}
