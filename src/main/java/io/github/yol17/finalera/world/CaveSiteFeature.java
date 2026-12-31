package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.ColumnBlock;
import io.github.yol17.finalera.block.FormationBlock;
import io.github.yol17.finalera.block.RootBlock;
import io.github.yol17.finalera.block.RubbleBlock;
import io.github.yol17.finalera.block.ScorchedGroundBlock;
import io.github.yol17.finalera.block.SpikeBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Hace las cuevas de {@link CaveSites}, en tres pasadas: excavar (antes de los minerales), decorar (después) y repasar la entrada
 * (al final, cuando ya crecieron los árboles). Cada chunk toca solo sus propios bloques.
 */
public class CaveSiteFeature extends Feature<NoneFeatureConfiguration> {
    public enum Pass { DIG, DRESS, SIGN }

    private final Pass pass;

    public CaveSiteFeature(Pass pass) {
        super(NoneFeatureConfiguration.CODEC);
        this.pass = pass;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        int startX = context.origin().getX() & ~15;
        int startZ = context.origin().getZ() & ~15;
        boolean any = false;
        for (TitanField field : TitanSites.fields(level.getLevel())) {
            if (pass == Pass.SIGN) {
                field.tracks(level, startX, startZ);
            }
            if (field.touches(startX, startZ)) {
                if (pass == Pass.DIG) {
                    field.dig(level, startX, startZ);
                } else if (pass == Pass.SIGN) {
                    field.finish(level, startX, startZ);
                }
            }
        }
        for (CaveSite site : CaveSites.touching(level.getLevel(), startX, startZ)) {
            any = true;
            if (pass == Pass.DIG && site.kind == CaveSite.Kind.LIMESTONE) {
                ridge(level, site, startX, startZ);
            }
            if (pass == Pass.DIG && site.kind == CaveSite.Kind.GAS) {
                ponds(level, site, startX, startZ);
            }
            if (pass == Pass.DIG && (site.kind == CaveSite.Kind.MINE || site.kind == CaveSite.Kind.EMBERS)) {
                for (int i = 0; i < 256; i++) {
                    if (site.kind == CaveSite.Kind.MINE) {
                        outcrop(level, site, startX + i % 16, startZ + i / 16);
                    } else {
                        scorch(level, site, startX + i % 16, startZ + i / 16);
                    }
                }
            }
            for (int x = startX; x < startX + 16; x++) {
                for (int z = startZ; z < startZ + 16; z++) {
                    switch (pass) {
                        case DIG -> dig(level, site, x, z);
                        case DRESS -> dress(level, site, x, z);
                        case SIGN -> clear(level, site, x, z);
                    }
                }
            }
            if (site.kind == CaveSite.Kind.PETRIFIED && pass == Pass.DRESS) {
                CavernDecor.fossils(level, site, startX, startZ);
            }
            if (site.kind == CaveSite.Kind.ROOTS && pass != Pass.DRESS) {
                stump(level, site, startX, startZ);
            }
            if (site.kind == CaveSite.Kind.ROOTS && pass == Pass.DIG) {
                bigRoots(level, site, startX, startZ);
            }
            if (pass != Pass.DRESS) {
                settle(level, site, startX, startZ, pass == Pass.DIG);
            }
        }
        if (pass == Pass.SIGN) {
            tidy(level, startX, startZ);
            weed(level, startX, startZ);
        }
        if (pass == Pass.SIGN) {
            io.github.yol17.finalera.world.relief.Relief relief = ReliefTerrain.of(level.getLevel());
            if (relief != null) {
                ReliefGround.finish(level, relief, startX, startZ, context.random());
            }
        }
        return any;
    }

    /** Lo chico que va apoyado o pegado. Las plantas de afuera se cuidan solas. */
    private static boolean isAttached(BlockState state) {
        return state.is(ModTags.FORMATIONS) || state.getBlock() instanceof FormationBlock || state.is(ModBlocks.LOOSE_ROCKS.get()) || state.is(ModBlocks.EXUVIA.get()) || state.is(ModBlocks.FOOTPRINTS.get()) || state.is(ModBlocks.STIGMARIA_ROOT.get());
    }

    /**
     * Las plantas del suelo que se quedaron sin tierra, haya cueva abajo o no. Un chunk siembra también en el borde del vecino, y
     * cuando el vecino arma su suelo le cambia la tierra por roca. El margen es por lo que este chunk le hizo a los de al lado.
     */
    private static void weed(WorldGenLevel level, int startX, int startZ) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = startX - 3; x < startX + 19; x++) {
            for (int z = startZ - 3; z < startZ + 19; z++) {
                int low = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 4;
                for (int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z); y >= low; y--) {
                    BlockState state = level.getBlockState(pos.set(x, y, z));
                    if (!state.isAir() && !state.blocksMotion() && !state.canSurvive(level, pos)) {
                        set(level, pos, state.getFluidState().createLegacyBlock());
                    }
                }
            }
        }
    }

    /** Repaso final de las cuevas del chunk, comunes o no. Solo mira las secciones que tienen algo de esto. */
    private static void tidy(WorldGenLevel level, int startX, int startZ) {
        var chunk = level.getChunk(startX >> 4, startZ >> 4);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int sections = chunk.getSectionsCount();
        for (int turn = 0; turn < sections * 2; turn++) {
            boolean down = turn < sections;
            int index = down ? sections - 1 - turn : turn - sections;
            var section = chunk.getSection(index);
            if (section.hasOnlyAir() || !section.maybeHas(CaveSiteFeature::isAttached)) {
                continue;
            }
            int bottom = chunk.getSectionYFromSectionIndex(index) << 4;
            for (int i = 0; i < 4096; i++) {
                int y = down ? 15 - (i >> 8) : i >> 8;
                BlockState state = section.getBlockState(i & 15, y, i >> 4 & 15);
                if (isAttached(state) && !state.canSurvive(level, pos.set(startX + (i & 15), bottom + y, startZ + (i >> 4 & 15)))) {
                    set(level, pos, state.getFluidState().createLegacyBlock());
                }
            }
        }
    }

    /**
     * Saca lo que quedó sin de dónde agarrarse. El juego termina un chunk entero antes de empezar el de al lado: lo que el vecino
     * pegó contra este pierde la pared cuando acá se cava. Por eso, al cavar, se repasa el borde de los vecinos.
     */
    private static void settle(WorldGenLevel level, CaveSite site, int startX, int startZ, boolean edge) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int low = site.bottom() - 2;
        for (int x = startX - 1; x <= startX + 16; x++) {
            for (int z = startZ - 1; z <= startZ + 16; z++) {
                if (edge && x >= startX && x < startX + 16 && z >= startZ && z < startZ + 16) {
                    continue;
                }
                // Hasta la superficie: la ladera de una mina cambia la tierra por roca, y ahí el vecino pudo haber plantado algo.
                int high = Math.max(site.top() + 2, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) + 1);
                // De arriba para abajo caen las que cuelgan, y de abajo para arriba las que crecen del piso.
                for (int i = 0; i <= (high - low) * 2; i++) {
                    pos.set(x, i <= high - low ? high - i : low + i - (high - low), z);
                    BlockState state = level.getBlockState(pos);
                    if (!state.isAir() && (!state.blocksMotion() || !state.isCollisionShapeFullBlock(level, pos)) && !state.canSurvive(level, pos)) {
                        set(level, pos, state.getFluidState().createLegacyBlock());
                    }
                }
            }
        }
    }

    static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, 2);
    }

    private static void dig(WorldGenLevel level, CaveSite site, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = site.top(); y >= site.bottom() - 1; y--) {
            pos.set(x, y, z);
            if (site.open(x, y, z)) {
                set(level, pos, (site.isFlooded(y) ? Blocks.WATER : Blocks.AIR).defaultBlockState());
            } else if (site.isWall(x, y, z)) {
                BlockState old = level.getBlockState(pos);
                // La senda siempre tiene piso, aunque cruce otra cueva o un pozo del terreno.
                int feet = site.trail(x, z);
                if (feet != Integer.MIN_VALUE && y < feet && y >= feet - 2 && y <= site.mouth.getY() && (!old.blocksMotion() || !old.getFluidState().isEmpty())) {
                    set(level, pos, paving(site, x, y, z));
                    continue;
                }
                // Afuera, alrededor de la boca, no se tapa nada.
                boolean outside = site.kind == CaveSite.Kind.LIMESTONE ? z < site.mouth.getZ() - 1 : site.kind == CaveSite.Kind.MINE ? isDownhill(site, x, z) : site.kind.isCavern() && site.kind != CaveSite.Kind.SKYLIGHT ? false : y >= site.mouth.getY();
                if (outside) {
                    continue;
                }
                if (site.kind.isCavern()) {
                    BlockState rock = CavernDecor.wall(site, x, y, z, old);
                    if (rock != null) {
                        set(level, pos, rock);
                    }
                    continue;
                }
                boolean leaks = !old.getFluidState().isEmpty() || old.getBlock() instanceof FallingBlock;
                if (site.kind == CaveSite.Kind.MINE) {
                    if (leaks || site.isCrust(x, y, z) || old.isAir() || old.is(ModTags.NATURAL_GROUND)) {
                        set(level, pos, coalMeasure(site, x, y, z));
                    }
                } else if (site.kind == CaveSite.Kind.EMBERS) {
                    if (leaks || old.is(ModTags.NATURAL_GROUND)) {
                        set(level, pos, burning(site, x, y, z));
                    }
                } else if (site.kind == CaveSite.Kind.LIMESTONE) {
                    // Entre dos bancos de caliza queda una faja de lutita, y la siderita está solo ahí.
                    boolean shale = Math.abs(y - 55.5 - Dunes.noise(x / 17.0 + site.shift, z / 17.0) * 1.2) < 1.6;
                    set(level, pos, (!shale ? ModBlocks.FUSULINID_LIMESTONE : site.roll(x, y, z, 1) < 0.17 ? ModBlocks.SIDERITE_NODULE : ModBlocks.BLACK_SHALE).get().defaultBlockState());
                } else if (site.kind == CaveSite.Kind.ROOTS && site.open(x, y + 1, z) && y < site.mouth.getY() - 8) {
                    // El piso es turba y barro: por acá se filtra el pantano. Adentro del tocón, roca, para que no nazca nada.
                    double wet = Dunes.noise(x / 6.0 + site.shift, z / 6.0) + site.roll(x, 0, z, 12) * 0.4;
                    set(level, pos, (wet > 0.35 ? ModBlocks.PEAT.get() : wet > -0.25 ? Blocks.MUD : ModBlocks.BLACK_SHALE.get()).defaultBlockState());
                } else if (leaks) {
                    set(level, pos, (y > 57 ? Blocks.MUD : ModBlocks.BLACK_SHALE.get()).defaultBlockState());
                } else if (old.is(BlockTags.BASE_STONE_OVERWORLD) || old.is(ModBlocks.BLACK_SHALE.get()) || old.is(Blocks.COAL_ORE)) {
                    wall(level, site, pos);
                }
            }
        }
    }

    // ---- Mina de la cordillera

    /** Del lado de afuera de la boca. */
    private static boolean isDownhill(CaveSite site, int x, int z) {
        double dx = site.heart.getX() - site.mouth.getX();
        double dz = site.heart.getZ() - site.mouth.getZ();
        return ((x - site.mouth.getX()) * dx + (z - site.mouth.getZ()) * dz) / Math.hypot(dx, dz) < 1.0;
    }

    /** Las capas plegadas, con la veta de antracita que se repite. La tornasolada abunda solo en la sala honda. */
    private static BlockState coalMeasure(CaveSite site, int x, int y, int z) {
        BlockState rock = BasinRocks.folded(x, y, z);
        double roll = site.roll(x, y, z, 13);
        boolean roof = site.open(x, y - 1, z);
        // En la entrada todavía no hay peligro: se aprende a reconocerla de lejos.
        boolean deep = Math.hypot(x - site.mouth.getX(), z - site.mouth.getZ()) > 13.0;
        if (site.isCrust(x, y, z) && site.trail(x, z) == Integer.MIN_VALUE || roof && deep && Dunes.noise(x / 3.5 + site.shift, z / 3.5 + y) > 0.42 && roll < 0.8) {
            return ModBlocks.CRACKED_ROCK.get().defaultBlockState().setValue(RubbleBlock.ROCK, rock.is(Blocks.GRANITE) ? RubbleBlock.Rock.GRANITE : rock.is(Blocks.ANDESITE) ? RubbleBlock.Rock.ANDESITE
                    : rock.is(Blocks.TUFF) ? RubbleBlock.Rock.TUFF : rock.is(Blocks.CALCITE) ? RubbleBlock.Rock.CALCITE : RubbleBlock.Rock.STONE);
        }
        if (isBlackBand(x, y, z)) {
            double rich = y < site.heart.getY() + 9 && Math.hypot(x - site.heart.getX(), z - site.heart.getZ()) < 14.0 ? 0.13 : 0.025;
            return (roll < rich ? ModBlocks.IRIDESCENT_ANTHRACITE : roll < 0.62 ? ModBlocks.ANTHRACITE_ORE : ModBlocks.BLACK_SHALE).get().defaultBlockState();
        }
        return rock;
    }

    private static boolean isBlackBand(int x, int y, int z) {
        return Math.floorMod((int) Math.floor(y * 0.8 + BasinRocks.bend(x, z)), 8) < 2;
    }

    /** La señal: en la ladera de la boca las capas negras quedan a la vista. Casi todo es lutita con carbón; la antracita buena está adentro. */
    private static void outcrop(WorldGenLevel level, CaveSite site, int x, int z) {
        double far = Math.hypot(x - site.mouth.getX(), z - site.mouth.getZ()) + Dunes.noise(x / 5.0, z / 5.0 + site.shift) * 3.0;
        if (far > 19.0) {
            return;
        }
        int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        for (int y = top; y > top - 5; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.getBlockState(pos).is(ModTags.NATURAL_GROUND)) {
                continue;
            }
            if (isBlackBand(x, y, z)) {
                set(level, pos, (site.roll(x, y, z, 14) < 0.14 ? ModBlocks.ANTHRACITE_ORE : ModBlocks.BLACK_SHALE).get().defaultBlockState());
            } else {
                set(level, pos, BasinRocks.folded(x, y, z));
            }
        }
    }

    // ---- Carbón que arde

    private static BlockState burning(CaveSite site, int x, int y, int z) {
        double roll = site.roll(x, y, z, 15);
        int above = site.aboveSeam(x, y, z);
        BlockState clinker = ModBlocks.CLINKER.get().defaultBlockState();
        boolean deep = y < site.mouth.getY() - 6;
        if (deep && site.open(x, y + 1, z)) {
            // El piso: ceniza y tierra quemada, con manchones de brasas que se pueden rodear.
            double hot = Dunes.noise(x / 4.0 + site.shift, z / 4.0);
            return hot > 0.38 && roll < 0.75 && site.trail(x, z) == Integer.MIN_VALUE ? ModBlocks.COAL_EMBERS.get().defaultBlockState() : Dunes.noise(x / 5.0 + 90.0, z / 5.0 + site.shift) + roll * 0.4 > 0.2 ? ModBlocks.SCORCHED_GROUND.get().defaultBlockState() : clinker;
        }
        if (deep && above > 1 && site.open(x, y - 1, z) && Dunes.noise(x / 3.5 + site.shift, z / 3.5 + 40.0) > 0.35 && roll < 0.85) {
            return ModBlocks.CRACKED_ROCK.get().defaultBlockState().setValue(RubbleBlock.ROCK, RubbleBlock.Rock.CLINKER);
        }
        if (deep && above >= -1 && above <= 1) {
            // El fuego avanza por tramos: acá está al rojo, más allá queda carbón sin quemar y en el medio ya es piedra cocida.
            double front = Dunes.noise(x / 6.0 + site.shift, z / 6.0 + 20.0);
            if (front > 0.15) {
                return (roll < 0.88 ? ModBlocks.COAL_EMBERS : ModBlocks.CLINKER).get().defaultBlockState();
            }
            return front < -0.45 && roll < 0.85 ? Blocks.COAL_ORE.defaultBlockState() : roll < 0.12 ? ModBlocks.ROASTED_SIDERITE_NODULE.get().defaultBlockState() : clinker;
        }
        return deep && above > 1 && roll < 0.085 ? ModBlocks.ROASTED_SIDERITE_NODULE.get().defaultBlockState() : clinker;
    }

    /** La señal: el suelo negro y las bocas de humo, alrededor del hundimiento y arriba de cada galería. */
    private static void scorch(WorldGenLevel level, CaveSite site, int x, int z) {
        double far = Math.hypot(x - site.mouth.getX(), z - site.mouth.getZ()) / 16.0;
        for (BlockPos node : site.nodes) {
            far = Math.min(far, Math.hypot(x - node.getX(), z - node.getZ()) / 5.5);
        }
        double roll = site.roll(x, 0, z, 16);
        if (far + Dunes.noise(x / 3.5, z / 3.5 + site.shift) * 0.45 > 0.8 || far > 0.45 && roll > 0.93) {
            return;
        }
        BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1, z);
        if (level.getBlockState(top).is(ModTags.NATURAL_GROUND) && level.isEmptyBlock(top.above())) {
            set(level, top, ModBlocks.SCORCHED_GROUND.get().defaultBlockState().setValue(ScorchedGroundBlock.VENT, roll < 0.06));
        }
    }

    /** Lo que se sostiene al lado del fuego. Raíces, barro, charcos y vivianita, que tiene agua adentro, no. */
    private static boolean endures(BlockState state) {
        return state.isAir() || state.is(ModBlocks.LOOSE_ROCKS.get()) || state.is(ModBlocks.SULFUR_CRUST.get()) || state.is(ModBlocks.SAL_AMMONIAC.get()) || state.is(ModBlocks.RUST_STAIN.get());
    }

    /** Saca lo que pusieron los pasos de las cuevas comunes y no aguanta el calor. */
    private static void bake(WorldGenLevel level, CaveSite site, int x, int z) {
        for (int y = site.mouth.getY() - 7; y >= site.bottom(); y--) {
            BlockPos pos = new BlockPos(x, y, z);
            BlockState state = level.getBlockState(pos);
            if (site.open(x, y, z)) {
                if (!endures(state)) {
                    set(level, pos, Blocks.AIR.defaultBlockState());
                }
            } else if (!state.isAir() && site.isWall(x, y, z)) {
                BlockState rock = burning(site, x, y, z);
                if (state != rock) {
                    set(level, pos, rock);
                }
            }
        }
    }

    private static void smolder(WorldGenLevel level, CaveSite site, BlockPos ceiling, BlockPos floor) {
        int x = ceiling.getX();
        int z = ceiling.getZ();
        int nearest = 0;
        double far = 99.0;
        for (int i = 0; i < site.nodes.size(); i++) {
            double here = Math.hypot(x - site.nodes.get(i).getX(), z - site.nodes.get(i).getZ());
            if (here < far) {
                far = here;
                nearest = i;
            }
        }
        double roll = site.roll(x, 1, z, 17);
        if (level.isEmptyBlock(ceiling) && isRock(level, ceiling.above(), Direction.DOWN) && !level.getBlockState(ceiling.above()).is(ModBlocks.CRACKED_ROCK.get()) && roll < (far < 6.0 ? 0.42 : 0.07)) {
            set(level, ceiling, (roll < 0.03 || far < 6.0 && roll > 0.36 ? ModBlocks.SAL_AMMONIAC : ModBlocks.SULFUR_CRUST).get().defaultBlockState().setValue(FormationBlock.FACING, Direction.DOWN));
        } else if (far < 6.0 && roll > 0.86 && level.isEmptyBlock(floor) && isRock(level, floor.below(), Direction.UP) && !level.getBlockState(floor.below()).is(ModBlocks.COAL_EMBERS.get())) {
            set(level, floor, ModBlocks.SULFUR_CRUST.get().defaultBlockState());
        }
        // La mitad de las puntas está llena de humo. En el resto queda pegado al techo, y se pasa por abajo.
        boolean thick = nearest % 2 == 0 && far < 6.6;
        int low = thick ? floor.getY() + 1 : ceiling.getY();
        for (int y = ceiling.getY(); y >= low && (thick || ceiling.getY() - floor.getY() >= 3); y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (level.isEmptyBlock(pos)) {
                set(level, pos, ModBlocks.COAL_SMOKE.get().defaultBlockState());
            }
        }
    }

    /** El premio que asoma en las paredes. */
    private static void wall(WorldGenLevel level, CaveSite site, BlockPos pos) {
        double roll = site.roll(pos.getX(), pos.getY(), pos.getZ(), 2);
        if (site.kind == CaveSite.Kind.ROOTS) {
            if (pos.getY() < site.mouth.getY() - 10) {
                BlockState rock = roll < 0.012 ? ModBlocks.FOSSIL_NODULE.get().defaultBlockState() : roll < 0.035 ? ModBlocks.SIDERITE_NODULE.get().defaultBlockState()
                        : null;
                if (rock != null) {
                    set(level, pos, rock);
                }
            }
            return;
        }
        int seam = CaveSite.seam(pos.getX(), pos.getZ());
        int above = pos.getY() - seam;
        if (above >= -1 && above <= 1 && roll < 0.62) {
            set(level, pos, (roll < 0.11 ? ModBlocks.PYRITE_ORE.get() : Blocks.COAL_ORE).defaultBlockState());
        } else if (above > 1 && above < 6) {
            // Arriba del carbón siempre viene la lutita del mar que lo tapó.
            set(level, pos, ModBlocks.BLACK_SHALE.get().defaultBlockState());
        }
    }

    private static void dress(WorldGenLevel level, CaveSite site, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int most = site.kind == CaveSite.Kind.LIMESTONE || site.kind == CaveSite.Kind.MINE || site.kind.isCavern() ? site.top() : site.mouth.getY() - 7;
        int roof = 0;
        boolean was = false;
        if (site.kind == CaveSite.Kind.EMBERS) {
            bake(level, site, x, z);
        }
        for (int y = most; y >= site.bottom() - 1; y--) {
            boolean open = site.open(x, y, z);
            if (open && !was) {
                roof = y;
            } else if (!open && was) {
                BlockPos ceiling = new BlockPos(x, roof, z);
                BlockPos floor = new BlockPos(x, y + 1, z);
                was = false;
                // Al pie de la entrada se ve el cielo: ahí no crece nada.
                if (site.kind != CaveSite.Kind.SKYLIGHT && !CaveRoof.covers(level, ceiling)) {
                    continue;
                }
                switch (site.kind) {
                    case ROOTS -> hang(level, site, ceiling, floor);
                    case GAS -> gallery(level, site, ceiling, floor);
                    case LIMESTONE -> karst(level, site, ceiling, floor);
                    case EMBERS -> smolder(level, site, ceiling, floor);
                    case LAKE, COLUMNS, SKYLIGHT, PETRIFIED -> CavernDecor.dress(level, site, ceiling, floor);
                    default -> { }
                }
            }
            was = open;
        }
    }

    static boolean isRock(WorldGenLevel level, BlockPos pos, Direction side) {
        return level.getBlockState(pos).isFaceSturdy(level, pos, side);
    }

    // ---- Raíces colgantes

    private static void hang(WorldGenLevel level, CaveSite site, BlockPos ceiling, BlockPos floor) {
        int x = ceiling.getX();
        int z = ceiling.getZ();
        int room = ceiling.getY() - floor.getY() + 1;
        double fromStump = Math.hypot(x - site.mouth.getX(), z - site.mouth.getZ());
        double thick = Dunes.noise(x / 5.0 + site.shift, z / 5.0) * 0.16 + (fromStump < 9.0 ? 0.22 : 0.10);
        if (room > 2 && level.isEmptyBlock(ceiling) && isRock(level, ceiling.above(), Direction.DOWN) && site.roll(x, 0, z, 3) < thick) {
            int length = 1 + (int) (site.roll(x, 1, z, 3) * site.roll(x, 2, z, 3) * (room + 2));
            for (int i = 0; i < Math.min(length, room); i++) {
                if (!level.isEmptyBlock(ceiling.below(i))) {
                    break;
                }
                boolean tip = i == Math.min(length, room) - 1 || !level.isEmptyBlock(ceiling.below(i + 1));
                set(level, ceiling.below(i), ModBlocks.STIGMARIA_ROOT.get().defaultBlockState().setValue(RootBlock.TIP, tip));
            }
        }
        if (!level.isEmptyBlock(floor) || !isRock(level, floor.below(), Direction.UP)) {
            return;
        }
        BlockState below = level.getBlockState(floor.below());
        double roll = site.roll(x, 3, z, 4);
        boolean relic = below.is(ModBlocks.LEPIDODENDRON_WOOD.get()) || below.is(Blocks.BONE_BLOCK);
        if (relic ? roll < 0.22 : roll < 0.004) {
            if (!relic) {
                set(level, floor.below(), Blocks.BONE_BLOCK.defaultBlockState());
            }
            set(level, floor, ModBlocks.VIVIANITE.get().defaultBlockState());
        } else if (!relic && roll > 0.978) {
            set(level, floor, ModBlocks.EXUVIA.get().defaultBlockState());
        }
    }

    /** Las raíces del árbol que fue el tocón: salen del pozo, corren por el techo y bajan hasta el piso. */
    private static void bigRoots(WorldGenLevel level, CaveSite site, int startX, int startZ) {
        BlockState wood = ModBlocks.LEPIDODENDRON_WOOD.get().defaultBlockState();
        double high = site.heart.getY() + 6.5;
        for (BlockPos end : site.nodes) {
            double dx = end.getX() - site.mouth.getX();
            double dz = end.getZ() - site.mouth.getZ();
            for (double t = 0.12; t <= 1.0; t += 0.02) {
                // Primero casi horizontal, después cae.
                double y = high - Math.pow(t, 2.2) * (high - end.getY() + 2.0);
                double wave = Math.sin(t * 7.0 + end.getX()) * 0.8;
                BlockPos pos = BlockPos.containing(site.mouth.getX() + 0.5 + dx * t + wave * Math.signum(dz), y, site.mouth.getZ() + 0.5 + dz * t - wave * Math.signum(dx));
                for (int i = 0; i < (t < 0.6 ? 2 : 1); i++) {
                    place(level, pos.above(i), wood, startX, startZ);
                }
            }
        }
    }

    private static void place(WorldGenLevel level, BlockPos pos, BlockState state, int startX, int startZ) {
        if (pos.getX() >= startX && pos.getX() < startX + 16 && pos.getZ() >= startZ && pos.getZ() < startZ + 16) {
            set(level, pos, state);
        }
    }

    /** El tocón: hueco, ancho, con la corteza rota arriba, una puerta y raíces para bajar trepando. */
    private static void stump(WorldGenLevel level, CaveSite site, int startX, int startZ) {
        BlockState bark = ModBlocks.LEPIDODENDRON_WOOD.get().defaultBlockState();
        BlockPos base = site.mouth;
        Direction door = Direction.from2DDataValue((int) (site.roll(0, 0, 0, 5) * 4));
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -7; dz <= 7; dz++) {
                double far = Math.hypot(dx, dz) + Dunes.noise(dx / 3.0 + site.shift, dz / 3.0) * 0.3;
                double turn = Math.atan2(dz, dx);
                int x = base.getX() + dx;
                int z = base.getZ() + dz;
                boolean way = dx * door.getStepX() + dz * door.getStepZ() > 0 && Math.abs(dx * door.getStepZ() + dz * door.getStepX()) <= 1;
                if (far < 2.3) {
                    for (int y = base.getY() - 1; y < base.getY() + 16; y++) {
                        place(level, new BlockPos(x, y, z), Blocks.AIR.defaultBlockState(), startX, startZ);
                    }
                } else if (far < 4.3) {
                    // Quebrado en diagonal: de un lado quedó mucho más alto.
                    int tall = 8 + (int) Math.round(Math.sin(turn + site.shift) * 4.0 + site.roll(dx, 0, dz, 6) * 2.5);
                    for (int y = -4; y < 16; y++) {
                        BlockPos pos = new BlockPos(x, base.getY() + y, z);
                        if (y >= 0 && y < 3 && way) {
                            place(level, pos, Blocks.AIR.defaultBlockState(), startX, startZ);
                        } else if (y < tall) {
                            // Está muerto hace mucho: el musgo lo fue tapando.
                            boolean moss = y == tall - 1 || Dunes.noise(x / 2.5 + y * 0.4, z / 2.5 + site.shift) > 0.35 && far > 3.2;
                            place(level, pos, moss ? Blocks.MOSS_BLOCK.defaultBlockState() : bark, startX, startZ);
                        } else if (y == tall) {
                            place(level, pos, Blocks.MOSS_CARPET.defaultBlockState(), startX, startZ);
                        } else if (level.getBlockState(pos).is(BlockTags.LEAVES)) {
                            place(level, pos, Blocks.AIR.defaultBlockState(), startX, startZ);
                        }
                    }
                } else if (far < 6.6 && Math.cos(turn * 5.0 + site.shift) > 0.55 && !way) {
                    // Contrafuertes: el arranque de las raíces.
                    for (int y = -2; y < (far < 5.3 ? 2 : 1); y++) {
                        place(level, new BlockPos(x, base.getY() + y, z), bark, startX, startZ);
                    }
                }
            }
        }
        // Las raíces de la pared, por donde se baja y se sube.
        Direction back = door.getOpposite();
        for (int side = -1; side <= 1; side++) {
            int x = base.getX() + back.getStepX() * 2 + back.getClockWise().getStepX() * side;
            int z = base.getZ() + back.getStepZ() * 2 + back.getClockWise().getStepZ() * side;
            int low = site.heart.getY() - 6 + Math.abs(side) * 3;
            for (int y = base.getY() + 1; y > low; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (!site.open(x, y, z) && y < base.getY() - 1) {
                    if (y <= site.heart.getY()) {
                        break;
                    }
                }
                place(level, pos, ModBlocks.STIGMARIA_ROOT.get().defaultBlockState().setValue(RootBlock.TIP, y == low + 1), startX, startZ);
            }
            place(level, new BlockPos(x, base.getY() + 2, z), bark, startX, startZ);
        }
    }

    // ---- Veta con gas

    private static void gallery(WorldGenLevel level, CaveSite site, BlockPos ceiling, BlockPos floor) {
        int x = ceiling.getX();
        int z = ceiling.getZ();
        if (level.isEmptyBlock(ceiling) && level.getBlockState(ceiling.above()).is(ModBlocks.BLACK_SHALE.get()) && site.roll(x, 0, z, 7) < 0.055) {
            set(level, ceiling, ModBlocks.PYRITE_SUN.get().defaultBlockState().setValue(FormationBlock.FACING, Direction.DOWN));
            return;
        }
        for (int i = 0; i < site.nodes.size(); i++) {
            BlockPos node = site.nodes.get(i);
            // La bolsa: pegada al techo, solo en el fondo de cada galería.
            if (Math.hypot(x - node.getX(), z - node.getZ()) < 3.7 && ceiling.getY() > floor.getY() + 1) {
                for (int y = 0; y < 2; y++) {
                    if (level.isEmptyBlock(ceiling.below(y))) {
                        set(level, ceiling.below(y), ModBlocks.SWAMP_GAS.get().defaultBlockState());
                    }
                }
                return;
            }
        }
    }

    /** Charcos con barro que burbujea, cerca de la boca: el gas que se escapa de la veta. */
    private static void ponds(WorldGenLevel level, CaveSite site, int startX, int startZ) {
        double away = Math.atan2(site.mouth.getZ() - site.heart.getZ(), site.mouth.getX() - site.heart.getX());
        java.util.List<int[]> taken = new java.util.ArrayList<>();
        int made = 0;
        for (int i = 0; i < 24 && made < 4; i++) {
            double turn = away + (i % 8 - 3.5) * 0.62;
            double far = 9.5 + i / 8 * 5.0 + site.roll(i, 0, 0, 8) * 3.0;
            int cx = (int) Math.round(site.mouth.getX() + Math.cos(turn) * far);
            int cz = (int) Math.round(site.mouth.getZ() + Math.sin(turn) * far);
            int surface = level.getLevel().getChunkSource().getGenerator().getBaseHeight(cx, cz, Heightmap.Types.OCEAN_FLOOR_WG, level.getLevel(), level.getLevel().getChunkSource().randomState());
            // Solo donde el suelo es parejo: en una ladera quedaría colgado. La cuenta es la misma desde cualquier chunk.
            int uneven = 0;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                uneven = Math.max(uneven, Math.abs(surface - level.getLevel().getChunkSource().getGenerator().getBaseHeight(cx + side.getStepX() * 3, cz + side.getStepZ() * 3, Heightmap.Types.OCEAN_FLOOR_WG,
                        level.getLevel(), level.getLevel().getChunkSource().randomState())));
            }
            boolean crowded = false;
            for (int[] other : taken) {
                crowded |= Math.hypot(other[0] - cx, other[1] - cz) < 7.0;
            }
            if (uneven > (i < 16 ? 1 : 2) || crowded) {
                continue;
            }
            taken.add(new int[] {cx, cz});
            made++;
            int water = Math.max(62, surface - 1);
            for (int x = Math.max(startX, cx - 5); x <= Math.min(startX + 15, cx + 5); x++) {
                for (int z = Math.max(startZ, cz - 5); z <= Math.min(startZ + 15, cz + 5); z++) {
                    double from = Math.hypot(x - cx, z - cz) + Dunes.noise(x / 3.0, z / 3.0 + site.shift) * 0.5;
                    if (from > 4.0) {
                        continue;
                    }
                    int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                    if (from < 2.7) {
                        for (int y = Math.max(ground, water) + 2; y > water; y--) {
                            set(level, new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
                        }
                        set(level, new BlockPos(x, water, z), Blocks.WATER.defaultBlockState());
                        boolean deep = from < 1.7;
                        if (deep) {
                            set(level, new BlockPos(x, water - 1, z), Blocks.WATER.defaultBlockState());
                        }
                        BlockPos bed = new BlockPos(x, water - (deep ? 2 : 1), z);
                        set(level, bed, (site.roll(x, 0, z, 9) < 0.6 ? ModBlocks.BUBBLING_MUD.get() : Blocks.MUD).defaultBlockState());
                        set(level, bed.below(), Blocks.MUD.defaultBlockState());
                    } else {
                        // El borde llega justo a la altura del agua.
                        for (int y = water - 2; y <= water; y++) {
                            BlockPos rim = new BlockPos(x, y, z);
                            if (!level.getBlockState(rim).isSolid()) {
                                set(level, rim, Blocks.MUD.defaultBlockState());
                            }
                        }
                    }
                }
            }
        }
    }

    // ---- Cueva de caliza

    /** La barranca: una loma de caliza que nace en la orilla y tapa las dos salas. */
    private static void ridge(WorldGenLevel level, CaveSite site, int startX, int startZ) {
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                double worn = worn(site, x, z);
                int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z);
                if (worn < 0.0) {
                    // Pedazos que se desprendieron, medio enterrados alrededor.
                    int loose = crumb(site, x, z);
                    for (int y = ground - 1; loose > 0 && y < ground + loose; y++) {
                        set(level, new BlockPos(x, y, z), ModBlocks.FUSULINID_LIMESTONE.get().defaultBlockState());
                    }
                    continue;
                }
                int height = 62 + (int) Math.round(worn);
                if (height <= ground) {
                    continue;
                }
                // El musgo y la tierra se juntan solo donde es casi plano y a la sombra; en las paredes no hay nada.
                double drop = Math.max(Math.max(worn - worn(site, x + 1, z), worn - worn(site, x - 1, z)), Math.max(worn - worn(site, x, z + 1), worn - worn(site, x, z - 1)));
                boolean soil = drop < 0.9 && worn > 2.5 && Dunes.noise(x / 9.0, z / 9.0 + site.shift) > 0.02;
                BlockState cover = (level.getBiome(new BlockPos(x, 64, z)).is(ModBiomes.BURNT_UPLAND) ? Blocks.COARSE_DIRT : Blocks.MOSS_BLOCK).defaultBlockState();
                // Del lado del mar las olas le comieron el pie: queda un alero.
                boolean notch = z < site.mouth.getZ() + 3 && worn > 5.0 && Math.min(Math.min(worn(site, x + 1, z), worn(site, x - 1, z)), worn(site, x, z - 1)) < 1.0;
                for (int y = Math.min(ground, 58); y <= height; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (notch && (y == 63 || y == 64)) {
                        continue;
                    }
                    set(level, pos, soil && y == height ? cover : ModBlocks.FUSULINID_LIMESTONE.get().defaultBlockState());
                }
            }
        }
    }

    /** Cuánto sale del agua el peñón en esa columna, o menos que cero si no llega. Es un lomo gastado, con tres jorobas, cornisas y surcos que hizo la lluvia. */
    private static double worn(CaveSite site, double x, double z) {
        double along = Math.clamp(z - site.mouth.getZ(), 3.0, 57.0);
        double dx = x - site.mouth.getX() - along / 28.0 - Math.sin(along / 11.0 + site.shift) * 1.8;
        double dz = z - site.mouth.getZ() - along;
        double wide = 13.0 + Dunes.noise(x / 13.0 + site.shift, z / 13.0) * 3.6 + Dunes.noise(x / 5.0, z / 5.0 + site.shift) * 1.5;
        // La punta del mar es más angosta y más empinada.
        wide *= dz < 0.0 ? 0.72 : 1.0;
        double far = Math.hypot(dx, dz) / Math.max(8.0, wide);
        if (far >= 1.0) {
            return -1.0;
        }
        // Lo más alto queda arriba de las dos salas, que necesitan techo.
        double hump = 9.0 + 3.6 * Math.exp(-Math.pow((along - 14.0) / 9.0, 2.0)) + 5.0 * Math.exp(-Math.pow((along - 53.0) / 11.0, 2.0)) + 2.0 * Dunes.noise(along / 8.0 + site.shift, 3.0);
        double tall = hump * Math.pow(1.0 - far * far, dz < 0.0 ? 0.42 : 0.62);
        // Bancos de caliza: cada tanto una cornisa, inclinada y cortada.
        double bank = (tall + x * 0.12 + z * 0.07 + Dunes.noise(x / 11.0, z / 11.0 + site.shift) * 1.6) / 3.6;
        double part = bank - Math.floor(bank);
        tall += ((part < 0.55 ? 0.0 : (part - 0.55) / 0.45) - part) * 2.7;
        // Surcos finos por donde corre la lluvia.
        double groove = 1.0 - Math.min(1.0, Math.abs(Dunes.noise(x / 6.0 + site.shift, z / 6.0)) * 7.0);
        tall -= groove * 2.2 * far;
        return Math.max(0.0, tall + Dunes.noise(x / 2.7, z / 2.7 + site.shift) * 0.9);
    }

    private static int crumb(CaveSite site, int x, int z) {
        double along = Math.clamp(z - site.mouth.getZ(), 3.0, 57.0);
        double from = Math.hypot(x - site.mouth.getX() - along / 28.0, z - site.mouth.getZ() - along);
        // Adelante de la boca no: tiene que quedar libre para entrar.
        if (from > 17.0 || z < site.mouth.getZ() + 6) {
            return 0;
        }
        double lump = Dunes.noise(x / 3.6 + site.shift, z / 3.6 + 50.0);
        return lump > 0.62 ? 2 : lump > 0.45 ? 1 : 0;
    }

    private static void karst(WorldGenLevel level, CaveSite site, BlockPos ceiling, BlockPos floor) {
        int x = ceiling.getX();
        int z = ceiling.getZ();
        int along = z - site.mouth.getZ();
        int room = ceiling.getY() - Math.max(floor.getY(), 63) + 1;
        if (along > 2 && ceiling.getY() > 63 && isRock(level, ceiling.above(), Direction.DOWN)) {
            double roll = site.roll(x, 0, z, 10);
            boolean dry = floor.getY() == 63;
            if (dry && room > 3 && roll < 0.018) {
                for (int y = 63; y <= ceiling.getY(); y++) {
                    set(level, ceiling.atY(y), ModBlocks.CAVE_COLUMN.get().defaultBlockState().setValue(ColumnBlock.TOP, y == ceiling.getY()).setValue(ColumnBlock.BOTTOM, y == 63));
                }
                return;
            }
            if (roll < 0.15 + Dunes.noise(x / 6.0 + site.shift, z / 6.0) * 0.1) {
                CaveDressingFeature.spike(level, ceiling, true, 1 + (int) (site.roll(x, 1, z, 10) * Math.max(1, Math.min(4, room - 1))));
            }
        }
        BlockPos bed = floor.below();
        if (!isRock(level, bed, Direction.UP)) {
            return;
        }
        double roll = site.roll(x, 2, z, 10);
        if (floor.getY() <= 62 && level.getBlockState(floor).is(Blocks.WATER)) {
            if (along > 0 && roll < 0.075) {
                set(level, floor, ModBlocks.NACRE_BED.get().defaultBlockState().setValue(FormationBlock.WATERLOGGED, true));
            }
        } else if (floor.getY() == 63 && level.isEmptyBlock(floor)) {
            // Charcos en la playa de la segunda sala: hundidos en la roca y cerrados por los cuatro lados.
            if (isBasinCell(site, x, z)) {
                boolean closed = true;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    closed &= site.open(x + side.getStepX(), 63, z + side.getStepZ()) && !site.open(x + side.getStepX(), 62, z + side.getStepZ());
                }
                if (closed && !site.open(x, 61, z)) {
                    set(level, bed.below(), Blocks.DRIPSTONE_BLOCK.defaultBlockState());
                    set(level, bed, roll < 0.45 ? ModBlocks.CAVE_PEARLS.get().defaultBlockState().setValue(FormationBlock.WATERLOGGED, true) : Blocks.WATER.defaultBlockState());
                }
            } else if (roll < 0.06) {
                CaveDressingFeature.spike(level, floor, false, 1 + (int) (roll * 40));
            }
        }
    }

    static boolean isBasinCell(CaveSite site, int x, int z) {
        return Dunes.noise(x / 4.5 + site.shift, z / 4.5 + 70.0) > 0.12;
    }

    // ---- Al final

    /** Lo que haya crecido adentro de la boca, afuera. */
    /** De qué se rellena el piso de la senda donde falta. */
    private static BlockState paving(CaveSite site, int x, int y, int z) {
        return switch (site.kind) {
            case MINE -> BasinRocks.folded(x, y, z);
            case EMBERS -> ModBlocks.CLINKER.get().defaultBlockState();
            default -> (y > 57 ? Blocks.MUD : ModBlocks.BLACK_SHALE.get()).defaultBlockState();
        };
    }

    private static void clear(WorldGenLevel level, CaveSite site, int x, int z) {
        int low = site.kind == CaveSite.Kind.LIMESTONE ? 60 : site.kind == CaveSite.Kind.SKYLIGHT ? site.bottom() : site.mouth.getY() - 14;
        // Ni rocas ni estalagmitas en la senda: tiene que quedar libre para subir y bajar.
        int feet = site.trail(x, z);
        for (int y = feet; feet != Integer.MIN_VALUE && y < feet + 3; y++) {
            BlockPos step = new BlockPos(x, y, z);
            if (level.getBlockState(step).blocksMotion()) {
                set(level, step, Blocks.AIR.defaultBlockState());
            }
        }
        // Si otra cueva que se cruza con esta se llevó el piso, o le puso brasas o roca floja, se repone.
        if (feet != Integer.MIN_VALUE) {
            BlockPos under = new BlockPos(x, feet - 1, z);
            BlockState floor = level.getBlockState(under);
            if (!floor.blocksMotion() || floor.is(ModBlocks.COAL_EMBERS.get()) || floor.is(ModBlocks.CRACKED_ROCK.get())) {
                set(level, under, paving(site, x, feet - 1, z));
            }
        }
        for (int y = site.top(); y >= low; y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (site.open(x, y, z)) {
                BlockState state = level.getBlockState(pos);
                if (state.is(BlockTags.LOGS) || state.is(BlockTags.LEAVES)) {
                    set(level, pos, (site.isFlooded(y) ? Blocks.WATER : Blocks.AIR).defaultBlockState());
                }
            }
        }
    }
}
