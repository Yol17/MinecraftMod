package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.SwampGasBlock;
import io.github.yol17.finalera.gas.GasPocket;
import io.github.yol17.finalera.gas.GasWatch;
import io.github.yol17.finalera.gas.PlayerBuilt;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.CaveSite;
import io.github.yol17.finalera.world.CaveSites;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Raíces colgantes, veta con gas y cueva de caliza. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class TresCuevasTests {
    private static List<Block> own() {
        return List.of(ModBlocks.STIGMARIA_ROOT.get(), ModBlocks.FOSSIL_NODULE.get(), ModBlocks.BUBBLING_MUD.get(), ModBlocks.SWAMP_GAS.get(), ModBlocks.NACRE_BED.get());
    }

    static CaveSite site(GameTestHelper helper, ServerLevel past, CaveSite.Kind kind, BlockPos from) {
        CaveSite site = CaveSites.nearest(past, kind, from, 4500);
        helper.assertTrue(site != null, "No hay ninguna cueva " + kind);
        return site;
    }

    static Map<Block, Integer> count(ServerLevel past, CaveSite site) {
        Map<Block, Integer> count = new HashMap<>();
        int reach = site.kind.reach;
        for (BlockPos pos : BlockPos.betweenClosed(site.mouth.offset(-reach, 28 - site.mouth.getY(), -reach), site.mouth.offset(reach, 14, reach))) {
            BlockState state = past.getBlockState(pos);
            if (!state.isAir()) {
                count.merge(state.getBlock(), 1, Integer::sum);
            }
        }
        StringBuilder report = new StringBuilder("BIOMA sitio " + site);
        for (Block block : List.of(ModBlocks.STIGMARIA_ROOT.get(), ModBlocks.FOSSIL_NODULE.get(), ModBlocks.EXUVIA.get(), ModBlocks.VIVIANITE.get(), ModBlocks.SIDERITE_NODULE.get(), ModBlocks.LEPIDODENDRON_WOOD.get(),
                ModBlocks.BUBBLING_MUD.get(), ModBlocks.SWAMP_GAS.get(), ModBlocks.PYRITE_ORE.get(), ModBlocks.PYRITE_SUN.get(), Blocks.COAL_ORE,
                ModBlocks.NACRE_BED.get(), ModBlocks.CAVE_PEARLS.get(), ModBlocks.STALACTITE.get(), ModBlocks.CAVE_COLUMN.get(), ModBlocks.ANTHRACITE_ORE.get(), ModBlocks.IRIDESCENT_ANTHRACITE.get(), ModBlocks.CRACKED_ROCK.get(),
                ModBlocks.COAL_EMBERS.get(), ModBlocks.COAL_SMOKE.get(), ModBlocks.SCORCHED_GROUND.get(), ModBlocks.ROASTED_SIDERITE_NODULE.get(), ModBlocks.SULFUR_CRUST.get(), ModBlocks.SAL_AMMONIAC.get())) {
            report.append(' ').append(BuiltInRegistries.BLOCK.getKey(block).getPath()).append('=').append(count.getOrDefault(block, 0));
        }
        System.out.println(report);
        return count;
    }

    /** ¿Se llega de un lugar a otro pasando solo por esos bloques? */
    private static boolean reaches(ServerLevel past, CaveSite site, BlockPos from, BlockPos to, Predicate<BlockState> passes) {
        Set<BlockPos> seen = new HashSet<>(Set.of(from));
        ArrayDeque<BlockPos> next = new ArrayDeque<>(seen);
        while (!next.isEmpty() && seen.size() < 60000) {
            BlockPos pos = next.poll();
            if (pos.closerThan(to, 2.5)) {
                return true;
            }
            for (Direction side : Direction.values()) {
                BlockPos beside = pos.relative(side);
                // Solo por la cueva: que no dé la vuelta por afuera ni por otra.
                if (site.open(beside.getX(), beside.getY(), beside.getZ()) && passes.test(past.getBlockState(beside)) && seen.add(beside)) {
                    next.add(beside);
                }
            }
        }
        return false;
    }

    private static boolean isFree(BlockState state) {
        return !state.blocksMotion();
    }

    static void least(GameTestHelper helper, CaveSite site, Map<Block, Integer> count, int least, Block... blocks) {
        for (Block block : blocks) {
            helper.assertTrue(count.getOrDefault(block, 0) >= least, site + ": hay " + count.getOrDefault(block, 0) + " de " + block + ", se esperaban " + least);
        }
    }

    @GameTest(template = "prueba_vacia", batch = "cueva_raices", timeoutTicks = 12000)
    public static void raicesColgantes(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        CaveSite site = site(helper, past, CaveSite.Kind.ROOTS, BlockPos.ZERO);
        Map<Block, Integer> count = count(past, site);
        helper.assertTrue(past.getBiome(site.mouth).is(ModBiomes.COAL_SWAMP), "Fuera del pantano");
        least(helper, site, count, 60, ModBlocks.STIGMARIA_ROOT.get());
        least(helper, site, count, 3, ModBlocks.FOSSIL_NODULE.get(), ModBlocks.VIVIANITE.get(), ModBlocks.EXUVIA.get());
        // Se entra al tocón por la puerta y se baja trepando.
        helper.assertTrue(reaches(past, site, site.mouth, site.heart, TresCuevasTests::isFree), "No se llega a la sala: " + site);
        int climb = 0;
        for (int y = site.heart.getY() - 4; y < site.mouth.getY(); y++) {
            int height = y;
            climb += BlockPos.betweenClosedStream(site.mouth.offset(-3, 0, -3), site.mouth.offset(3, 0, 3)).anyMatch(pos -> past.getBlockState(pos.atY(height)).is(net.minecraft.tags.BlockTags.CLIMBABLE)) ? 1 : 0;
        }
        int depth = site.mouth.getY() - site.heart.getY() + 4;
        helper.assertTrue(climb >= depth - 4, "La raíz para trepar está cortada: " + climb + " de " + depth);
        boolean door = false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            door |= isFree(past.getBlockState(site.mouth.relative(side, 3))) && isFree(past.getBlockState(site.mouth.relative(side, 3).above()));
        }
        helper.assertTrue(door, "El tocón no tiene puerta");
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "cueva_gas", timeoutTicks = 12000)
    public static void vetaConGas(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        CaveSite site = site(helper, past, CaveSite.Kind.GAS, BlockPos.ZERO);
        Map<Block, Integer> count = count(past, site);
        least(helper, site, count, 40, ModBlocks.SWAMP_GAS.get());
        least(helper, site, count, 6, ModBlocks.BUBBLING_MUD.get());
        least(helper, site, count, 3, ModBlocks.PYRITE_SUN.get());
        least(helper, site, count, 200, Blocks.COAL_ORE);
        helper.assertTrue(reaches(past, site, site.mouth.above(), site.heart, TresCuevasTests::isFree), "No se llega a la veta: " + site);
        long bubbling = BlockPos.betweenClosedStream(site.mouth.offset(-18, -12, -18), site.mouth.offset(18, 6, 18))
                .filter(pos -> past.getBlockState(pos).is(ModBlocks.BUBBLING_MUD.get()) && past.getBlockState(pos.above()).is(Blocks.WATER)).count();
        helper.assertTrue(bubbling >= 4, "Pocas burbujas cerca de la boca: " + bubbling);
        // El gas no llega al centro ni a la bajada: hay lugar para darse cuenta.
        long early = BlockPos.betweenClosedStream(site.heart.offset(-4, -4, -4), site.heart.offset(4, 5, 4)).filter(pos -> past.getBlockState(pos).is(ModBlocks.SWAMP_GAS.get())).count();
        helper.assertTrue(early == 0, "Hay gas en la sala del medio: " + early);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "cueva_caliza", timeoutTicks = 12000)
    public static void cuevaDeCaliza(GameTestHelper helper) {
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            ServerLevel past = PasadoTests.past(helper, era);
            CaveSite site = site(helper, past, CaveSite.Kind.LIMESTONE, BlockPos.ZERO);
            Map<Block, Integer> count = count(past, site);
            least(helper, site, count, 8, ModBlocks.NACRE_BED.get(), ModBlocks.SIDERITE_NODULE.get());
            least(helper, site, count, 4, ModBlocks.CAVE_PEARLS.get());
            least(helper, site, count, 20, ModBlocks.STALACTITE.get());
            // Puede haber justo una columna: vale cualquier lugar con aire en el medio de la sala.
            BlockPos hall = BlockPos.betweenClosedStream(site.heart.offset(-3, 2, 0), site.heart.offset(3, 3, 5)).filter(past::isEmptyBlock).map(BlockPos::immutable).findFirst().orElse(null);
            helper.assertTrue(hall != null, "La segunda sala no tiene aire: " + site);
            helper.assertTrue(reaches(past, site, site.mouth, hall, TresCuevasTests::isFree), "No se llega nadando: " + site);
            helper.assertFalse(reaches(past, site, site.mouth.above(), hall, state -> isFree(state) && state.getFluidState().isEmpty()), "Se llega sin mojarse: " + site);
            helper.assertTrue(past.getBlockState(site.mouth.north(2)).is(Blocks.WATER) && isFree(past.getBlockState(site.mouth.north(2).above(2))) && past.getFluidState(site.mouth.north(2).above(2)).isEmpty(), "La boca no queda medio tapada: " + site);
        }
        helper.succeed();
    }

    /** Cada una en su época y su bioma, y sus bloques en ningún otro lado. */
    @GameTest(template = "prueba_vacia", batch = "cuevas_lugar", timeoutTicks = 12000)
    public static void cadaCuevaDondeVa(GameTestHelper helper) {
        ServerLevel burnt = PasadoTests.past(helper, Era.QUEMADO);
        for (CaveSite.Kind kind : List.of(CaveSite.Kind.ROOTS, CaveSite.Kind.GAS)) {
            helper.assertTrue(CaveSites.nearest(burnt, kind, BlockPos.ZERO, 3000) == null, kind + " también está en 305");
        }
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        helper.assertTrue(CaveSites.nearest(past, CaveSite.Kind.EMBERS, BlockPos.ZERO, 3000) == null, "El carbón que arde también está en 310");
        for (CaveSite.Kind kind : List.of(CaveSite.Kind.ROOTS, CaveSite.Kind.GAS, CaveSite.Kind.LIMESTONE)) {
            Set<BlockPos> found = new HashSet<>();
            for (int x = -1500; x <= 1500; x += 150) {
                for (int z = -900; z <= 900; z += 150) {
                    CaveSite site = CaveSites.nearest(past, kind, new BlockPos(x, 64, z), 300);
                    if (site != null) {
                        found.add(site.mouth);
                    }
                }
            }
            System.out.println("BIOMA sitios " + kind + ": " + found.size() + " en 3000x1800");
            helper.assertTrue(found.size() >= 4, "Muy pocas " + kind + ": " + found.size());
        }
        for (var key : List.of(ModBiomes.PANGEA_RANGE, ModBiomes.KAWAS_FOREST)) {
            ServerLevel other = PasadoTests.past(helper, Era.with(key));
            BlockPos center = PasadoTests.find(helper, other, key);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-32, 20 - center.getY(), -32), center.offset(31, 60, 31))) {
                helper.assertFalse(own().contains(other.getBlockState(pos).getBlock()), "Hay " + other.getBlockState(pos) + " en " + key.location().getPath());
            }
        }
        helper.succeed();
    }

    private static final BlockPos GAS = new BlockPos(8, 4, 12);

    /** Un cuarto de lutita con una bolsa de gas de 5x2x5. */
    private static void chamber(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(GAS.offset(-5, -3, -5), GAS.offset(5, 4, 5))) {
            helper.setBlock(pos, ModBlocks.BLACK_SHALE.get());
        }
        for (BlockPos pos : BlockPos.betweenClosed(GAS.offset(-2, -1, -2), GAS.offset(2, 1, 2))) {
            helper.setBlock(pos, pos.getY() < GAS.getY() ? Blocks.AIR : ModBlocks.SWAMP_GAS.get());
        }
    }

    private static int count(GameTestHelper helper, Predicate<BlockState> wanted) {
        return (int) BlockPos.betweenClosedStream(GAS.offset(-5, -3, -5), GAS.offset(5, 4, 5)).filter(pos -> wanted.test(helper.getBlockState(pos))).count();
    }

    @GameTest(template = "prueba_grande", batch = "gas_explota", timeoutTicks = 300)
    public static void elGasAvisaYExplotaSinTocarLoConstruido(GameTestHelper helper) {
        chamber(helper);
        ServerLevel level = helper.getLevel();
        // Medio techo lo puso un jugador, con la misma roca.
        List<BlockPos> built = BlockPos.betweenClosedStream(GAS.offset(-2, 2, -2), GAS.offset(2, 2, 0)).map(BlockPos::immutable).toList();
        built.forEach(pos -> PlayerBuilt.add(level, helper.absolutePos(pos)));
        int before = count(helper, state -> state.is(ModBlocks.BLACK_SHALE.get()));
        helper.setBlock(GAS.offset(1, -1, 1), ModBlocks.AMBER_LANTERN.get());
        GasWatch.check(level, helper.absolutePos(GAS));
        helper.assertFalse(helper.getBlockState(GAS).getValue(SwampGasBlock.WARNED), "El farol de ámbar contó como llama");
        helper.setBlock(GAS.offset(0, -1, 0), Blocks.TORCH);
        GasWatch.check(level, helper.absolutePos(GAS));
        helper.assertTrue(count(helper, state -> state.is(ModBlocks.SWAMP_GAS.get()) && state.getValue(SwampGasBlock.WARNED)) == 50, "No avisó en toda la bolsa");
        helper.runAfterDelay(GasPocket.WARNING - 10, () -> helper.assertBlockPresent(ModBlocks.SWAMP_GAS.get(), GAS));
        helper.runAfterDelay(GasPocket.WARNING + 10, () -> {
            helper.assertTrue(count(helper, state -> state.is(ModBlocks.SWAMP_GAS.get())) == 0, "Quedó gas");
            int broken = before - count(helper, state -> state.is(ModBlocks.BLACK_SHALE.get()));
            helper.assertTrue(broken > 0 && broken <= GasPocket.MOST_BROKEN, "Rompió " + broken);
            built.forEach(pos -> helper.assertBlockPresent(ModBlocks.BLACK_SHALE.get(), pos));
            helper.assertBlockPresent(ModBlocks.AMBER_LANTERN.get(), GAS.offset(1, -1, 1));
            System.out.println("BIOMA gas: la explosión rompió " + broken + " bloques");
            helper.succeed();
        });
    }

    @GameTest(template = "prueba_grande", batch = "gas_calma", timeoutTicks = 300)
    public static void siSeApagaLaLlamaSeCalma(GameTestHelper helper) {
        chamber(helper);
        helper.setBlock(GAS.offset(0, -1, 0), Blocks.TORCH);
        GasWatch.check(helper.getLevel(), helper.absolutePos(GAS));
        helper.runAfterDelay(20, () -> helper.setBlock(GAS.offset(0, -1, 0), Blocks.AIR));
        helper.runAfterDelay(GasPocket.WARNING + 20, () -> {
            helper.assertTrue(count(helper, state -> state.is(ModBlocks.SWAMP_GAS.get()) && !state.getValue(SwampGasBlock.WARNED)) == 50, "No se calmó");
            helper.succeed();
        });
    }

    @GameTest(template = "prueba_grande", batch = "gas_frasco", timeoutTicks = 200)
    public static void elGasSeJuntaConFrascos(GameTestHelper helper) {
        chamber(helper);
        ServerPlayer player = CarboniferoTests.visitor(helper, GAS.getX() + 0.5, GAS.getY() - 1.0, GAS.getZ() + 0.5);
        player.setXRot(0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GLASS_BOTTLE));
        GasWatch.onUse(new PlayerInteractEvent.RightClickItem(player, InteractionHand.MAIN_HAND));
        boolean filled = player.getMainHandItem().is(ModItems.GAS_BOTTLE.get());
        CarboniferoTests.leave(helper, player);
        helper.assertTrue(filled && count(helper, state -> state.is(ModBlocks.SWAMP_GAS.get())) == 49, "No se llenó el frasco");
        helper.assertTrue(new ItemStack(ModItems.GAS_BOTTLE.get()).getCraftingRemainingItem().is(Items.GLASS_BOTTLE), "Quemarlo no devuelve el frasco");
        helper.succeed();
    }
}
