package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.TidePoolBlock;
import io.github.yol17.finalera.entity.FallingTree;
import io.github.yol17.finalera.entity.Gnathorhiza;
import io.github.yol17.finalera.entity.Stranded;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.ship.Landing;
import io.github.yol17.finalera.ship.Sources;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ReliefTerrain;
import io.github.yol17.finalera.world.Sights;
import io.github.yol17.finalera.world.Sights.Kind;
import io.github.yol17.finalera.world.Sights.Sight;
import io.github.yol17.finalera.world.TitanField;
import io.github.yol17.finalera.world.TitanSites;
import io.github.yol17.finalera.world.TreeFall;
import io.github.yol17.finalera.world.relief.Relief;
import io.github.yol17.finalera.world.relief.Spot;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Lo que hay para encontrar en el Carbonífero, y lo que se mueve solo: la marea, los rayos del cerro y el árbol que se cae. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class CosasTests {
    /** Paredes de un bloque de ancho y más de seis de alto en lo alto de la cordillera. */
    @GameTest(template = "prueba_vacia", batch = "cosas_filos", timeoutTicks = 6000)
    public static void lasCumbresNoTienenFilos(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            Relief here = ReliefTerrain.of(PasadoTests.past(helper, era));
            for (Relief relief : List.of(here, new Relief(era == Era.QUEMADO, 4), new Relief(era == Era.QUEMADO, 2026))) {
                int side = 700;
                int[][] feet = new int[side][side];
                for (int i = 0; i < side; i++) {
                    for (int j = 0; j < side; j++) {
                        feet[i][j] = relief.at(-2600 + i, 1500 + j).feet();
                    }
                }
                for (int i = 1; i < side - 1; i++) {
                    for (int j = 1; j < side - 1; j++) {
                        int thin = Math.max(feet[i][j] - Math.max(feet[i - 1][j], feet[i + 1][j]), feet[i][j] - Math.max(feet[i][j - 1], feet[i][j + 1]));
                        thin = Math.max(thin, Math.max(feet[i][j] - Math.max(feet[i - 1][j - 1], feet[i + 1][j + 1]), feet[i][j] - Math.max(feet[i - 1][j + 1], feet[i + 1][j - 1])));
                        if (thin > 6 && relief.at(-2600 + i, 1500 + j).base > 92.0) {
                            wrong.add(era.millions + " en " + (-2600 + i) + " " + (1500 + j) + " de " + thin);
                        }
                    }
                }
            }
            // Y en el mundo de verdad, alrededor de la cumbre más alta.
            ServerLevel past = PasadoTests.past(helper, era);
            BlockPos peak = BlockPos.ZERO;
            for (int x = -2600; x <= 2600; x += 26) {
                for (int z = -2700; z <= 3400; z += 26) {
                    if (here.at(x, z).feet() > peak.getY()) {
                        peak = new BlockPos(x, here.at(x, z).feet(), z);
                    }
                }
            }
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    past.getChunk((peak.getX() >> 4) + x, (peak.getZ() >> 4) + z);
                }
            }
            for (int dx = -56; dx <= 56; dx++) {
                for (int dz = -56; dz <= 56; dz++) {
                    BlockPos pos = peak.offset(dx, 0, dz);
                    int top = ground(past, pos);
                    if (top < 130) {
                        continue;
                    }
                    for (Direction way : List.of(Direction.EAST, Direction.SOUTH)) {
                        int thin = top - Math.max(ground(past, pos.relative(way)), ground(past, pos.relative(way, -1)));
                        if (thin > 6) {
                            wrong.add("mundo " + era.millions + " en " + pos.atY(top).toShortString() + " de " + thin);
                        }
                    }
                }
            }
            System.out.println("COSA filos " + era.millions + " cumbre " + peak.toShortString() + ", mal " + wrong.size());
        }
        helper.assertTrue(wrong.isEmpty(), wrong.size() + " filos: " + wrong.subList(0, Math.min(8, wrong.size())));
        helper.succeed();
    }

    private static int ground(ServerLevel level, BlockPos pos) {
        int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ());
        while (y > 60 && (level.getBlockState(pos.atY(y - 1)).is(BlockTags.LOGS) || level.getBlockState(pos.atY(y - 1)).is(BlockTags.LEAVES) || !level.getBlockState(pos.atY(y - 1)).isSolid())) {
            y--;
        }
        return y;
    }

    private static void load(ServerLevel level, BlockPos pos, int reach, boolean on) {
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (on) {
                    level.getChunk((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z);
                }
                level.setChunkForced((pos.getX() >> 4) + x, (pos.getZ() >> 4) + z, on);
            }
        }
    }

    private static int count(ServerLevel level, Sight sight, int up, Block... blocks) {
        int found = 0;
        int reach = sight.kind().reach;
        for (BlockPos pos : BlockPos.betweenClosed(sight.pos().offset(-reach, -8, -reach), sight.pos().offset(reach, up, reach))) {
            BlockState state = level.getBlockState(pos);
            for (Block block : blocks) {
                found += state.is(block) ? 1 : 0;
            }
        }
        return found;
    }

    /** Cada cosa se arma, tiene lo suyo y no derrama agua. */
    @GameTest(template = "prueba_vacia", batch = "cosas_lugares", timeoutTicks = 12000)
    public static void cadaCosaSeArma(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        List<Runnable> later = new ArrayList<>();
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            ServerLevel past = PasadoTests.past(helper, era);
            for (Kind kind : Kind.values()) {
                int forms = kind == Kind.STRANDED ? era == Era.PANTANO ? 3 : 2 : kind == Kind.SLIDE ? 5 : 1;
                for (int form = 0; form < forms; form++) {
                    Sight sight = Sights.nearest(past, kind, forms == 1 ? -1 : form, 0, 0, 5200);
                    boolean expected = era == Era.QUEMADO || kind != Kind.PUDDLE && kind != Kind.ASHEN;
                    if (sight == null) {
                        if (expected) {
                            wrong.add(era.millions + " no hay " + kind + form);
                        }
                        continue;
                    }
                    if (!expected) {
                        wrong.add(era.millions + " no va " + kind);
                    }
                    long start = System.nanoTime();
                    load(past, sight.pos(), 2, true);
                    int found = switch (kind) {
                        case STUMPS -> count(past, sight, 8, ModBlocks.LEPIDODENDRON_LOG.get(), ModBlocks.SIGILLARIA_LOG.get());
                        case STRANDED -> 999;
                        case MOUND -> count(past, sight, 12, ModBlocks.PHYLLOID_ALGAE.get());
                        case TARN -> count(past, sight, 2, Blocks.WATER);
                        case SLIDE -> 30 + count(past, sight, 18, ModBlocks.ANTHRACITE_ORE.get(), ModBlocks.PYRITE_ORE.get(), Blocks.IRON_ORE, Blocks.COPPER_ORE);
                        case SPLIT_TREE -> count(past, sight, 36, ModBlocks.CHARRED_LOG.get(), ModBlocks.CORDAITES_LOG.get());
                        case LOG_PILE -> count(past, sight, 14, ModBlocks.LEPIDODENDRON_LOG.get(), ModBlocks.SIGILLARIA_LOG.get(), ModBlocks.CORDAITES_LOG.get(), ModBlocks.WALCHIA_LOG.get());
                        case BRIDGE -> count(past, sight, 4, ModBlocks.LEPIDODENDRON_LOG.get(), ModBlocks.SIGILLARIA_LOG.get());
                        case BURN -> 20 + count(past, sight, 14, ModBlocks.CHARRED_LOG.get());
                        case PUDDLE -> 20 + count(past, sight, 3, Blocks.WATER);
                        case ASHEN -> count(past, sight, 16, ModBlocks.ASHEN_LOG.get());
                    };
                    System.out.println("COSA " + era.millions + " " + sight + ": " + found + " bloques, " + (System.nanoTime() - start) / 1000000 + " ms");
                    if (found < 40) {
                        wrong.add(era.millions + " " + kind + form + " quedó con " + found + " en " + sight.pos().toShortString());
                    }
                    if (kind == Kind.TARN || kind == Kind.PUDDLE) {
                        int open = 0;
                        for (BlockPos pos : BlockPos.betweenClosed(sight.pos().offset(-15, -6, -15), sight.pos().offset(15, 0, 15))) {
                            if (past.getBlockState(pos).is(Blocks.WATER)) {
                                for (Direction side : List.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST, Direction.DOWN)) {
                                    BlockState next = past.getBlockState(pos.relative(side));
                                    open += next.isSolid() || !next.getFluidState().isEmpty() ? 0 : 1;
                                }
                            }
                        }
                        if (open > 0) {
                            wrong.add(era.millions + " " + kind + " se vuelca por " + open + " lados en " + sight.pos().toShortString());
                        }
                    }
                    if (kind == Kind.BRIDGE) {
                        int step = bridge(past, sight);
                        if (step > 1) {
                            wrong.add(era.millions + " el puente tiene un salto de " + step + " en " + sight.pos().toShortString());
                        }
                    }
                    if (kind == Kind.LOG_PILE) {
                        boolean turned = sight.turn() > 1.0;
                        int blocked = 0;
                        for (int i = -8; i <= 8; i++) {
                            for (int y = 0; y < 2; y++) {
                                blocked += past.getBlockState(sight.pos().offset(turned ? -1 : i, y, turned ? i : -1)).isSolid() ? 1 : 0;
                            }
                        }
                        if (blocked > 0) {
                            wrong.add(era.millions + " el pasillo de los troncos está tapado en " + sight.pos().toShortString());
                        }
                    }
                    later.add(() -> {
                        Map<String, Integer> who = new TreeMap<>();
                        for (Entity entity : past.getEntitiesOfClass(Entity.class, new AABB(sight.pos()).inflate(sight.kind().reach + 3.0, 10.0, sight.kind().reach + 3.0))) {
                            who.merge(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath(), 1, Integer::sum);
                        }
                        System.out.println("COSA " + era.millions + " " + sight.kind() + sight.form() + " con " + who);
                        if (sight.kind() == Kind.STRANDED && !who.containsKey("stranded")) {
                            wrong.add(era.millions + " no apareció el varado de " + sight.pos().toShortString());
                        }
                        if (sight.kind() == Kind.PUDDLE && who.getOrDefault("diplocaulus", 0) + who.getOrDefault("actiobates", 0) < 3) {
                            wrong.add(era.millions + " el charco quedó sin anfibios: " + who);
                        }
                        load(past, sight.pos(), 2, false);
                    });
                }
            }
        }
        helper.runAfterDelay(100, () -> {
            later.forEach(Runnable::run);
            helper.assertTrue(wrong.isEmpty(), wrong.toString());
            helper.succeed();
        });
    }

    /** El escalón más alto caminando por el medio del tronco, de una orilla a la otra. */
    private static int bridge(ServerLevel past, Sight sight) {
        int most = 0;
        int before = Integer.MIN_VALUE;
        for (double i = -sight.size() - 7.0; i <= sight.size() + 7.0; i += 0.5) {
            BlockPos pos = BlockPos.containing(sight.pos().getX() + 0.5 + Math.cos(sight.turn()) * i, sight.pos().getY() + 4, sight.pos().getZ() + 0.5 + Math.sin(sight.turn()) * i);
            while (!past.getBlockState(pos.below()).isSolid() && pos.getY() > sight.pos().getY() - 6) {
                pos = pos.below();
            }
            most = before == Integer.MIN_VALUE || Math.abs(i) > sight.size() + 6.0 ? most : Math.max(most, Math.abs(pos.getY() - before));
            before = pos.getY();
        }
        return most;
    }

    /** Ni en los campos de los titanes, ni donde cae la máquina, ni donde se cargan las celdas; y no están todas amontonadas. */
    @GameTest(template = "prueba_vacia", batch = "cosas_libres", timeoutTicks = 12000)
    public static void noPisanLosLugaresImportantes(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            ServerLevel past = PasadoTests.past(helper, era);
            Relief relief = ReliefTerrain.of(past);
            for (TitanField field : TitanSites.fields(past)) {
                int reach = (int) field.end() + 10;
                int cx = field.center.getX();
                int cz = field.center.getZ();
                for (Sight sight : Sights.touching(relief, cx - reach, cz - reach, cx + reach, cz + reach)) {
                    if (Sights.isAllowed(past, sight) && field.far(sight.pos().getX(), sight.pos().getZ()) < field.end() + sight.kind().reach) {
                        wrong.add(era.millions + " " + sight + " adentro de un campo");
                    }
                }
            }
            // Aunque se busque justo arriba de una, el lugar elegido queda afuera.
            Sight pile = Sights.nearest(past, Kind.LOG_PILE, -1, 300, 300, 3000);
            load(past, pile.pos(), 4, true);
            BlockPos landing = Landing.find(past, pile.pos(), 12, null);
            if (Sights.isNear(past, landing, 12)) {
                wrong.add(era.millions + " la máquina baja sobre " + pile);
            }
            load(past, pile.pos(), 4, false);
            int tall = 0;
            List<Sight> all = Sights.touching(relief, -2000, -2000, 2000, 2000);
            for (Sight a : all) {
                for (Sight b : all) {
                    tall += a != b && a.kind() != Kind.MOUND && b.kind() != Kind.MOUND && a.far(b.pos().getX(), b.pos().getZ()) < 48.0 ? 1 : 0;
                }
            }
            System.out.println("COSA " + era.millions + " total " + all.size() + ", pegadas " + tall);
            if (tall > 0) {
                wrong.add(era.millions + " hay " + tall + " pegadas");
            }
        }
        helper.assertTrue(wrong.isEmpty(), wrong.toString());
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "cosas_marea", timeoutTicks = 6000)
    public static void laMareaSoloMueveLosCharcos(GameTestHelper helper) {
        int low = 9;
        int high = -1;
        int before = TidePoolBlock.tide(0);
        for (int time = 0; time < TidePoolBlock.CYCLE * 2; time += 20) {
            int now = TidePoolBlock.tide(time);
            helper.assertTrue(Math.abs(now - before) <= 1, "La marea salta");
            low = Math.min(low, now);
            high = Math.max(high, now);
            before = now;
        }
        helper.assertTrue(low == 0 && high == 8, "La marea va de " + low + " a " + high);
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        Relief relief = ReliefTerrain.of(past);
        int pools = 0;
        int spots = 0;
        List<BlockPos> some = new ArrayList<>();
        for (int i = 0; i < 60000 && pools < 200 && spots < 24; i++) {
            int x = (int) (Math.cos(i * 2.39996) * Math.sqrt(i) * 14.0);
            int z = (int) (Math.sin(i * 2.39996) * Math.sqrt(i) * 14.0);
            if (!relief.at(x, z).pool) {
                continue;
            }
            spots++;
            past.getChunk(x >> 4, z >> 4);
            for (int dx = 0; dx < 16; dx++) {
                for (int dz = 0; dz < 16; dz++) {
                    BlockPos pos = new BlockPos((x & ~15) + dx, Relief.SEA - 1, (z & ~15) + dz);
                    Spot spot = relief.at(pos.getX(), pos.getZ());
                    if (!past.getBlockState(pos).is(ModBlocks.TIDE_POOL.get())) {
                        continue;
                    }
                    pools++;
                    some.add(pos);
                    helper.assertTrue(spot.coast > 0.0 && spot.river > 0.0, "La marea mueve el agua del mar en " + pos.toShortString());
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        if (past.hasChunkAt(pos.relative(side))) {
                            helper.assertFalse(past.getBlockState(pos.relative(side)).is(Blocks.WATER), "Un charco toca agua quieta en " + pos.toShortString());
                        }
                    }
                }
            }
        }
        System.out.println("COSA marea: " + pools + " bloques en " + spots + " lugares");
        helper.assertTrue(pools > 20, "Casi no hay charcos: " + pools);
        BlockPos pos = some.getFirst();
        int goal = TidePoolBlock.tide(past.getGameTime());
        past.setBlock(pos, ModBlocks.TIDE_POOL.get().defaultBlockState().setValue(TidePoolBlock.WATER, goal > 4 ? goal - 2 : goal + 2), 2);
        past.getBlockState(pos).tick(past, pos, past.random);
        int next = past.getBlockState(pos).getValue(TidePoolBlock.WATER);
        helper.assertTrue(next == (goal > 4 ? goal - 1 : goal + 1), "El charco no se mueve de a poco: " + next + " hacia " + goal);
        helper.assertTrue(past.getBlockState(pos).getFluidState().getAmount() == next, "El agua no acompaña");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "cosas_varados", timeoutTicks = 200)
    public static void elVaradoSeAprovechaUnaVez(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (Stranded.Kind kind : Stranded.Kind.values()) {
            Stranded stranded = ModEntities.STRANDED.get().create(level);
            stranded.setKind(kind);
            stranded.moveTo(helper.absoluteVec(new net.minecraft.world.phys.Vec3(2.5, 2.0, 2.5)));
            level.addFreshEntity(stranded);
            helper.assertFalse(((Entity) stranded) instanceof LivingEntity, "Un muerto no puede dar sangre");
            List<ItemStack> drops = List.of();
            for (int i = 0; i < 3; i++) {
                stranded.hurt(level.damageSources().playerAttack(player), 1.0F);
            }
            helper.assertFalse(stranded.isRemoved(), "Se deshizo enseguida");
            drops = stranded.harvest(level.damageSources().playerAttack(player), player);
            System.out.println("COSA varado " + kind + " suelta " + drops);
            helper.assertTrue(stranded.isRemoved(), "Queda para sacarle de nuevo");
            helper.assertTrue(!drops.isEmpty(), kind + " no suelta nada");
            helper.assertTrue(drops.stream().noneMatch(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath().contains("dna")), "Da ADN");
            helper.assertFalse(stranded.hurt(level.damageSources().playerAttack(player), 1.0F), "Se le puede pegar después de deshecho");
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "cosas_cueva_pez", timeoutTicks = 200)
    public static void cavandoSaleUnPezVivo(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlock(pos, ModBlocks.LUNGFISH_BURROW.get().defaultBlockState(), 3);
        level.destroyBlock(pos, true);
        helper.runAfterDelay(5, () -> {
            List<Gnathorhiza> fish = level.getEntitiesOfClass(Gnathorhiza.class, new AABB(pos).inflate(4.0));
            helper.assertTrue(fish.size() == 1 && fish.getFirst().isAlive(), "No salió el pez: " + fish.size());
            fish.forEach(Entity::discard);
            helper.succeed();
        });
    }

    /** Sin nadie cerca, nada; al llegar avisa tres segundos y después cae un rayo cada setenta ticks, como antes. */
    @GameTest(template = "prueba_vacia", batch = "cosas_rayos", timeoutTicks = 200)
    public static void losRayosEsperanAQueHayaAlguien(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos focus = helper.absolutePos(new BlockPos(2, 60, 2));
        for (int i = 0; i < 400; i++) {
            helper.assertFalse(Sources.storm(level, focus, false), "Cae un rayo sin nadie cerca");
        }
        for (int round = 0; round < 2; round++) {
            List<Integer> strikes = new ArrayList<>();
            for (int i = 1; i <= 60 + 70 * 3; i++) {
                if (Sources.storm(level, focus, true)) {
                    strikes.add(i);
                }
            }
            helper.assertTrue(strikes.equals(List.of(60, 130, 200, 270)), "Los rayos caen en " + strikes);
            helper.assertTrue(Sources.isAwake(level, focus), "No figura despierto");
            Sources.storm(level, focus, false);
            helper.assertFalse(Sources.isAwake(level, focus), "Sigue después de que se fue");
        }
        helper.succeed();
    }

    /** Se cae uno natural entero y queda acostado; con algo construido al lado o en el camino, no. */
    @GameTest(template = "prueba_vacia", batch = "cosas_arbol", timeoutTicks = 12000)
    public static void soloSeCaenArbolesNaturales(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        Relief relief = ReliefTerrain.of(past);
        int trunks = 0;
        int whole = 0;
        BlockPos foot = null;
        List<FallingTree.Piece> pieces = null;
        double way = 0.0;
        for (int i = 0; i < 60 && (foot == null || trunks < 150); i++) {
            int x = (int) (Math.cos(i * 2.39996) * Math.sqrt(i) * 90.0);
            int z = (int) (Math.sin(i * 2.39996) * Math.sqrt(i) * 90.0);
            Spot spot = relief.at(x, z);
            if (spot.base > 90.0 || spot.coast < 200.0 || spot.water > 0) {
                continue;
            }
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    past.getChunk((x >> 4) + dx, (z >> 4) + dz);
                }
            }
            for (int j = 0; j < 400; j++) {
                BlockPos at = past.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(x + j % 20, 0, z + j / 20)).below();
                if (!past.getBlockState(at).is(BlockTags.LOGS)) {
                    continue;
                }
                at = TreeFall.foot(past, at);
                trunks++;
                List<FallingTree.Piece> found = TreeFall.tree(past, at);
                whole += found == null ? 0 : 1;
                for (int k = 0; k < 8 && found != null && foot == null; k++) {
                    way = k * Math.PI / 4.0;
                    foot = TreeFall.isFree(past, at, found, way) ? at : null;
                    pieces = found;
                }
            }
        }
        System.out.println("COSA árbol: de " + trunks + " troncos, " + whole + " enteros; uno en " + foot);
        helper.assertTrue(whole * 12 > trunks, "Casi ningún árbol sirve: " + whole + " de " + trunks);
        helper.assertTrue(foot != null, "No se puede caer ninguno: " + trunks + " troncos, " + whole + " enteros");
        // Una tabla al costado del camino alcanza para que no caiga.
        BlockPos built = BlockPos.containing(foot.getX() + 0.5 + Math.cos(way) * 6.0, 0.0, foot.getZ() + 0.5 + Math.sin(way) * 6.0);
        built = past.getHeightmapPos(Heightmap.Types.OCEAN_FLOOR, built);
        BlockState old = past.getBlockState(built);
        past.setBlock(built, Blocks.OAK_PLANKS.defaultBlockState(), 2);
        helper.assertFalse(TreeFall.isFree(past, foot, pieces, way), "Cae sobre algo construido");
        past.setBlock(built, old, 2);
        // Y una antorcha en el tronco también.
        BlockPos side = foot.above(2).west();
        while (past.getBlockState(side).is(BlockTags.LOGS)) {
            side = side.west();
        }
        old = past.getBlockState(side);
        past.setBlock(side, Blocks.OAK_PLANKS.defaultBlockState(), 2);
        helper.assertTrue(TreeFall.tree(past, foot) == null, "Cae uno que forma parte de una construcción");
        past.setBlock(side, old, 2);
        helper.assertTrue(TreeFall.lift(past, foot, pieces), "No se pudo levantar");
        for (FallingTree.Piece piece : pieces) {
            helper.assertFalse(past.getBlockState(foot.offset(piece.at())).is(BlockTags.LOGS), "Quedó un pedazo en el aire");
        }
        helper.assertTrue(past.getBlockState(foot).is(BlockTags.LOGS), "No quedó el tocón");
        int laid = TreeFall.land(past, foot, pieces, way);
        System.out.println("COSA árbol acostado con " + laid + " troncos de " + pieces.size() + " pedazos");
        helper.assertTrue(laid >= 5, "Casi no quedó tronco en el suelo: " + laid);
        helper.succeed();
    }
}
