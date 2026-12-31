package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.FormationBlock;
import io.github.yol17.finalera.block.VivianiteBlock;
import io.github.yol17.finalera.block.entity.DnaExtractorBlockEntity;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.CaveLight;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Minerales y formaciones de las cuevas del Carbonífero. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class CuevasTests {
    private static final BlockPos POS = new BlockPos(2, 3, 2);
    private static final int REACH = 40;

    private static List<Block> own() {
        return List.of(ModBlocks.SIDERITE_NODULE.get(), ModBlocks.PYRITE_ORE.get(), ModBlocks.ANTHRACITE_ORE.get(), ModBlocks.IRIDESCENT_ANTHRACITE.get(), ModBlocks.CLINKER.get(),
                ModBlocks.VIVIANITE.get(), ModBlocks.PYRITE_SUN.get(), ModBlocks.CAVE_PEARLS.get(), ModBlocks.SULFUR_CRUST.get(), ModBlocks.SAL_AMMONIAC.get(), ModBlocks.VEIN_QUARTZ.get(),
                ModBlocks.GYPSUM_FLOWER.get(), ModBlocks.STALACTITE.get(), ModBlocks.CAVE_COLUMN.get(), ModBlocks.STONE_CURTAIN.get());
    }

    private static Map<Block, Integer> count(GameTestHelper helper, ResourceKey<Biome> key) {
        ServerLevel past = PasadoTests.past(helper, Era.with(key));
        BlockPos center = PasadoTests.find(helper, past, key);
        Map<Block, Integer> count = new HashMap<>();
        for (BlockPos column : BlockPos.betweenClosed(center.getX() - REACH, 64, center.getZ() - REACH, center.getX() + REACH - 1, 64, center.getZ() + REACH - 1)) {
            // El borde entre biomas es irregular: se cuentan las columnas que están bien adentro.
            if (!past.getBiome(column).is(key) || List.of(column.east(12), column.west(12), column.south(12), column.north(12)).stream().anyMatch(side -> !past.getBiome(side).is(key))) {
                continue;
            }
            for (int y = -60; y <= 180; y++) {
                BlockState state = past.getBlockState(column.atY(y));
                // Las cavernas grandes traen lo suyo a cualquier roca: tienen su propia prueba.
                if (!state.isAir() && !(own().contains(state.getBlock()) && inCavern(past, column.atY(y)))) {
                    count.merge(state.getBlock(), 1, Integer::sum);
                }
            }
        }
        StringBuilder report = new StringBuilder("BIOMA cuevas " + key.location().getPath() + " " + center.toShortString());
        own().forEach(block -> report.append(' ').append(BuiltInRegistries.BLOCK.getKey(block).getPath()).append('=').append(count.getOrDefault(block, 0)));
        for (Block block : List.of(Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.RAW_IRON_BLOCK, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE, Blocks.COAL_ORE, Blocks.COPPER_ORE)) {
            report.append(' ').append(BuiltInRegistries.BLOCK.getKey(block).getPath()).append('=').append(count.getOrDefault(block, 0));
        }
        System.out.println(report);
        return count;
    }

    private static boolean inCavern(ServerLevel past, BlockPos pos) {
        Era era = Era.of(past.dimension());
        return era != null && io.github.yol17.finalera.world.PaleoMap.covers(era) && io.github.yol17.finalera.world.CaveSites.touching(past, pos.getX() & ~15, pos.getZ() & ~15).stream()
                .anyMatch(site -> site.kind.isCavern() && Math.abs(pos.getY() - site.heart.getY()) < 20 && Math.hypot(pos.getX() - site.heart.getX(), pos.getZ() - site.heart.getZ()) < site.kind.reach);
    }

    private static void has(GameTestHelper helper, ResourceKey<Biome> key, Map<Block, Integer> count, Map<Block, Integer> wanted) {
        for (Block block : own()) {
            int found = count.getOrDefault(block, 0);
            int least = wanted.getOrDefault(block, 0);
            helper.assertTrue(wanted.containsKey(block) ? found >= least : found == 0, key.location().getPath() + ": hay " + found + " de " + block + " y se esperaba " + (wanted.containsKey(block) ? "al menos " + least : "nada"));
        }
    }

    private static Map<Block, Integer> basin(boolean burnt) {
        Map<Block, Integer> wanted = new HashMap<>(Map.of(ModBlocks.SIDERITE_NODULE.get(), 300, ModBlocks.PYRITE_ORE.get(), 40, ModBlocks.PYRITE_SUN.get(), 3, ModBlocks.VIVIANITE.get(), 3,
                ModBlocks.STALACTITE.get(), 20, ModBlocks.CAVE_COLUMN.get(), 3, ModBlocks.STONE_CURTAIN.get(), 3, ModBlocks.CAVE_PEARLS.get(), 2, ModBlocks.GYPSUM_FLOWER.get(), 2));
        if (burnt) {
            wanted.putAll(Map.of(ModBlocks.CLINKER.get(), 200, ModBlocks.SULFUR_CRUST.get(), 0, ModBlocks.SAL_AMMONIAC.get(), 0));
        }
        return wanted;
    }

    @GameTest(template = "prueba_vacia", batch = "cuevas", timeoutTicks = 12000)
    public static void cadaMineralDondeVa(GameTestHelper helper) {
        Map<Block, Integer> range = Map.of(ModBlocks.ANTHRACITE_ORE.get(), 500, ModBlocks.IRIDESCENT_ANTHRACITE.get(), 15, ModBlocks.VEIN_QUARTZ.get(), 5);
        Map<ResourceKey<Biome>, Map<Block, Integer>> plan = new java.util.LinkedHashMap<>();
        plan.put(ModBiomes.COAL_SWAMP, basin(false));
        plan.put(ModBiomes.PANGEA_RANGE, range);
        plan.put(ModBiomes.BURNT_UPLAND, basin(true));
        plan.put(ModBiomes.PANGEA_RANGE_305, range);
        Map<ResourceKey<Biome>, Map<Block, Integer>> counts = new java.util.LinkedHashMap<>();
        plan.keySet().forEach(key -> counts.put(key, count(helper, key)));
        // En las demás épocas, nada de esto; y ahí el hierro sigue como siempre.
        Map<Block, Integer> later = count(helper, ModBiomes.KAWAS_FOREST);
        has(helper, ModBiomes.KAWAS_FOREST, later, Map.of());
        helper.assertTrue(later.getOrDefault(Blocks.DEEPSLATE_IRON_ORE, 0) > 0, "Se perdió el hierro de las otras épocas");
        plan.forEach((key, wanted) -> {
            for (Block gone : List.of(Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.RAW_IRON_BLOCK, Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE)) {
                helper.assertTrue(counts.get(key).getOrDefault(gone, 0) == 0, "Hay " + gone + " en " + key.location().getPath());
            }
            has(helper, key, counts.get(key), wanted);
        });
        helper.succeed();
    }

    /** Algo que sostiene una planta o la planta misma: no es techo de cueva. Va aparte de lo que usa el generador, para no repetir sus errores. */
    private static boolean isRock(BlockState state) {
        return state.blocksMotion() && !state.is(net.minecraft.tags.BlockTags.LOGS) && !state.is(net.minecraft.tags.BlockTags.LEAVES) && !state.is(io.github.yol17.finalera.registry.ModTags.FORMATIONS)
                && !state.is(ModBlocks.PSARONIUS_TRUNK.get()) && !state.is(ModBlocks.PSARONIUS_CROWN.get()) && !state.is(ModBlocks.CALAMITES.get()) && !state.is(ModBlocks.TREE_FERN.get());
    }

    /** Ninguna formación a cielo abierto ni con solo un árbol encima. */
    @GameTest(template = "prueba_vacia", batch = "cuevas_cielo", timeoutTicks = 12000)
    public static void lasFormacionesSoloEstanBajoTierra(GameTestHelper helper) {
        StringBuilder wrong = new StringBuilder();
        for (ResourceKey<Biome> key : List.of(ModBiomes.COAL_SWAMP, ModBiomes.CALAMITES_MARSH, ModBiomes.PANGEA_RANGE, ModBiomes.BURNT_UPLAND, ModBiomes.LAST_REFUGE)) {
            ServerLevel past = PasadoTests.past(helper, Era.with(key));
            BlockPos center = PasadoTests.find(helper, past, key);
            int reach = key == ModBiomes.COAL_SWAMP ? 104 : 48;
            int under = 0;
            int outside = 0;
            for (BlockPos column : BlockPos.betweenClosed(center.getX() - reach, 0, center.getZ() - reach, center.getX() + reach - 1, 0, center.getZ() + reach - 1)) {
                boolean roof = false;
                // Pidiendo el chunk, que si no está generado el mundo contesta que no hay nada.
                for (int y = past.getChunk(column).getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, column.getX() & 15, column.getZ() & 15); y > 20; y--) {
                    BlockState state = past.getBlockState(column.atY(y));
                    roof |= isRock(state);
                    // La tornasolada es una roca de la veta, no algo que crece en el aire.
                    if (state.is(io.github.yol17.finalera.registry.ModTags.FORMATIONS) && !state.is(ModBlocks.IRIDESCENT_ANTHRACITE.get())) {
                        if (roof) {
                            under++;
                        } else if (outside++ < 3) {
                            wrong.append(' ').append(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()).append(" en ").append(column.atY(y).toShortString()).append(';');
                        }
                    }
                }
            }
            System.out.println("BIOMA cielo " + key.location().getPath() + ": bajo tierra " + under + ", afuera " + outside);
            helper.assertTrue(under > 0, "No quedó ninguna formación en " + key.location().getPath());
        }
        helper.assertTrue(wrong.isEmpty(), "Formaciones de cueva afuera:" + wrong);
        helper.succeed();
    }

    /** Los huesos enterrados aparecen, son raros, y su vivianita está a oscuras y transparente. */
    @GameTest(template = "prueba_vacia", batch = "cuevas_huesos", timeoutTicks = 12000)
    public static void losHuesosEnterradosEstanTapados(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        BlockPos center = PasadoTests.find(helper, past, ModBiomes.COAL_SWAMP);
        java.util.Set<BlockPos> places = new java.util.HashSet<>();
        int crystals = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.getX() - 128, 58, center.getZ() - 128, center.getX() + 127, 110, center.getZ() + 127)) {
            if (past.getBlockState(pos).is(ModBlocks.VIVIANITE.get()) && past.getBlockState(pos.below()).is(Blocks.BONE_BLOCK) && past.getBlockState(pos.above()).is(ModBlocks.PEAT.get())) {
                helper.assertTrue(past.getBlockState(pos.above(2)).is(ModBlocks.PEAT.get()), "Tapa de un solo bloque en " + pos.toShortString());
                helper.assertTrue(past.getBlockState(pos).getValue(VivianiteBlock.TONE) == 0, "Ya está azul en " + pos.toShortString());
                crystals++;
                if (places.stream().noneMatch(other -> other.closerThan(pos, 6.0))) {
                    places.add(pos.immutable());
                }
            }
        }
        System.out.println("BIOMA huesos enterrados: " + places.size() + " lugares y " + crystals + " cristales en 256x256, por ejemplo " + places.stream().limit(3).map(BlockPos::toShortString).toList());
        helper.assertTrue(!places.isEmpty() && places.size() <= 24, "Lugares con huesos enterrados: " + places.size());
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "cuevas_destapar", timeoutTicks = 500, skyAccess = false)
    public static void alDestaparlosSePonenAzules(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-3, 1, -3), new BlockPos(7, 7, 7))) {
            helper.setBlock(pos, ModBlocks.PEAT.get());
        }
        ServerLevel level = helper.getLevel();
        BlockPos top = helper.absolutePos(new BlockPos(2, 7, 2));
        helper.assertTrue(io.github.yol17.finalera.world.BuriedBonesFeature.bury(level, net.minecraft.util.RandomSource.create(7L), top), "No enterró nada");
        BlockPos crystal = BlockPos.betweenClosedStream(top.offset(-3, -4, -3), top.offset(3, 0, 3)).filter(pos -> level.getBlockState(pos).is(ModBlocks.VIVIANITE.get())).map(BlockPos::immutable).findFirst().orElseThrow();
        helper.setBlock(new BlockPos(2, 8, 2), ModBlocks.AMBER_LANTERN.get());
        // La luz se calcula en otro hilo: con la máquina cargada, tarda.
        helper.runAfterDelay(160, () -> {
            for (int i = 0; i < 4; i++) {
                CaveLight.expose(level, crystal);
            }
            helper.assertTrue(level.getBlockState(crystal).getValue(VivianiteBlock.TONE) == 0, "Se puso azul tapada");
            for (int y = crystal.getY() + 1; y <= top.getY(); y++) {
                level.setBlockAndUpdate(crystal.atY(y), Blocks.AIR.defaultBlockState());
            }
            level.setBlockAndUpdate(crystal.atY(top.getY() + 1), ModBlocks.AMBER_LANTERN.get().defaultBlockState());
        });
        helper.runAfterDelay(320, () -> {
            for (int i = 0; i < 4; i++) {
                CaveLight.expose(level, crystal);
            }
            helper.assertTrue(level.getBlockState(crystal).getValue(VivianiteBlock.TONE) == VivianiteBlock.DEEPEST, "No se puso azul destapada");
            helper.succeed();
        });
    }

    private static boolean drops(GameTestHelper helper, BlockState state, Item tool, Item wanted) {
        return Block.getDrops(state, helper.getLevel(), helper.absolutePos(POS), null, helper.makeMockPlayer(GameType.SURVIVAL), new ItemStack(tool)).stream().anyMatch(stack -> stack.is(wanted));
    }

    @GameTest(template = "prueba_vacia")
    public static void elCincelSacaEnteroLoQueElPicoRompe(GameTestHelper helper) {
        for (Block block : List.of(ModBlocks.VIVIANITE.get(), ModBlocks.PYRITE_SUN.get(), ModBlocks.CAVE_PEARLS.get(), ModBlocks.SULFUR_CRUST.get(), ModBlocks.SAL_AMMONIAC.get(), ModBlocks.VEIN_QUARTZ.get(),
                ModBlocks.GYPSUM_FLOWER.get(), ModBlocks.STALACTITE.get(), ModBlocks.CAVE_COLUMN.get(), ModBlocks.STONE_CURTAIN.get(), ModBlocks.IRIDESCENT_ANTHRACITE.get())) {
            helper.assertTrue(drops(helper, block.defaultBlockState(), ModItems.CHISEL.get(), block.asItem()), "Con cincel no sale " + block);
            helper.assertFalse(drops(helper, block.defaultBlockState(), Items.IRON_PICKAXE, block.asItem()), "Con pico sale entero " + block);
            helper.assertTrue(block.defaultBlockState().getLightEmission() == 0, "Brilla solo " + block);
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void laAntracitaPidePicoDeQuitina(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.ANTHRACITE_ORE.get());
        BlockPos pos = helper.absolutePos(POS);
        BlockState ore = helper.getBlockState(POS);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (Item pick : List.of(Items.STONE_PICKAXE, Items.IRON_PICKAXE, Items.DIAMOND_PICKAXE, ModItems.CHITIN_PICKAXE.get(), ModItems.BLACK_CHITIN_PICKAXE.get())) {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(pick));
            boolean works = pick == ModItems.CHITIN_PICKAXE.get() || pick == ModItems.BLACK_CHITIN_PICKAXE.get();
            helper.assertTrue(ore.canHarvestBlock(helper.getLevel(), pos, player) == works, "Mal el pico " + pick);
        }
        helper.assertTrue(drops(helper, ore, ModItems.CHITIN_PICKAXE.get(), ModItems.ANTHRACITE.get()), "No da antracita");
        int anthracite = new ItemStack(ModItems.ANTHRACITE.get()).getBurnTime(RecipeType.SMELTING);
        helper.assertTrue(anthracite >= 4 * new ItemStack(Items.COAL).getBurnTime(RecipeType.SMELTING), "Rinde poco: " + anthracite);
        helper.succeed();
    }

    /** Sin hierro común, el hierro sale de la siderita, que se saca con un pico de piedra y se funde solo en la cámara de antracita. */
    @GameTest(template = "prueba_vacia")
    public static void laSideritaDaHierro(GameTestHelper helper) {
        BlockState nodule = ModBlocks.SIDERITE_NODULE.get().defaultBlockState();
        helper.assertTrue(new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(nodule) && !new ItemStack(Items.WOODEN_PICKAXE).isCorrectToolForDrops(nodule), "No va con pico de piedra");
        helper.assertTrue(drops(helper, nodule, Items.STONE_PICKAXE, ModItems.SIDERITE.get()), "La bocha no da siderita");
        for (RecipeType<? extends net.minecraft.world.item.crafting.AbstractCookingRecipe> type : List.of(RecipeType.SMELTING, RecipeType.BLASTING)) {
            for (Item ore : List.of(ModItems.SIDERITE.get(), ModItems.ROASTED_SIDERITE.get(), ModBlocks.SIDERITE_NODULE.get().asItem())) {
                helper.assertTrue(helper.getLevel().getRecipeManager().getRecipeFor(type, new SingleRecipeInput(new ItemStack(ore)), helper.getLevel()).isEmpty(), ore + " se funde en " + type);
            }
        }
        var smelt = io.github.yol17.finalera.ship.Smelt.find(2, new ItemStack(ModItems.SIDERITE.get()), ItemStack.EMPTY);
        helper.assertTrue(smelt != null && smelt.result().apply(new ItemStack(ModItems.SIDERITE.get())).is(Items.IRON_INGOT), "La cámara de antracita no da hierro");
        int perfect = 0;
        for (int i = 0; i < 1000; i++) {
            perfect += drops(helper, nodule, Items.STONE_PICKAXE, ModItems.PERFECT_FOSSIL.get()) ? 1 : 0;
        }
        helper.assertTrue(perfect > 20 && perfect < 120, "Fósiles perfectos en mil bochas: " + perfect);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia")
    public static void unFosilPerfectoDaUnaMuestraEntera(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.DNA_EXTRACTOR.get());
        DnaExtractorBlockEntity machine = helper.getBlockEntity(POS);
        helper.assertTrue(machine.insert(new ItemStack(ModItems.AMBER.get())) && machine.insert(new ItemStack(ModItems.PERFECT_FOSSIL.get())), "No aceptó el fósil");
        for (int t = 0; t < DnaExtractorBlockEntity.PROCESS_TICKS; t++) {
            DnaExtractorBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(POS), machine.getBlockState(), machine);
        }
        List<ItemEntity> found = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(POS)).inflate(3.0), item -> item.getItem().is(ModItems.ANCIENT_DNA.get()));
        helper.assertTrue(found.size() == 1 && found.getFirst().getItem().has(ModDataComponents.ANIMAL.get()), "Muestras: " + found);
        helper.succeed();
    }

    /** Un cuarto cerrado con un cristal en el medio. */
    private static void darkRoom(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(POS.offset(-2, -1, -2), POS.offset(2, 3, 2))) {
            boolean wall = Math.abs(pos.getX() - POS.getX()) == 2 || Math.abs(pos.getZ() - POS.getZ()) == 2 || pos.getY() == POS.getY() - 1 || pos.getY() == POS.getY() + 3;
            helper.setBlock(pos, wall ? Blocks.STONE : Blocks.AIR);
        }
        helper.setBlock(POS, ModBlocks.VIVIANITE.get().defaultBlockState().setValue(FormationBlock.FACING, Direction.UP));
    }

    @GameTest(template = "prueba_vacia", batch = "cuevas_mano", timeoutTicks = 200)
    public static void elFarolEnLaManoTambienLaPoneAzul(GameTestHelper helper) {
        darkRoom(helper);
        BlockPos real = helper.absolutePos(POS);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(CaveLight.at(helper.getLevel(), real) < CaveLight.ENOUGH, "El cuarto no quedó a oscuras");
            net.minecraft.server.level.ServerPlayer player = CarboniferoTests.visitor(helper, POS.getX() + 1.5, POS.getY(), POS.getZ() + 1.5);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.AMBER_LANTERN.get()));
            CaveLight.expose(helper.getLevel(), real);
            CarboniferoTests.leave(helper, player);
            helper.assertTrue(helper.getBlockState(POS).getValue(VivianiteBlock.TONE) > 0, "No reaccionó al farol de la mano");
            helper.succeed();
        });
    }

    /** A oscuras sigue transparente; con un farol cerca se pone azul y ya no vuelve. */
    @GameTest(template = "prueba_vacia", timeoutTicks = 200, skyAccess = false)
    public static void laVivianitaSePoneAzulConLuz(GameTestHelper helper) {
        darkRoom(helper);
        BlockPos real = helper.absolutePos(POS);
        helper.runAfterDelay(40, () -> {
            for (int i = 0; i < 5; i++) {
                CaveLight.expose(helper.getLevel(), real);
            }
            helper.assertTrue(helper.getBlockState(POS).getValue(VivianiteBlock.TONE) == 0, "Se puso azul a oscuras, con luz " + CaveLight.at(helper.getLevel(), real));
            helper.setBlock(POS.offset(1, 0, 1), ModBlocks.AMBER_LANTERN.get());
        });
        helper.runAfterDelay(80, () -> {
            for (int i = 0; i < 5; i++) {
                CaveLight.expose(helper.getLevel(), real);
            }
            helper.assertTrue(helper.getBlockState(POS).getValue(VivianiteBlock.TONE) == VivianiteBlock.DEEPEST, "No se puso azul, con luz " + CaveLight.at(helper.getLevel(), real));
            helper.setBlock(POS.offset(1, 0, 1), Blocks.AIR);
        });
        helper.runAfterDelay(110, () -> {
            helper.assertTrue(helper.getBlockState(POS).getValue(VivianiteBlock.TONE) == VivianiteBlock.DEEPEST, "Volvió atrás");
            helper.succeed();
        });
    }
}
