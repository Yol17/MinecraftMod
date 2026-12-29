package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.CrackedRockBlock;
import io.github.yol17.finalera.hazard.RoofWatch;
import io.github.yol17.finalera.hazard.SmokeBreath;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.CaveSite;
import io.github.yol17.finalera.world.CaveSites;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** La mina de la cordillera, el carbón que arde, los derrumbes y el humo. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class CuevasDificilesTests {
    /** Lo más hondo que se llegó la última vez. */
    static BlockPos stop;

    /** ¿Se camina de la boca al fondo, con escalones de un bloque y sin pisar eso? Vale también para volver. */
    static boolean walks(ServerLevel past, CaveSite site, Block avoid) {
        stop = null;
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        for (BlockPos pos : BlockPos.betweenClosed(site.mouth.offset(-4, -5, -4), site.mouth.offset(4, 5, 4))) {
            if (stands(past, pos, avoid) && seen.add(pos.immutable())) {
                next.add(pos.immutable());
            }
        }
        while (!next.isEmpty() && seen.size() < 40000) {
            BlockPos pos = next.poll();
            if (stop == null || pos.getY() < stop.getY()) {
                stop = pos;
            }
            if (Math.hypot(pos.getX() - site.heart.getX(), pos.getZ() - site.heart.getZ()) < 4.0 && Math.abs(pos.getY() - site.heart.getY()) < 10) {
                return true;
            }
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int up = -1; up <= 1; up++) {
                    BlockPos step = pos.relative(side).above(up);
                    if (step.closerThan(site.mouth, site.kind.reach) && !seen.contains(step) && stands(past, step, avoid)) {
                        seen.add(step);
                        next.add(step);
                    }
                }
            }
        }
        return false;
    }

    private static boolean stands(ServerLevel past, BlockPos pos, Block avoid) {
        return !past.getBlockState(pos).blocksMotion() && !past.getBlockState(pos.above()).blocksMotion() && past.getBlockState(pos.below()).blocksMotion() && !past.getBlockState(pos.below()).is(avoid);
    }

    /** Cuántos bloques de esos se ven desde arriba cerca de la boca. */
    private static int exposed(ServerLevel past, CaveSite site, int reach, List<Block> blocks) {
        int count = 0;
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                BlockPos pos = site.mouth.offset(x, 0, z);
                BlockPos top = pos.atY(past.getChunk(pos).getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()));
                count += blocks.contains(past.getBlockState(top).getBlock()) ? 1 : 0;
            }
        }
        return count;
    }

    @GameTest(template = "prueba_vacia", batch = "cueva_mina", timeoutTicks = 12000)
    public static void minaDeLaCordillera(GameTestHelper helper) {
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            ServerLevel past = PasadoTests.past(helper, era);
            CaveSite site = TresCuevasTests.site(helper, past, CaveSite.Kind.MINE, BlockPos.ZERO);
            Map<Block, Integer> count = TresCuevasTests.count(past, site);
            helper.assertTrue(ModBiomes.isRange(past.getBiome(site.mouth)), "Fuera de la cordillera: " + site);
            TresCuevasTests.least(helper, site, count, 150, ModBlocks.ANTHRACITE_ORE.get());
            TresCuevasTests.least(helper, site, count, 8, ModBlocks.IRIDESCENT_ANTHRACITE.get());
            TresCuevasTests.least(helper, site, count, 30, ModBlocks.CRACKED_ROCK.get());
            int black = exposed(past, site, 18, List.of(ModBlocks.BLACK_SHALE.get(), ModBlocks.ANTHRACITE_ORE.get()));
            System.out.println("BIOMA mina: " + black + " bloques negros a la vista en la boca");
            helper.assertTrue(black >= 40, "Las capas negras no se ven: " + black + " en " + site);
            helper.assertTrue(walks(past, site, ModBlocks.CRACKED_ROCK.get()), "No se baja caminando sin pisar roca floja: " + site);
            // El pozo está abierto de arriba abajo.
            BlockPos crust = BlockPos.betweenClosedStream(site.heart.offset(-24, 2, -24), site.heart.offset(24, 14, 24))
                    .filter(pos -> past.getBlockState(pos).is(ModBlocks.CRACKED_ROCK.get()) && past.isEmptyBlock(pos.above()) && past.isEmptyBlock(pos.below()) && past.isEmptyBlock(pos.below(5))).findFirst().orElse(null);
            helper.assertTrue(crust != null, "No hay piso flojo sobre el pozo: " + site);
        }
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "cueva_brasas", timeoutTicks = 12000)
    public static void carbonQueArde(GameTestHelper helper) {
        ServerLevel past = PasadoTests.past(helper, Era.QUEMADO);
        CaveSite site = TresCuevasTests.site(helper, past, CaveSite.Kind.EMBERS, BlockPos.ZERO);
        Map<Block, Integer> count = TresCuevasTests.count(past, site);
        helper.assertTrue(past.getBiome(site.mouth).is(ModBiomes.BURNT_UPLAND), "Fuera del Bosque muerto");
        TresCuevasTests.least(helper, site, count, 40, ModBlocks.COAL_EMBERS.get(), ModBlocks.COAL_SMOKE.get());
        TresCuevasTests.least(helper, site, count, 12, ModBlocks.ROASTED_SIDERITE_NODULE.get(), ModBlocks.SULFUR_CRUST.get(), ModBlocks.CRACKED_ROCK.get());
        int black = exposed(past, site, 14, List.of(ModBlocks.SCORCHED_GROUND.get()));
        long vents = BlockPos.betweenClosedStream(site.mouth.offset(-14, -8, -14), site.mouth.offset(14, 8, 14))
                .filter(pos -> past.getBlockState(pos).equals(ModBlocks.SCORCHED_GROUND.get().defaultBlockState().setValue(io.github.yol17.finalera.block.ScorchedGroundBlock.VENT, true))).count();
        System.out.println("BIOMA brasas: " + black + " de suelo quemado y " + vents + " bocas de humo");
        helper.assertTrue(black >= 60 && vents >= 3, "No se ve de afuera: suelo " + black + ", humo " + vents);
        // Adentro no queda nada que el fuego se habría llevado.
        List<Block> burnable = List.of(ModBlocks.STIGMARIA_ROOT.get(), ModBlocks.VIVIANITE.get(), ModBlocks.EXUVIA.get(), Blocks.WATER);
        for (BlockPos pos : BlockPos.betweenClosed(site.heart.offset(-30, -8, -30), site.heart.offset(30, 5, 30))) {
            if (site.open(pos.getX(), pos.getY(), pos.getZ())) {
                helper.assertFalse(burnable.contains(past.getBlockState(pos).getBlock()), "Quedó " + past.getBlockState(pos) + " entre las brasas, en " + pos.toShortString());
            }
        }
        helper.assertTrue(walks(past, site, ModBlocks.COAL_EMBERS.get()), "No se llega sin pisar brasas: " + site);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "cuevas_dificiles_lugar", timeoutTicks = 12000)
    public static void lasDificilesDondeVan(GameTestHelper helper) {
        for (var where : List.of(Map.entry(Era.PANTANO, ModBiomes.PANGEA_RANGE), Map.entry(Era.QUEMADO, ModBiomes.PANGEA_RANGE_305), Map.entry(Era.QUEMADO, ModBiomes.BURNT_UPLAND))) {
            ServerLevel past = PasadoTests.past(helper, where.getKey());
            CaveSite.Kind kind = where.getValue() == ModBiomes.BURNT_UPLAND ? CaveSite.Kind.EMBERS : CaveSite.Kind.MINE;
            BlockPos center = PasadoTests.find(helper, past, where.getValue());
            Set<BlockPos> found = new HashSet<>();
            for (int x = -1200; x <= 1200; x += 200) {
                for (int z = -1200; z <= 1200; z += 200) {
                    CaveSite site = CaveSites.nearest(past, kind, center.offset(x, 0, z), 300);
                    if (site != null) {
                        found.add(site.mouth);
                    }
                }
            }
            System.out.println("BIOMA sitios " + kind + " en " + where.getValue().location().getPath() + ": " + found.size() + " en 2400x2400");
            helper.assertTrue(found.size() >= 4, "Muy pocas " + kind + ": " + found.size());
        }
        // En el pantano no hay ni roca floja ni brasas.
        ServerLevel past = PasadoTests.past(helper, Era.PANTANO);
        BlockPos center = PasadoTests.find(helper, past, ModBiomes.COAL_SWAMP);
        List<Block> own = List.of(ModBlocks.CRACKED_ROCK.get(), ModBlocks.COAL_EMBERS.get(), ModBlocks.COAL_SMOKE.get(), ModBlocks.SCORCHED_GROUND.get(), ModBlocks.ROASTED_SIDERITE_NODULE.get());
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-32, 20 - center.getY(), -32), center.offset(31, 30, 31))) {
            helper.assertFalse(own.contains(past.getBlockState(pos).getBlock()), "Hay " + past.getBlockState(pos) + " en el pantano");
        }
        helper.succeed();
    }

    // ---- Derrumbe

    private static final BlockPos ROOF = new BlockPos(8, 7, 12);

    /** Un techo flojo de 5x5 agarrado de un marco de piedra, a cinco bloques del piso. */
    private static void roof(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(ROOF.offset(-3, 0, -3), ROOF.offset(3, 1, 3))) {
            boolean inner = pos.getY() == ROOF.getY() && Math.abs(pos.getX() - ROOF.getX()) < 3 && Math.abs(pos.getZ() - ROOF.getZ()) < 3;
            helper.setBlock(pos, inner ? ModBlocks.CRACKED_ROCK.get() : Blocks.STONE_BRICKS);
        }
        for (BlockPos pos : BlockPos.betweenClosed(ROOF.offset(-3, -6, -3), ROOF.offset(3, -6, 3))) {
            helper.setBlock(pos, Blocks.STONE_BRICKS);
        }
    }

    private static long loose(GameTestHelper helper) {
        return BlockPos.betweenClosedStream(ROOF.offset(-3, 0, -3), ROOF.offset(3, 0, 3)).filter(pos -> helper.getBlockState(pos).is(ModBlocks.CRACKED_ROCK.get())).count();
    }

    @GameTest(template = "prueba_grande", batch = "derrumbe", timeoutTicks = 300)
    public static void elTechoAvisaYCaeSinTocarLoConstruido(GameTestHelper helper) {
        roof(helper);
        // Algo construido justo abajo: queda entero.
        helper.setBlock(ROOF.offset(1, -5, 1), Blocks.GLASS);
        helper.setBlock(ROOF.offset(-1, -5, 1), Blocks.CHEST);
        CrackedRockBlock.shake(helper.getLevel(), helper.absolutePos(ROOF));
        helper.assertTrue(helper.getBlockState(ROOF).getValue(CrackedRockBlock.SHAKING), "No avisó");
        helper.runAfterDelay(CrackedRockBlock.WARNING - 6, () -> helper.assertTrue(loose(helper) == 25, "Cayó antes del aviso"));
        helper.runAfterDelay(CrackedRockBlock.WARNING + 100, () -> {
            long left = loose(helper);
            helper.assertTrue(left == 25 - CrackedRockBlock.MOST, "Quedaron " + left);
            helper.assertBlockPresent(Blocks.GLASS, ROOF.offset(1, -5, 1));
            helper.assertBlockPresent(Blocks.CHEST, ROOF.offset(-1, -5, 1));
            long bricks = BlockPos.betweenClosedStream(ROOF.offset(-3, -6, -3), ROOF.offset(3, 1, 3)).filter(pos -> helper.getBlockState(pos).is(Blocks.STONE_BRICKS)).count();
            helper.assertTrue(bricks == 49 + 49 + 24, "Falta algo de lo construido: " + bricks);
            helper.assertBlockPresent(ModBlocks.LOOSE_ROCKS.get(), ROOF.offset(0, -5, 0));
            helper.succeed();
        });
    }

    @GameTest(template = "prueba_grande", batch = "derrumbe_puntal", timeoutTicks = 200)
    public static void elPuntalLoSostiene(GameTestHelper helper) {
        roof(helper);
        for (int y = 1; y <= 5; y++) {
            helper.setBlock(ROOF.below(y), Blocks.OAK_FENCE);
        }
        ServerLevel level = helper.getLevel();
        for (int i = 0; i < 20; i++) {
            RoofWatch.above(level, helper.absolutePos(ROOF.offset(1, -5, 1)), 1.0F);
        }
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(loose(helper) == 25, "Se cayó con el puntal puesto");
            helper.succeed();
        });
    }

    @GameTest(template = "prueba_grande", batch = "humo", timeoutTicks = 200)
    public static void elHumoNoSeRespira(GameTestHelper helper) {
        ServerPlayer player = CarboniferoTests.visitor(helper, 8.5, 2.0, 12.5);
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(7, 2, 11), new BlockPos(9, 4, 13))) {
            helper.setBlock(pos, ModBlocks.COAL_SMOKE.get());
        }
        boolean smoke = SmokeBreath.isInSmoke(player);
        int before = player.getAirSupply();
        net.neoforged.neoforge.common.CommonHooks.onLivingBreathe(player, 1, 4);
        int after = player.getAirSupply();
        CarboniferoTests.leave(helper, player);
        helper.assertTrue(smoke && after < before, "No gasta aire: " + before + " a " + after);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "tostada", timeoutTicks = 100)
    public static void laTostadaRindeElDoble(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (var item : List.of(ModItems.ROASTED_SIDERITE.get(), ModItems.ROASTED_SIDERITE_NODULE.get())) {
            var input = new SingleRecipeInput(item.getDefaultInstance());
            var smelted = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level).orElseThrow().value().assemble(input, level.registryAccess());
            var blasted = level.getRecipeManager().getRecipeFor(RecipeType.BLASTING, input, level).orElseThrow().value().assemble(input, level.registryAccess());
            helper.assertTrue(smelted.is(Items.IRON_INGOT) && smelted.getCount() == 2 && blasted.getCount() == 2, "La siderita tostada da " + smelted);
        }
        helper.succeed();
    }
}
