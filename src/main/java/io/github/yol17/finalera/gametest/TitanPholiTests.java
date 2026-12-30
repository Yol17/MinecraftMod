package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.ThrownGasBottle;
import io.github.yol17.finalera.item.SetArmorItem;
import io.github.yol17.finalera.registry.ModArmor;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanGround;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanPart;
import io.github.yol17.finalera.titan.TitanPholiderpeton;
import io.github.yol17.finalera.titan.TitanPholiderpeton.Act;
import io.github.yol17.finalera.titan.TitanWatch;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** La pelea del Pholiderpeton. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class TitanPholiTests {
    private static final String BATCH = "titanes_barro";

    private record Stage(ServerLevel level, BlockPos center, TitanArenas.Site site, TitanPholiderpeton titan, PholiBot bot) {
        int count(Block block) {
            int found = 0;
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-36, -7, -36), center.offset(36, 3, 36))) {
                found += level.getBlockState(pos).is(block) ? 1 : 0;
            }
            return found;
        }
    }

    private static Stage stage(GameTestHelper helper, int number) {
        ServerLevel level = helper.getLevel();
        BlockPos center = new BlockPos(20000 + number * 320, 120, 24000);
        force(level, center, true);
        TitanArenas.Site site = TitanGround.build(level, TitanKind.PHOLIDERPETON, center);
        TitanPholiderpeton titan = (TitanPholiderpeton) TitanWatch.spawn(level, site);
        return new Stage(level, center, site, titan, new PholiBot(level, Vec3.atBottomCenterOf(center.offset(0, 0, -28)), titan));
    }

    private static void force(ServerLevel level, BlockPos center, boolean on) {
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                level.setChunkForced((center.getX() >> 4) + x, (center.getZ() >> 4) + z, on);
            }
        }
    }

    private static void done(GameTestHelper helper, Stage stage) {
        TitanGround.clear(stage.level, stage.site);
        force(stage.level, stage.center, false);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 12000)
    public static void alPholiderpetonSeLePuedeGanar(GameTestHelper helper) {
        play(helper, 0, new Vec3(0.0, 0.0, -28.0));
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 12000)
    public static void alPholiderpetonSeLePuedeGanarDesdeOtroLado(GameTestHelper helper) {
        play(helper, 1, new Vec3(18.0, 0.0, 18.0));
    }

    private static void play(GameTestHelper helper, int number, Vec3 start) {
        Stage stage = stage(helper, number);
        TitanPholiderpeton titan = stage.titan;
        PholiBot bot = stage.bot;
        bot.setPos(Vec3.atBottomCenterOf(stage.center).add(start));
        bot.getAttribute(Attributes.ARMOR).setBaseValue(15.0);
        // Una casita en la zona que se inunda: tiene que seguir igual.
        for (BlockPos wall : BlockPos.betweenClosed(stage.center.offset(11, -1, 11), stage.center.offset(13, 1, 13))) {
            if (stage.level.isEmptyBlock(wall)) {
                stage.level.setBlockAndUpdate(wall, Blocks.OAK_PLANKS.defaultBlockState());
            }
        }
        int planks = stage.count(Blocks.OAK_PLANKS);
        int mud = stage.count(ModBlocks.SWAMP_MUD.get());
        Map<Integer, Integer> phases = new HashMap<>();
        Map<Act, Integer> acts = new HashMap<>();
        Act[] before = {Act.SLEEP};
        int[] most = {0};
        int[] end = {0};
        helper.onEachTick(() -> {
            if (titan.isAlive()) {
                phases.merge(titan.phase(), 1, Integer::sum);
                if (titan.act() != before[0]) {
                    before[0] = titan.act();
                    acts.merge(before[0], 1, Integer::sum);
                }
                bot.play();
                if (titan.phase() == 2 && titan.tickCount % 100 == 0) {
                    most[0] = Math.max(most[0], stage.count(ModBlocks.FLOOD_MUD.get()));
                }
                if (titan.stateTime(0.0F) > 700.0F && !titan.isAsleep()) {
                    helper.fail("Se trabó en " + titan.act() + " en " + titan.position().subtract(Vec3.atBottomCenterOf(stage.center)) + ", bot " + bot.position().subtract(Vec3.atBottomCenterOf(stage.center)) + " " + acts);
                }
                if (!bot.isAlive()) {
                    helper.fail("Mató al bot: " + phases + " " + acts + ", golpes recibidos " + bot.hitsTaken);
                }
                return;
            }
            if (++end[0] == 200) {
                FinalEra.LOGGER.info("TITAN barro ganado: fases {}, actos {}, carnes {}, frascos {}, agarradas {}, dados {}, recibidos {}, crecida {}", phases, acts, bot.meats, bot.bottles, bot.grabs, bot.hitsGiven, bot.hitsTaken, most[0]);
                helper.assertTrue(phases.size() == 3, "Se salteó una fase: " + phases);
                helper.assertTrue(most[0] > 300, "La laguna no creció: " + most[0]);
                helper.assertTrue(stage.count(ModBlocks.FLOOD_MUD.get()) == 0 && stage.count(ModBlocks.SWAMP_MUD.get()) == mud, "La laguna no volvió a su tamaño");
                helper.assertTrue(stage.count(Blocks.OAK_PLANKS) == planks, "Rompió la casita");
                helper.assertTrue(stage.site.isBeaten() && stage.count(ModBlocks.TITAN_RIFT.get()) == 1, "No dejó la grieta");
                int hides = stage.level.getEntitiesOfClass(ItemEntity.class, new AABB(stage.center).inflate(40.0), item -> item.getItem().is(ModItems.PHOLIDERPETON_HIDE.get())).stream().mapToInt(item -> item.getItem().getCount()).sum();
                helper.assertTrue(hides == 5, "Dejó " + hides + " cueros");
                done(helper, stage);
            }
        });
    }

    private static boolean stab(Stage stage, int part) {
        stage.titan.invulnerableTime = 0;
        return ((TitanPart) stage.titan.getParts()[part]).hurt(stage.level.damageSources().playerAttack(stage.bot), 2.0F);
    }

    /** Hundido rebota todo; en tierra, no. Con alguien al lado, en la fase 2 la carne no la toca. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 1200)
    public static void enElBarroNoSeLoLastima(GameTestHelper helper) {
        Stage stage = stage(helper, 2);
        TitanPholiderpeton titan = stage.titan;
        stage.bot.setInvulnerable(true);
        helper.runAfterDelay(20, () -> {
            helper.assertFalse(stab(stage, 2), "Lo lastimó hundido");
            titan.skipTo(2);
            titan.act(Act.LURK);
            stage.level.addFreshEntity(new ItemEntity(stage.level, stage.center.getX() + 0.5, stage.center.getY() + 0.1, stage.center.getZ() - 22.5, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BEEF), 0.0, 0.0, 0.0));
            stage.bot.setPos(Vec3.atBottomCenterOf(stage.center.offset(3, 0, -26)));
        });
        boolean[] sniffed = {false};
        helper.onEachTick(() -> {
            if (titan.act() == Act.SNIFF) {
                helper.assertFalse(stab(stage, 2), "Lo lastimó oliendo");
                sniffed[0] = true;
            }
            helper.assertFalse(titan.act() == Act.EAT, "Comió con el jugador al lado");
            if (sniffed[0] && titan.act() == Act.RETURN) {
                titan.act(Act.BEACHED);
                helper.assertTrue(stab(stage, 2) && stab(stage, 5), "Panza arriba no se lo lastima");
                done(helper, stage);
            }
        });
    }

    /** Agarrado: agacharse no sirve; tres golpes, sí; el gancho, también. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 600)
    public static void deLaBocaSeSale(GameTestHelper helper) {
        Stage stage = stage(helper, 3);
        TitanPholiderpeton titan = stage.titan;
        PholiBot bot = stage.bot;
        bot.getAttribute(Attributes.ARMOR).setBaseValue(15.0);
        helper.runAfterDelay(20, () -> {
            titan.skipTo(2);
            seize(titan, bot);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(bot.getVehicle() == titan && titan.act() == Act.DRAG, "No lo agarró: " + titan.act());
            bot.stopRiding();
            helper.assertTrue(bot.getVehicle() == titan, "Se bajó solo");
            for (int i = 0; i < 3; i++) {
                helper.assertTrue(stab(stage, 0), "No le entra en la cabeza");
            }
        });
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(bot.getVehicle() == null, "Con tres golpes no lo soltó");
            seize(titan, bot);
        });
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(bot.getVehicle() == titan, "No lo agarró otra vez");
            bot.setItemInHand(InteractionHand.MAIN_HAND, ModItems.HOOK.toStack());
            bot.setXRot(80.0F);
            ModItems.HOOK.get().use(stage.level, bot, InteractionHand.MAIN_HAND);
        });
        helper.runAfterDelay(56, () -> {
            helper.assertTrue(bot.getVehicle() == null, "El gancho no lo soltó");
            done(helper, stage);
        });
    }

    private static void seize(TitanPholiderpeton titan, PholiBot bot) {
        bot.setPos(titan.position().add(titan.getForward().multiply(1.0, 0.0, 1.0).normalize().scale(8.6)).add(0.0, 1.0, 0.0));
        titan.act(Act.LUNGE);
    }

    /** Un frasco tirado de verdad se hunde, revienta y lo saca a la orilla. En la fase 1, no. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 800)
    public static void elGasLoSacaDelBarro(GameTestHelper helper) {
        Stage stage = stage(helper, 4);
        TitanPholiderpeton titan = stage.titan;
        stage.bot.setInvulnerable(true);
        helper.runAfterDelay(20, () -> {
            titan.act(Act.LURK);
            toss(stage);
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(titan.act() != Act.BLOWN && titan.act() != Act.BEACHED, "Salió en la fase 1");
            titan.skipTo(3);
            titan.act(Act.LURK);
            toss(stage);
        });
        helper.runAfterDelay(155, () -> {
            helper.assertTrue(titan.act() == Act.BEACHED && !titan.isMud(titan.getX(), titan.getZ()), "No quedó en la orilla: " + titan.act() + " " + titan.position());
            done(helper, stage);
        });
    }

    /** Con las botas se camina arriba del barro y se sale a flote; agachado o sin ellas, no. Y siguen siendo de quitina. */
    @GameTest(template = "prueba_grande", batch = BATCH, timeoutTicks = 300)
    public static void lasBotasDeBarro(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(2, 1, 2), new BlockPos(12, 3, 12))) {
            boolean wall = pos.getX() == 2 || pos.getX() == 12 || pos.getZ() == 2 || pos.getZ() == 12;
            helper.setBlock(pos, wall ? Blocks.STONE.defaultBlockState() : ModBlocks.SWAMP_MUD.get().defaultBlockState());
        }
        Player bare = helper.makeMockPlayer(GameType.SURVIVAL);
        Player shod = helper.makeMockPlayer(GameType.SURVIVAL);
        Player sunk = helper.makeMockPlayer(GameType.SURVIVAL);
        shod.setItemSlot(EquipmentSlot.FEET, ModItems.MUD_BOOTS.toStack());
        sunk.setItemSlot(EquipmentSlot.FEET, ModItems.MUD_BOOTS.toStack());
        double top = helper.absoluteVec(new Vec3(0, 4, 0)).y;
        bare.setPos(helper.absoluteVec(new Vec3(4.5, 4.5, 4.5)));
        shod.setPos(helper.absoluteVec(new Vec3(7.5, 4.5, 7.5)));
        sunk.setPos(helper.absoluteVec(new Vec3(10.5, 1.0, 10.5)));
        helper.onEachTick(() -> {
            // No están en el mundo: hay que hacerlos vivir a mano.
            for (Player player : new Player[] {bare, shod, sunk}) {
                player.tick();
            }
        });
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(bare.getY() < top - 0.6, "Sin botas no se hundió: " + (bare.getY() - top));
            helper.assertTrue(Math.abs(shod.getY() - top + 0.0625) < 0.02 && shod.onGround(), "Con botas no quedó parado arriba: " + (shod.getY() - top));
            helper.assertTrue(Math.abs(sunk.getY() - top + 0.0625) < 0.02, "Con botas no salió a flote: " + (sunk.getY() - top));
            helper.assertTrue(shod.getAttributeValue(NeoForgeMod.SWIM_SPEED) > 1.4 && shod.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY) > 0.6, "No nada más rápido");
            shod.setShiftKeyDown(true);
        });
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(shod.getY() < top - 0.6, "Agachado no se hundió: " + (shod.getY() - top));
            shod.setItemSlot(EquipmentSlot.HEAD, ModItems.CHITIN_HELMET.toStack());
            shod.setItemSlot(EquipmentSlot.CHEST, ModItems.CHITIN_CHESTPLATE.toStack());
            shod.setItemSlot(EquipmentSlot.LEGS, ModItems.CHITIN_LEGGINGS.toStack());
            helper.assertTrue(SetArmorItem.wears(shod, ModArmor.CHITIN), "Dejaron de contar como quitina");
            helper.succeed();
        });
    }

    private static void toss(Stage stage) {
        ThrownGasBottle bottle = new ThrownGasBottle(stage.level, stage.bot);
        bottle.setPos(stage.titan.getX(), stage.center.getY() + 4.0, stage.titan.getZ());
        stage.level.addFreshEntity(bottle);
    }
}
