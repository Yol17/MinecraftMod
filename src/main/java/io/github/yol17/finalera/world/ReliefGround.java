package io.github.yol17.finalera.world;

import io.github.yol17.finalera.block.GroundLayerBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.world.relief.Relief;
import io.github.yol17.finalera.world.relief.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;

/** Viste el relieve nuevo: llena los ríos, y pone en cada lugar el suelo que dejó el agua. La forma la decide {@link Relief}; acá no se excava. */
final class ReliefGround {
    private final WorldGenLevel level;
    private final Relief relief;
    private final RandomSource random;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    private ReliefGround(WorldGenLevel level, Relief relief, RandomSource random) {
        this.level = level;
        this.relief = relief;
        this.random = random;
    }

    static void place(WorldGenLevel level, Relief relief, int startX, int startZ, RandomSource random) {
        ReliefGround ground = new ReliefGround(level, relief, random);
        ChunkAccess chunk = level.getChunk(startX >> 4, startZ >> 4);
        bury(chunk);
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                ground.column(chunk, x, z);
            }
        }
    }

    /** El pasto que el juego deja en el piso de las cuevas que cree a cielo abierto: todavía no existía. */
    private static void bury(ChunkAccess chunk) {
        for (var section : chunk.getSections()) {
            if (section.hasOnlyAir() || !section.maybeHas(state -> state.is(Blocks.GRASS_BLOCK))) {
                continue;
            }
            for (int i = 0; i < 4096; i++) {
                if (section.getBlockState(i & 15, i >> 8, i >> 4 & 15).is(Blocks.GRASS_BLOCK)) {
                    section.setBlockState(i & 15, i >> 8, i >> 4 & 15, Blocks.ROOTED_DIRT.defaultBlockState(), false);
                }
            }
        }
    }

    private void set(int x, int y, int z, BlockState state) {
        level.setBlock(pos.set(x, y, z), state, 2);
    }

    /** Cambia los de arriba por ese material, sin tocar los huecos. */
    private void coat(int x, int top, int z, int depth, BlockState state) {
        for (int y = top; y > top - depth; y--) {
            if (level.getBlockState(pos.set(x, y, z)).isSolid()) {
                level.setBlock(pos, state, 2);
            }
        }
    }

    private double noise(int x, int z, double size, int salt) {
        return relief.noise(x, z, size, salt);
    }

    private void column(ChunkAccess chunk, int x, int z) {
        Spot spot = relief.at(x, z);
        int feet = spot.feet();
        int top = feet - 1;
        Holder<Biome> biome = level.getBiome(pos.set(x, Math.max(feet, 63), z));
        if (spot.firm) {
            // Un barranco o un túnel no pueden abrir el fondo de un río ni la llanura.
            for (int y = top; y > top - 9; y--) {
                if (!level.getBlockState(pos.set(x, y, z)).isSolid() || !level.getFluidState(pos).isEmpty()) {
                    level.setBlock(pos, (y > top - 4 ? Blocks.MUD : Blocks.STONE).defaultBlockState(), 2);
                }
            }
        }
        for (int y = feet; y < spot.water; y++) {
            if (!level.getBlockState(pos.set(x, y, z)).is(Blocks.WATER)) {
                level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
            }
        }
        if (spot.water > Relief.SEA) {
            chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG).update(x & 15, spot.water - 1, z & 15, Blocks.WATER.defaultBlockState());
            rapid(x, spot.water - 1, z);
        }
        double fuzz = noise(x, z, 26.0, 201) * 0.75 + noise(x, z, 7.0, 202) * 0.3;
        if (ModBiomes.isRange(biome)) {
            BasinRocks.anthracite(level, x, top - 1, z, random);
        } else {
            BasinRocks.layers(level, biome, x, top - 1, z, random);
        }
        if (spot.water > 0) {
            bed(spot, biome, x, top, z, fuzz);
        } else if (spot.beach > 0.0 && 0.5 + fuzz * 0.3 + tongue(spot, x, z) * 0.22 + (random.nextDouble() - 0.5) * 0.05 < spot.beach) {
            beach(spot, x, top, z, fuzz);
        } else if (ModBiomes.isRange(biome) || spot.base > 72.0) {
            slope(spot, x, top, z, fuzz);
        } else {
            plain(spot, biome, x, top, z, fuzz);
        }
        BlockPos.MutableBlockPos plant = new BlockPos.MutableBlockPos(x, feet, z);
        BlockState old = level.getBlockState(plant);
        if (old.getBlock() instanceof BushBlock && !old.canSurvive(level, plant)) {
            level.setBlock(plant, old.getFluidState().createLegacyBlock(), 2);
        }
    }

    /** Donde el agua baja un escalón, que corra. */
    private void rapid(int x, int y, int z) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            Spot next = relief.at(x + side.getStepX(), z + side.getStepZ());
            if (next.water > 0 && next.water <= y) {
                level.scheduleTick(new BlockPos(x, y, z), Fluids.WATER, 1);
                return;
            }
        }
    }

    // --- abajo del agua ---

    private void bed(Spot spot, Holder<Biome> biome, int x, int top, int z, double fuzz) {
        double roll = random.nextDouble();
        if (spot.river < 0.5 && !spot.still && spot.coast > -20.0) {
            // Arriba, piedra redonda; en la llanura, arena y barro.
            Block stone = roll < 0.4 ? Blocks.GRAVEL : roll < 0.7 ? Blocks.COBBLESTONE : roll < 0.85 ? Blocks.STONE : Blocks.MOSSY_COBBLESTONE;
            Block sand = fuzz > 0.25 ? Blocks.SAND : fuzz > -0.1 ? Blocks.MUD : fuzz > -0.35 ? Blocks.CLAY : Blocks.GRAVEL;
            double low = Relief.fade(66.0, 78.0, spot.water);
            coat(x, top, z, 3, (random.nextDouble() < low ? stone : sand).defaultBlockState());
            return;
        }
        if (spot.coast > 0.0) {
            coat(x, top, z, 3, (fuzz > 0.35 ? relief.isDry() ? Blocks.GRAVEL : ModBlocks.PEAT.get() : fuzz < -0.5 ? Blocks.CLAY : Blocks.MUD).defaultBlockState());
            return;
        }
        BlockState deep = BasinRocks.seabed(biome, x, z, Relief.SEA - 1 - top, fuzz);
        double near = Relief.fade(-270.0, -200.0, spot.coast);
        if (0.5 + fuzz * 0.35 + tongue(spot, x, z) * 0.2 < near) {
            deep = switch (floor(spot, x, z, fuzz)) {
                case SAND -> (murk(spot) > pick(spot, x, z) - 0.12 ? Blocks.GRAVEL : top >= 58 && ripple(x, z) ? ModBlocks.RIPPLED_SAND.get() : fuzz > 0.55 ? ModBlocks.FUSULINID_LIMESTONE.get() : Blocks.SAND).defaultBlockState();
                case MUD -> silt(spot, x, z).defaultBlockState();
                case ROCK -> roll < 0.5 ? BasinRocks.folded(x, top, z, spot.spine) : (roll < 0.75 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState();
            };
        }
        coat(x, top, z, 3, deep);
    }

    /** Lenguas que entran y salen de la costa: angostas a lo largo de la orilla y largas de tierra a mar. */
    private double tongue(Spot spot, int x, int z) {
        return relief.noise(x + noise(x, z, 27.0, 214) * 12.0, spot.coast * 0.26, 12.0, 213);
    }

    /** El barro que largan los ríos se va posando: cuanto más adentro del mar, menos queda. */
    private static double murk(Spot spot) {
        return spot.mud * (1.0 - Relief.fade(10.0, 150.0, -spot.coast));
    }

    /** Como en la playa, pero para el fondo. */
    private Spot.Shore floor(Spot spot, int x, int z, double fuzz) {
        Spot.Shore shore = shore(spot, x, z, fuzz);
        return shore == Spot.Shore.MUD && murk(spot) < pick(spot, x, z) ? Spot.Shore.SAND : shore;
    }

    private double pick(Spot spot, int x, int z) {
        return Math.clamp(0.5 + noise(x, z, 26.0, 201) * 0.24 + tongue(spot, x, z) * 0.42 + noise(x, z, 15.0, 212) * 0.2, 0.06, 0.94);
    }

    /** Abajo del agua el barro no termina de golpe: hacia la arena se va aclarando en franjas. */
    private Block silt(Spot spot, int x, int z) {
        double deep = murk(spot) - pick(spot, x, z);
        return deep < 0.2 ? Blocks.PACKED_MUD : Blocks.MUD;
    }

    /** De qué es la costa en ese bloque: donde se junta la arena con el barro o la piedra, una entra en la otra en lenguas y manchas enteras. */
    private Spot.Shore shore(Spot spot, int x, int z, double fuzz) {
        double pick = pick(spot, x, z);
        return spot.mud > pick ? Spot.Shore.MUD : spot.stony > pick || spot.mud + spot.stony > 0.97 && spot.stony > spot.mud ? Spot.Shore.ROCK : Spot.Shore.SAND;
    }

    private boolean ripple(int x, int z) {
        return noise(x, z, 30.0, 211) > -0.05;
    }

    // --- la playa ---

    private void beach(Spot spot, int x, int top, int z, double fuzz) {
        double roll = random.nextDouble();
        double wet = 1.0 - Relief.fade(3.0, relief.isDry() ? 40.0 : 22.0, spot.coast + fuzz * 8.0);
        Spot.Shore shore = shore(spot, x, z, fuzz);
        BlockState cover = switch (shore) {
            case SAND -> (spot.dune > 0.8 ? Blocks.SAND : wet > 0.3 && ripple(x, z) ? ModBlocks.RIPPLED_SAND.get() : fuzz > 0.42 && roll < 0.75 ? ModBlocks.COQUINA.get() : Blocks.SAND).defaultBlockState();
            case MUD -> (relief.isDry() ? wet > 0.75 ? Blocks.MUD : fuzz > 0.5 ? Blocks.PACKED_MUD : ModBlocks.CRACKED_MUD.get()
                    : fuzz > 0.45 ? Blocks.CLAY : fuzz < -0.45 && wet < 0.4 ? ModBlocks.CRACKED_MUD.get() : Blocks.MUD).defaultBlockState();
            case ROCK -> roll < 0.12 ? Blocks.COBBLESTONE.defaultBlockState() : roll < 0.2 && wet > 0.4 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : fuzz < -0.4 ? Blocks.GRAVEL.defaultBlockState()
                    : BasinRocks.folded(x, top, z, spot.spine);
        };
        coat(x, top, z, shore == Spot.Shore.ROCK ? 3 : 4 + (int) spot.dune, cover);
        if (cover.is(ModBlocks.CRACKED_MUD.get())) {
            coat(x, top - 1, z, 3, Blocks.PACKED_MUD.defaultBlockState());
        }
    }

    /** Lo que trajo la marea, en una línea que sigue la costa: algas, conchas y troncos. Va al final, cuando ya creció todo. */
    private void wrack(Spot spot, int x, int z) {
        double line = 13.0 + noise(x, z, 44.0, 221) * 6.0;
        double off = Math.abs(spot.coast - line);
        double roll = random.nextDouble();
        BlockPos at = new BlockPos(x, spot.feet(), z);
        if (spot.water > 0 || spot.coast < 1.0 || spot.beach < 0.6 || !level.isEmptyBlock(at) || !level.getBlockState(at.below()).isSolid()) {
            return;
        }
        if (off < 1.6 && roll < 0.42 || off < 5.0 && roll < 0.05) {
            level.setBlock(at, ModBlocks.SEAWEED_WRACK.get().defaultBlockState(), 2);
        } else if (off < 9.0 && roll > 0.9965 && spot.shore != Spot.Shore.ROCK) {
            // Un tronco que bajó por el río y quedó varado, siempre apoyado en todo su largo.
            Direction.Axis axis = random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;
            BlockState log = (random.nextInt(3) == 0 ? ModBlocks.CORDAITES_LOG : ModBlocks.LEPIDODENDRON_LOG).get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
            int size = 3 + random.nextInt(5);
            for (int i = 0; i < size; i++) {
                BlockPos next = at.relative(axis, i);
                if (relief.at(next.getX(), next.getZ()).feet() != at.getY() || !level.getBlockState(next).canBeReplaced() || !level.getBlockState(next.below()).isSolid()) {
                    break;
                }
                level.setBlock(next, log, 2);
            }
        } else if (off < 14.0 && roll > 0.985 && spot.shore == Spot.Shore.SAND) {
            // Un puñado de conchas y pedazos de crinoideos.
            coat(x, spot.feet() - 1, z, 1, ModBlocks.COQUINA.get().defaultBlockState());
        }
    }

    // --- la llanura ---

    private void plain(Spot spot, Holder<Biome> biome, int x, int top, int z, double fuzz) {
        double roll = (random.nextDouble() - 0.5) * 0.14;
        Block cover;
        if (relief.isDry()) {
            if (biome.is(ModBiomes.LAST_REFUGE)) {
                double patch = fuzz + roll;
                cover = patch > 0.3 ? Blocks.MOSS_BLOCK : patch > -0.05 ? Blocks.PODZOL : patch > -0.5 ? Blocks.ROOTED_DIRT : Blocks.MUD;
            } else if (EraTrees.burnt(x, z)) {
                double patch = fuzz + roll * 2.0;
                cover = patch > 0.45 ? Blocks.MOSS_BLOCK : patch > -0.05 ? ModBlocks.ASH.get() : patch > -0.4 ? Blocks.COARSE_DIRT : Blocks.ROOTED_DIRT;
            } else {
                // El barro del pantano, seco hace mucho.
                double patch = fuzz + roll;
                cover = !relief.isFirst() ? patch > 0.62 ? Blocks.COARSE_DIRT : patch > -0.42 ? noise(x, z, 5.0, 284) > 0.5 ? Blocks.PACKED_MUD : ModBlocks.CRACKED_MUD.get() : patch > -0.58 ? Blocks.PACKED_MUD : Blocks.MUD
                        : patch > 0.5 ? Blocks.PODZOL : patch > 0.28 ? Blocks.COARSE_DIRT : patch > -0.3 ? spot.wet > 0.3 ? ModBlocks.CRACKED_MUD.get() : Blocks.PACKED_MUD : patch > -0.5 ? Blocks.MUD : Blocks.COARSE_DIRT;
            }
        } else {
            // De lo más seco, el borde del río, a lo más mojado, la turba. Cada paso se mezcla con el siguiente.
            double wet = spot.wet - 0.42 + (Relief.SEA + 1.5 - spot.height) * 0.22 + fuzz * 0.24 + roll - (spot.river < 9.0 ? 0.3 : 0.0);
            // Islas de turba, donde los troncos caídos se fueron juntando.
            boolean island = noise(x, z, 37.0, 203) + noise(x, z, 9.0, 204) * 0.3 + roll > 0.42 && spot.river > 6.0;
            cover = island || wet > 0.34 ? ModBlocks.PEAT.get() : wet > 0.14 ? Blocks.MUD : wet > -0.1 ? Blocks.MOSS_BLOCK : wet > -0.42 ? Blocks.PODZOL : wet > -0.55 ? Blocks.ROOTED_DIRT : Blocks.MOSS_BLOCK;
        }
        coat(x, top, z, 1, cover.defaultBlockState());
        coat(x, top - 1, z, 2, (cover == ModBlocks.PEAT.get() ? cover : relief.isDry() ? Blocks.PACKED_MUD : Blocks.MUD).defaultBlockState());
    }

    // --- las lomas y la cordillera ---

    private void slope(Spot spot, int x, int top, int z, double fuzz) {
        int drop = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            drop = Math.max(drop, spot.feet() - relief.at(x + side.getStepX(), z + side.getStepZ()).feet());
        }
        double long_ = Math.max(1.0E-6, Math.hypot(spot.upX, spot.upZ));
        double above = relief.at(x + (int) Math.round(spot.upX / long_ * 7.0), z + (int) Math.round(spot.upZ / long_ * 7.0)).height - spot.height;
        double roll = random.nextDouble();
        if (spot.boulder) {
            // Un pedazo entero que se cayó de arriba: es todo de la misma piedra, con musgo si cayó hace mucho.
            double kind = noise(x, z, 34.0, 241);
            Block rock = kind > 0.25 ? Blocks.TUFF : kind > -0.2 ? Blocks.ANDESITE : Blocks.COBBLED_DEEPSLATE;
            boolean mossy = spot.height < 150.0 && fuzz > 0.1 && roll < 0.35;
            coat(x, top, z, 6, rock.defaultBlockState());
            if (mossy) {
                coat(x, top, z, 1, Blocks.MOSSY_COBBLESTONE.defaultBlockState());
            }
            return;
        }
        if (spot.scree > 0.3 + fuzz * 0.25) {
            // El pedregal: piedra chica arriba y más grande abajo.
            coat(x, top, z, 3, (roll < 0.34 ? Blocks.GRAVEL : roll < 0.66 ? Blocks.COBBLESTONE : roll < 0.84 ? Blocks.ANDESITE : roll < 0.95 ? Blocks.TUFF : Blocks.MOSSY_COBBLESTONE).defaultBlockState());
            return;
        }
        // Cuanto más alto, menos tierra: primero manchas de roca y arriba de todo, roca pelada.
        double bare = Relief.fade(118.0, 176.0, spot.height + fuzz * 22.0);
        if (drop > 2 || roll * 0.5 + 0.25 < bare) {
            for (int y = top; y > top - drop - 3; y--) {
                if (level.getBlockState(pos.set(x, y, z)).isSolid()) {
                    level.setBlock(pos, BasinRocks.folded(x, y, z, spot.spine), 2);
                }
            }
            if (!relief.isFirst() && spot.height < 205.0 && isCrack(spot, x, z) && fuzz + roll > 0.1) {
                // En las grietas se junta agua y prende el musgo.
                coat(x, top, z, 1, (roll < 0.7 ? Blocks.MOSS_BLOCK : Blocks.MOSSY_COBBLESTONE).defaultBlockState());
            }
            return;
        }
        if (above > 10.0 && spot.height > 92.0 || spot.height > 120.0 && spot.river < 7.0) {
            // Al pie de los paredones se junta la piedra que cae.
            coat(x, top, z, 3, (roll < 0.4 ? Blocks.COBBLESTONE : roll < 0.62 ? Blocks.GRAVEL : roll < 0.8 ? Blocks.ANDESITE : roll < 0.92 ? Blocks.TUFF : Blocks.MOSSY_COBBLESTONE).defaultBlockState());
            return;
        }
        double patch = fuzz + (roll - 0.5) * 0.3 - bare * 0.5;
        Block cover = relief.isDry() && spot.base < 84.0 ? patch > 0.4 ? Blocks.PODZOL : patch > -0.1 ? Blocks.COARSE_DIRT : patch > -0.45 ? Blocks.ROOTED_DIRT : Blocks.PACKED_MUD
                : patch > 0.4 ? Blocks.MOSS_BLOCK : patch > -0.12 ? Blocks.PODZOL : patch > -0.45 ? Blocks.ROOTED_DIRT : Blocks.COARSE_DIRT;
        coat(x, top, z, 1, cover.defaultBlockState());
        coat(x, top - 1, z, 2, Blocks.DIRT.defaultBlockState());
    }

    /** Más bajo que lo que tiene a los dos costados, para un lado o para el otro. */
    private boolean isCrack(Spot spot, int x, int z) {
        double here = spot.height + 0.9;
        return relief.at(x + 2, z).height > here && relief.at(x - 2, z).height > here || relief.at(x, z + 2).height > here && relief.at(x, z - 2).height > here;
    }

    // --- los árboles ---

    /** Donde no crece ningún árbol: el agua que corre, la playa, los claros del pantano y lo alto de la cordillera. */
    static boolean isOpen(Relief relief, BlockPos at) {
        Spot spot = relief.at(at.getX(), at.getZ());
        if (spot.clear || spot.boulder || spot.scree > 0.35 || spot.beach > 0.45 || spot.river < 1.5 && !spot.still) {
            return true;
        }
        if (Sights.isClear(relief, at.getX(), at.getZ())) {
            return true;
        }
        double luck = relief.noise(at.getX() * 7.3, at.getZ() * 7.3, 9.0, 231) * 0.5 + 0.5;
        // Tupido abajo, ralo en el medio y nada arriba.
        if (spot.base > 84.0 && luck < Relief.fade(96.0, 168.0, spot.height)) {
            return true;
        }
        return spot.base < 74.0 && relief.noise(at.getX(), at.getZ(), 120.0, 232) + relief.noise(at.getX(), at.getZ(), 31.0, 233) * 0.25 > 0.36;
    }

    // --- al final de todo ---

    /** Rellena los escalones de un bloque con capas finas, y deja en la playa lo que trajo la marea. No pisa ninguna planta. */
    static void finish(WorldGenLevel level, Relief relief, int startX, int startZ, RandomSource random) {
        ReliefGround ground = new ReliefGround(level, relief, random);
        for (int x = startX - 3; x < startX + 19; x++) {
            for (int z = startZ - 3; z < startZ + 19; z++) {
                ground.settle(x, z);
            }
        }
        if (!relief.isFirst()) {
            ground.blunt(startX, startZ);
        }
        java.util.List<Sights.Sight> sights = new java.util.ArrayList<>(Sights.touching(relief, startX, startZ, startX + 15, startZ + 15));
        sights.removeIf(sight -> !Sights.isAllowed(level.getLevel(), sight));
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                if (!isField(level, x, z) && !Sights.isBusy(sights, x, z)) {
                    ground.wrack(relief.at(x, z), x, z);
                    ground.ease(x, z);
                }
            }
        }
        if (!relief.isFirst()) {
            SightDrawing drawing = new SightDrawing(level, relief, startX, startZ);
            sights.forEach(drawing::draw);
            drawing.scatter(random, sights, (x, z) -> isField(level, x, z));
            ground.tide(startX, startZ);
        }
    }

    /** Una cueva que sale a cielo abierto puede dejar en pie una lámina de piedra entre dos huecos. En la cordillera se la baja. */
    private void blunt(int startX, int startZ) {
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                if (relief.at(x, z).base < 92.0) {
                    continue;
                }
                int top = rock(x, z);
                int keep = Math.min(Math.max(rock(x - 1, z), rock(x + 1, z)), Math.max(rock(x, z - 1), rock(x, z + 1))) + 4;
                if (top > keep) {
                    for (int y = top + 1; y >= keep; y--) {
                        level.setBlock(pos.set(x, y, z), Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    /** El primer hueco arriba de la piedra. */
    private int rock(int x, int z) {
        int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
        while (y > 64) {
            BlockState state = level.getBlockState(pos.set(x, y - 1, z));
            if (state.isSolid() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) {
                break;
            }
            y--;
        }
        return y;
    }

    private static boolean isField(WorldGenLevel level, int x, int z) {
        for (TitanField titan : TitanSites.fields(level.getLevel())) {
            if (titan.far(x, z) < titan.end() + 2.0 || titan.trail(x, z) < 5.0 || Math.abs(titan.track(x, z)) < 7.0) {
                return true;
            }
        }
        return false;
    }

    /** Los charcos de la playa se llenan y se vacían. Solo los cerrados: si tocan el mar o un río, quedan como estaban. */
    private void tide(int startX, int startZ) {
        java.util.Map<Long, Boolean> known = new java.util.HashMap<>();
        for (int x = startX; x < startX + 16; x++) {
            for (int z = startZ; z < startZ + 16; z++) {
                Spot spot = relief.at(x, z);
                if (!spot.pool || spot.water == 0 || !isClosed(x, z, known) || isField(level, x, z)) {
                    continue;
                }
                for (int y = spot.feet(); y < spot.water; y++) {
                    if (level.getBlockState(pos.set(x, y, z)).is(Blocks.WATER)) {
                        level.setBlock(pos, ModBlocks.TIDE_POOL.get().defaultBlockState(), 2);
                        level.scheduleTick(new BlockPos(x, y, z), ModBlocks.TIDE_POOL.get(), 20 + random.nextInt(100));
                    }
                }
            }
        }
    }

    private boolean isClosed(int x, int z, java.util.Map<Long, Boolean> known) {
        Boolean already = known.get((long) x << 32 | z & 0xFFFFFFFFL);
        if (already != null) {
            return already;
        }
        boolean closed = true;
        java.util.Set<Long> seen = new java.util.HashSet<>();
        java.util.ArrayDeque<int[]> next = new java.util.ArrayDeque<>();
        next.add(new int[] {x, z});
        seen.add((long) x << 32 | z & 0xFFFFFFFFL);
        while (!next.isEmpty() && closed) {
            int[] at = next.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int nx = at[0] + side.getStepX();
                int nz = at[1] + side.getStepZ();
                Spot spot = relief.at(nx, nz);
                if (spot.water > 0 && seen.add((long) nx << 32 | nz & 0xFFFFFFFFL)) {
                    // El mismo charco tiene que dar lo mismo desde cualquier chunk: el tope se cuenta desde cada bloque, así que es generoso.
                    closed &= spot.pool && seen.size() < 900;
                    next.add(new int[] {nx, nz});
                }
            }
        }
        for (long key : seen) {
            known.put(key, closed);
        }
        return closed;
    }

    /** Una piedra grande en una ladera queda con el borde en el aire: se le apoya abajo lo que falta. */
    private void settle(int x, int z) {
        Spot spot = relief.at(x, z);
        int feet = spot.feet();
        if (spot.slope < 0.2 || level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) <= feet + 1) {
            return;
        }
        for (int y = feet + 9; y > feet; y--) {
            if (level.getBlockState(pos.set(x, y, z)).is(Blocks.ANDESITE)) {
                for (int down = y - 1; down >= feet && level.getBlockState(pos.set(x, down, z)).canBeReplaced(); down--) {
                    level.setBlock(pos, Blocks.ANDESITE.defaultBlockState(), 2);
                }
                return;
            }
        }
    }

    private void ease(int x, int z) {
        Spot spot = relief.at(x, z);
        int feet = spot.feet();
        if (spot.water > 0 || spot.zone == Spot.Zone.RANGE && spot.height > 130.0) {
            return;
        }
        int near = 9;
        boolean edge = false;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int far = dx * dx + dz * dz;
                if (far == 0 || far > 10) {
                    continue;
                }
                int other = relief.at(x + dx, z + dz).feet();
                if (other == feet + 1) {
                    near = Math.min(near, far);
                } else if (other > feet + 1 && far <= 2) {
                    return;
                }
                edge |= far <= 2 && other < feet;
            }
        }
        int tall = near <= 2 ? 6 : near <= 5 ? 4 : near <= 10 ? 2 : 0;
        // En una ladera pareja cada escalón mide un bloque o dos: alcanza con medio.
        if (tall == 0 || edge && near > 2) {
            return;
        }
        tall = edge ? 4 : tall;
        BlockPos at = new BlockPos(x, feet, z);
        BlockState below = level.getBlockState(at.below());
        Block layer = layer(below);
        if (layer != null && level.isEmptyBlock(at) && level.isEmptyBlock(at.above())) {
            level.setBlock(at, layer.defaultBlockState().setValue(GroundLayerBlock.LAYERS, tall), 2);
        }
    }

    /** De qué es la capa que combina con ese suelo, o nulo si es roca. */
    private static Block layer(BlockState ground) {
        if (ground.is(ModBlocks.PEAT.get())) {
            return ModBlocks.PEAT_LAYER.get();
        }
        if (ground.is(Blocks.MUD) || ground.is(Blocks.CLAY)) {
            return ModBlocks.MUD_LAYER.get();
        }
        if (ground.is(Blocks.PACKED_MUD) || ground.is(ModBlocks.CRACKED_MUD.get())) {
            return ModBlocks.DRY_MUD_LAYER.get();
        }
        if (ground.is(ModBlocks.ASH.get())) {
            return ModBlocks.ASH_LAYER.get();
        }
        if (ground.is(BlockTags.SAND) || ground.is(ModBlocks.RIPPLED_SAND.get()) || ground.is(ModBlocks.COQUINA.get())) {
            return ModBlocks.SAND_LAYER.get();
        }
        return ground.is(BlockTags.DIRT) ? ModBlocks.LITTER_LAYER.get() : null;
    }
}
