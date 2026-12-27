package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.AshBlock;
import io.github.yol17.finalera.block.SmolderingPeatBlock;
import io.github.yol17.finalera.fire.Climate;
import io.github.yol17.finalera.fire.Wildfires;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.world.Era;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** El fuego que avanza por la vegetación del mod. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class FuegoTests {
    private static final int HIGH = 200;

    /** El servidor de pruebas trae la regla del fuego apagada. */
    static void rule(ServerLevel level, boolean on) {
        level.getGameRules().getRule(GameRules.RULE_DOFIRETICK).set(on, level.getServer());
    }

    /** Un prado de helechos secos en el aire, lejos de todo, que el servidor mantiene activo. */
    private static void meadow(ServerLevel level, BlockPos center, int radius, boolean on) {
        for (int x = center.getX() - radius >> 4; x <= center.getX() + radius >> 4; x++) {
            for (int z = center.getZ() - radius >> 4; z <= center.getZ() + radius >> 4; z++) {
                level.getChunk(x, z);
                level.setChunkForced(x, z, on);
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, 9, radius))) {
            boolean ground = pos.getY() == center.getY() - 1;
            boolean plants = pos.getY() == center.getY();
            level.setBlock(pos, (on && ground ? Blocks.COARSE_DIRT : on && plants ? ModBlocks.DRY_FERN.get() : Blocks.AIR).defaultBlockState(), 18);
        }
    }

    private static List<BlockPos> find(ServerLevel level, BlockPos center, int radius, Block block) {
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, 9, radius))) {
            if (level.getBlockState(pos).is(block)) {
                found.add(pos.immutable());
            }
        }
        return found;
    }

    @GameTest(template = "prueba_grande", batch = "fuego_prende", timeoutTicks = 200)
    public static void elEncendedorYElRayoPrendenLaVegetacion(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CarboniferoTests.floor(helper);
        BlockPos spot = new BlockPos(8, 2, 12);
        BlockPos above = helper.absolutePos(spot.above());
        helper.setBlock(spot.east(), Blocks.STONE);
        for (var block : List.of(ModBlocks.LEPIDODENDRON_LOG, ModBlocks.CORDAITES_WOOD, ModBlocks.SIGILLARIA_PLANKS, ModBlocks.WALCHIA_LEAVES, ModBlocks.MEDULLOSA, ModBlocks.DRY_FERN,
                ModBlocks.MARIOPTERIS, ModBlocks.CALAMITES, ModBlocks.PSARONIUS_TRUNK, ModBlocks.PSARONIUS_CROWN)) {
            Wildfires.get(level).clear();
            // Cada una donde puede vivir: la liana contra una pared, la copa sobre su tronco y las matas en la tierra.
            helper.setBlock(spot.below(), block == ModBlocks.PSARONIUS_CROWN ? ModBlocks.CORDAITES_LOG.get() : Blocks.DIRT);
            BlockState planted = block.get().defaultBlockState();
            level.setBlock(helper.absolutePos(spot), planted.hasProperty(VineBlock.EAST) ? planted.setValue(VineBlock.EAST, true) : planted, 18);
            helper.assertTrue(level.getBlockState(helper.absolutePos(spot)).isFlammable(level, helper.absolutePos(spot), Direction.UP), "No es inflamable: " + block.getId());
            FakePlayer player = FakePlayerFactory.getMinecraft(level);
            player.setGameMode(GameType.SURVIVAL);
            ItemStack lighter = new ItemStack(Items.FLINT_AND_STEEL);
            player.setItemInHand(InteractionHand.MAIN_HAND, lighter);
            lighter.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(spot)), Direction.UP, helper.absolutePos(spot), false)));
            helper.assertTrue(level.getBlockState(above).is(ModBlocks.WILDFIRE.get()), "Con el encendedor, sobre " + block.getId() + " quedó " + level.getBlockState(above));
            helper.assertTrue(Wildfires.get(level).all().size() == 1 && !Wildfires.at(level, above).natural, "No empezó un incendio");
            level.setBlock(above, Blocks.AIR.defaultBlockState(), 18);
            level.setBlock(helper.absolutePos(spot), Blocks.AIR.defaultBlockState(), 18);
        }
        // Un fuego que no toca nada del mod sigue siendo el de siempre.
        helper.setBlock(spot, Blocks.OAK_PLANKS);
        helper.setBlock(spot.above(), Blocks.FIRE);
        helper.assertBlockPresent(Blocks.FIRE, spot.above());
        helper.setBlock(spot.above(), Blocks.AIR);
        helper.setBlock(spot, Blocks.AIR);
        // Dos rayos seguidos: el primero hace un incendio más chico; el segundo, por un rato, ninguno.
        Wildfires.get(level).clear();
        for (int i = 0; i < 2; i++) {
            BlockPos leaf = helper.absolutePos(spot).above(i * 60 + 10);
            level.setBlock(leaf, ModBlocks.WALCHIA_LEAVES.get().defaultBlockState(), 18);
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            bolt.setVisualOnly(true);
            bolt.moveTo(Vec3.atCenterOf(leaf.above()));
            level.addFreshEntity(bolt);
            level.setBlockAndUpdate(leaf.above(), Blocks.FIRE.defaultBlockState());
            helper.assertTrue(level.getBlockState(leaf.above()).is(ModBlocks.WILDFIRE.get()), "El rayo no prendió");
            Wildfires.Incident fire = Wildfires.at(level, leaf.above());
            helper.assertTrue(i == 0 ? fire != null && fire.natural && fire.limit == Climate.of(level).natural() : fire == null, "Rayo " + i + ": " + fire);
            bolt.discard();
            level.setBlock(leaf.above(), Blocks.AIR.defaultBlockState(), 18);
            level.setBlock(leaf, Blocks.AIR.defaultBlockState(), 18);
        }
        Wildfires.get(level).clear();
        helper.succeed();
    }

    /** El mismo prado en las dos épocas, con el mismo tiempo. El seco, además, hasta que se apaga solo. */
    @GameTest(template = "prueba_grande", batch = "fuego_avanza", timeoutTicks = 6000)
    public static void avanzaLentoEn310YRapidoEn305SinPasarseDelLimite(GameTestHelper helper) {
        ServerLevel wet = PasadoTests.past(helper, Era.PANTANO);
        ServerLevel dry = PasadoTests.past(helper, Era.QUEMADO);
        BlockPos center = new BlockPos(8, HIGH, 8);
        meadow(wet, center, 24, true);
        meadow(dry, center, 40, true);
        for (int i = 0; i < 6; i++) {
            BlockPos trunk = center.offset(i % 3 * 5 - 5, 0, i / 3 * 6 - 2);
            for (int y = 0; y < 5; y++) {
                dry.setBlock(trunk.above(y), ModBlocks.CORDAITES_LOG.get().defaultBlockState(), 18);
            }
        }
        rule(wet, true);
        Wildfires.get(wet).clear();
        Wildfires.get(dry).clear();
        helper.onEachTick(() -> {
            wet.setRainLevel(0.0F);
            dry.setRainLevel(0.0F);
        });
        BlockPos start = center.offset(2, 0, 2);
        helper.runAfterDelay(100, () -> {
            for (ServerLevel level : List.of(wet, dry)) {
                level.setBlockAndUpdate(start, Blocks.FIRE.defaultBlockState());
                helper.assertTrue(level.getBlockState(start).is(ModBlocks.WILDFIRE.get()), "No prendió en " + level.dimension().location());
            }
        });
        Wildfires.Incident[] fires = new Wildfires.Incident[2];
        helper.runAfterDelay(500, () -> {
            fires[0] = Wildfires.at(wet, start);
            fires[1] = Wildfires.at(dry, start);
            System.out.println("FUEGO a los 20 segundos: en 310 " + fires[0].used() + " bloques, en 305 " + fires[1].used());
            helper.assertTrue(fires[0].used() > 6, "En 310 no se propagó: " + fires[0].used());
            helper.assertTrue(fires[1].used() > fires[0].used() * 2, "En 305 no va más rápido: " + fires[1].used() + " contra " + fires[0].used());
            // Lo que cuesta: todas las llamas de un incendio grande, muchas veces seguidas.
            List<BlockPos> flames = find(dry, center, 40, ModBlocks.WILDFIRE.get());
            long before = System.nanoTime();
            int turns = 0;
            for (int i = 0; i < 5; i++) {
                for (BlockPos flame : flames) {
                    if (dry.getBlockState(flame).is(ModBlocks.WILDFIRE.get())) {
                        dry.getBlockState(flame).tick(dry, flame, dry.random);
                        turns++;
                    }
                }
            }
            double each = (System.nanoTime() - before) / 1.0e6 / Math.max(1, turns);
            double tick = each * flames.size() / 19.0;
            System.out.println("FUEGO con " + flames.size() + " llamas cada turno tarda " + each + " ms: " + tick + " ms por tick");
            helper.assertTrue(tick < 5.0, "Un incendio grande le cuesta al servidor " + tick + " ms por tick");
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(fires[1] != null, "Todavía no");
            helper.assertTrue(helper.getTick() % 40 == 0, "Se revisa cada dos segundos");
            int flames = find(dry, center, 40, ModBlocks.WILDFIRE.get()).size() + find(wet, center, 24, ModBlocks.WILDFIRE.get()).size();
            helper.assertTrue(flames == 0, "Quedan " + flames + " llamas; usados " + fires[1].used() + " y " + fires[0].used());
            List<BlockPos> ash = find(dry, center, 40, ModBlocks.ASH.get());
            int left = find(dry, center, 40, ModBlocks.DRY_FERN.get()).size();
            int charred = find(dry, center, 40, ModBlocks.CHARRED_LOG.get()).size();
            System.out.println("FUEGO apagado a los " + helper.getTick() + " ticks: usó " + fires[1].used() + " en 305 y " + fires[0].used() + " en 310; quedan " + left + " helechos, " + ash.size() + " cenizas y " + charred + " troncos quemados");
            helper.assertTrue(fires[1].used() <= fires[1].limit && fires[0].used() <= fires[0].limit, "Se pasó del límite: " + fires[1].used());
            helper.assertTrue(left > 5000, "Quemó casi todo: quedan " + left);
            helper.assertTrue(ash.size() > 10 && ash.stream().allMatch(pos -> dry.getBlockState(pos).getValue(AshBlock.FRESH)), "Cenizas: " + ash.size());
            helper.assertTrue(ash.stream().allMatch(pos -> pos.closerThan(start, fires[1].radius + 2.0)), "Se fue más allá de su radio");
            helper.assertTrue(charred > 0, "Ningún tronco quedó quemado");
            rule(wet, false);
            meadow(wet, center, 24, false);
            meadow(dry, center, 40, false);
        });
    }

    @GameTest(template = "prueba_grande", batch = "fuego_lluvia", timeoutTicks = 1600)
    public static void laLluviaLoApagaEn310(GameTestHelper helper) {
        ServerLevel wet = PasadoTests.past(helper, Era.PANTANO);
        BlockPos center = new BlockPos(8, HIGH, 8);
        meadow(wet, center, 24, true);
        rule(wet, true);
        Wildfires.get(wet).clear();
        helper.onEachTick(() -> wet.setRainLevel(1.0F));
        helper.runAfterDelay(100, () -> {
            for (int i = 0; i < 9; i++) {
                wet.setBlockAndUpdate(center.offset(i % 3 * 2, 0, i / 3 * 2), Blocks.FIRE.defaultBlockState());
            }
            helper.assertTrue(find(wet, center, 24, ModBlocks.WILDFIRE.get()).size() == 9, "No prendieron las nueve");
        });
        Wildfires.Incident[] fire = new Wildfires.Incident[1];
        helper.runAfterDelay(101, () -> fire[0] = Wildfires.at(wet, center));
        helper.succeedWhen(() -> {
            helper.assertTrue(fire[0] != null, "Todavía no");
            int flames = find(wet, center, 24, ModBlocks.WILDFIRE.get()).size();
            helper.assertTrue(flames == 0, "Bajo la lluvia quedan " + flames);
            System.out.println("FUEGO con lluvia: apagado a los " + (helper.getTick() - 100) + " ticks, con " + fire[0].used() + " bloques");
            helper.assertTrue(fire[0].used() < 60, "Con lluvia quemó " + fire[0].used());
            rule(wet, false);
            meadow(wet, center, 24, false);
        });
    }

    @GameTest(template = "prueba_grande", batch = "fuego_turba", timeoutTicks = 1200)
    public static void laTurbaReviveElFuegoYLaCenizaBrota(GameTestHelper helper) {
        ServerLevel wet = PasadoTests.past(helper, Era.PANTANO);
        BlockPos peat = new BlockPos(8, HIGH, 8);
        meadow(wet, peat, 3, true);
        rule(wet, true);
        wet.setRainLevel(0.0F);
        int flares = 0;
        int ashes = 0;
        for (int i = 0; i < 40; i++) {
            Wildfires.get(wet).clear();
            wet.setBlock(peat, ModBlocks.PEAT.get().defaultBlockState(), 18);
            wet.setBlock(peat.above(), Blocks.AIR.defaultBlockState(), 18);
            helper.assertTrue(Wildfires.smolder(wet, peat), "La turba no se puso al rojo");
            boolean flared = false;
            for (int step = 0; step < 8; step++) {
                helper.assertTrue(wet.getBlockState(peat).getValue(SmolderingPeatBlock.AGE) == step, "Se apagó antes: " + wet.getBlockState(peat));
                Wildfires.get(wet).clear();
                Wildfires.light(wet, peat.offset(1, 0, 0));
                wet.setBlock(peat.above(), Blocks.AIR.defaultBlockState(), 18);
                wet.getBlockState(peat).tick(wet, peat, wet.random);
                flared |= wet.getBlockState(peat.above()).is(ModBlocks.WILDFIRE.get());
            }
            flares += flared ? 1 : 0;
            ashes += wet.getBlockState(peat).is(ModBlocks.ASH.get()) ? 1 : 0;
        }
        helper.assertTrue(ashes == 40, "Terminó en ceniza " + ashes + " de 40 veces");
        // Todo pasa en el mismo tick, que tiene su tope de llamas nuevas: por eso alcanza con que alguna haya revivido.
        helper.assertTrue(flares > 0, "Nunca revivió el fuego");
        int plants = 0;
        for (int i = 0; i < 40; i++) {
            wet.setBlock(peat.above(), Blocks.AIR.defaultBlockState(), 18);
            wet.setBlock(peat, ModBlocks.ASH.get().defaultBlockState().setValue(AshBlock.FRESH, true), 18);
            helper.assertTrue(wet.getBlockState(peat).isRandomlyTicking(), "La ceniza fresca no brota sola");
            AshBlock.sprout(wet, peat, wet.random);
            plants += wet.isEmptyBlock(peat.above()) ? 0 : 1;
        }
        helper.assertTrue(plants > 15, "Brotaron " + plants + " de 40");
        helper.assertFalse(ModBlocks.ASH.get().defaultBlockState().isRandomlyTicking(), "La ceniza del paisaje no tiene que cambiar");
        rule(wet, false);
        Wildfires.get(wet).clear();
        meadow(wet, peat, 3, false);
        helper.succeed();
    }

    @GameTest(template = "prueba_grande", batch = "fuego_reglas", timeoutTicks = 600)
    public static void laMaquinaNoSeQuemaYSeRespetaLaRegla(GameTestHelper helper) {
        ServerLevel inside = PasadoTests.world(helper, Interior.LEVEL);
        BlockPos pos = new BlockPos(8, HIGH, 8);
        inside.getChunk(pos);
        for (Block block : List.of(Blocks.OAK_PLANKS, ModBlocks.CORDAITES_PLANKS.get())) {
            inside.setBlockAndUpdate(pos, block.defaultBlockState());
            inside.setBlockAndUpdate(pos.above(), Blocks.FIRE.defaultBlockState());
            helper.assertTrue(inside.isEmptyBlock(pos.above()), "Adentro de la máquina quedó " + inside.getBlockState(pos.above()));
        }
        helper.assertFalse(Wildfires.light(inside, pos.above()), "Se pudo prender la máquina");
        inside.setBlockAndUpdate(pos, Blocks.NETHERRACK.defaultBlockState());
        inside.setBlockAndUpdate(pos.above(), Blocks.FIRE.defaultBlockState());
        helper.assertTrue(inside.getBlockState(pos.above()).is(Blocks.FIRE), "Un hogar de verdad sí tiene que arder");
        inside.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        inside.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        for (Block shell : List.of(ModBlocks.AMMONITE_SHELL.get(), ModBlocks.AMMONITE_RIB.get(), ModBlocks.TIME_MACHINE.get(), ModBlocks.SHELL_DOOR.get(), ModBlocks.CHARRED_LOG.get())) {
            helper.assertFalse(shell.defaultBlockState().isFlammable(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), Direction.UP), "Se quema " + shell);
        }
        ServerLevel dry = PasadoTests.past(helper, Era.QUEMADO);
        meadow(dry, pos, 5, true);
        rule(dry, false);
        dry.setRainLevel(0.0F);
        Wildfires.get(dry).clear();
        dry.setBlockAndUpdate(pos, Blocks.FIRE.defaultBlockState());
        int before = find(dry, pos, 5, ModBlocks.DRY_FERN.get()).size();
        for (int i = 0; i < 50; i++) {
            dry.getBlockState(pos).tick(dry, pos, dry.random);
        }
        helper.assertTrue(find(dry, pos, 5, ModBlocks.WILDFIRE.get()).size() == 1 && find(dry, pos, 5, ModBlocks.DRY_FERN.get()).size() == before, "Se propagó con doFireTick apagada");
        // No más incendios a la vez que el tope.
        Wildfires.get(dry).clear();
        for (int i = 0; i < Wildfires.MAX_AT_ONCE + 2; i++) {
            BlockPos far = pos.offset(0, 0, 200 * (i + 1));
            dry.getChunk(far);
            dry.setBlock(far, ModBlocks.CORDAITES_LOG.get().defaultBlockState(), 18);
            dry.setBlockAndUpdate(far.above(), Blocks.FIRE.defaultBlockState());
            helper.assertTrue((Wildfires.at(dry, far.above()) != null) == i < Wildfires.MAX_AT_ONCE, "Incendio número " + (i + 1));
            dry.setBlock(far.above(), Blocks.AIR.defaultBlockState(), 18);
            dry.setBlock(far, Blocks.AIR.defaultBlockState(), 18);
        }
        Wildfires.get(dry).clear();
        meadow(dry, pos, 5, false);
        helper.succeed();
    }

    @GameTest(template = "prueba_grande", batch = "fuego_huyen", timeoutTicks = 800)
    public static void losAnimalesHuyenDelFuego(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        CarboniferoTests.floor(helper);
        rule(level, true);
        Wildfires.get(level).clear();
        BlockPos fire = new BlockPos(8, 1, 6);
        for (int x = 5; x < 12; x++) {
            helper.setBlock(fire.atY(0).offset(x - 8, 0, 0), ModBlocks.CORDAITES_LOG.get());
            helper.setBlock(fire.offset(x - 8, 0, 0), Blocks.FIRE);
        }
        List<Mob> herd = List.of(helper.spawn(ModEntities.MELANEDAPHODON.get(), new BlockPos(7, 1, 9)), helper.spawn(ModEntities.ARTHROPLEURA.get(), new BlockPos(9, 1, 9)));
        Vec3 heat = Vec3.atCenterOf(helper.absolutePos(fire));
        helper.succeedWhen(() -> {
            for (Mob mob : herd) {
                helper.assertTrue(mob.isAlive() && mob.position().distanceTo(heat) > 8.0, mob.getType() + " está a " + mob.position().distanceTo(heat));
            }
            rule(level, false);
            Wildfires.get(level).clear();
            for (int x = 5; x < 12; x++) {
                helper.setBlock(fire.offset(x - 8, 0, 0), Blocks.AIR);
            }
        });
    }
}
