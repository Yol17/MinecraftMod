package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.ThrownGasBottle;
import io.github.yol17.finalera.item.SetArmorItem;
import io.github.yol17.finalera.registry.ModArmor;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanGround;
import io.github.yol17.finalera.titan.TitanConfig;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanMove;
import io.github.yol17.finalera.titan.TitanPart;
import io.github.yol17.finalera.titan.TitanPholiderpeton;
import io.github.yol17.finalera.titan.TitanPholiderpeton.Act;
import io.github.yol17.finalera.titan.TitanWatch;
import java.util.HashMap;
import java.util.List;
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
                if (titan.tickCount % 2500 == 0) {
                    FinalEra.LOGGER.info("TITAN barro va por la fase {} con {} de vida, {} golpes dados y {} recibidos {}", titan.phase(), titan.getHealth(), bot.hitsGiven, bot.hitsTaken, acts);
                }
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
                helper.assertTrue(acts.getOrDefault(Act.EAT, 0) > 0 && acts.getOrDefault(Act.STRANDED, 0) > 0 && acts.getOrDefault(Act.BEACHED, 0) > 0 && acts.getOrDefault(Act.WHIRL, 0) > 0, "Faltó algo: " + acts);
                helper.assertTrue(stage.site.scars.isEmpty(), "Quedaron lomas sin arreglar");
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

    /** Hundido rebota todo. La carne sola no alcanza: si nota a alguien no sale, y si lo ve mientras sale, se vuelve. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 1500)
    public static void soloSaleSiNoNotaANadie(GameTestHelper helper) {
        Stage stage = stage(helper, 2);
        TitanPholiderpeton titan = stage.titan;
        PholiBot bot = stage.bot;
        bot.setInvulnerable(true);
        bot.setPos(Vec3.atBottomCenterOf(stage.center.offset(12, 0, -26)));
        helper.runAfterDelay(20, () -> {
            helper.assertFalse(stab(stage, 2), "Lo lastimó hundido");
            titan.act(Act.LURK);
            stage.level.addFreshEntity(new ItemEntity(stage.level, stage.center.getX() + 5.5, stage.center.getY() - 0.8, stage.center.getZ() - 13.5, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BEEF, 4), 0.0, 0.0, 0.0));
        });
        int[] step = {0};
        int[] time = {0};
        helper.onEachTick(() -> {
            if (++time[0] == 300) {
                step[0] = 1;
            }
            bot.setShiftKeyDown(step[0] == 1 || step[0] == 3);
            if (step[0] == 0) {
                helper.assertFalse(titan.act() == Act.COME || titan.act() == Act.EAT, "Salió con alguien parado a la vista");
            } else if (step[0] == 1 && titan.act() == Act.COME) {
                step[0] = 2;
            } else if (step[0] == 2 && titan.act() == Act.RETURN) {
                step[0] = 3;
            } else if (step[0] == 3 && titan.act() == Act.EAT) {
                helper.assertTrue(stab(stage, 2) && stab(stage, 5), "Comiendo no se lo lastima");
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
            titan.act(Act.LURK);
            titan.force(TitanMove.DRAG);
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
            titan.force(TitanMove.DRAG);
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

    /** El gas solo sirve en la boca abierta. Fuera de eso no le hace nada, y al segundo frasco lo devuelve. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 900)
    public static void elGasSoloEntraPorLaBoca(GameTestHelper helper) {
        Stage stage = stage(helper, 4);
        TitanPholiderpeton titan = stage.titan;
        PholiBot bot = stage.bot;
        bot.getAttribute(Attributes.ARMOR).setBaseValue(15.0);
        boolean[] blown = {false};
        helper.onEachTick(() -> blown[0] |= titan.act() == Act.BLOWN);
        helper.runAfterDelay(20, () -> {
            titan.skipTo(3);
            // Entretenido, para que no ataque por su cuenta.
            titan.act(Act.SINK);
            toss(stage, stage.titan.position().add(0.0, 6.0, 0.0));
        });
        helper.runAfterDelay(64, () -> {
            helper.assertFalse(blown[0], "Le hizo algo fuera de la boca");
            bot.setPos(Vec3.atBottomCenterOf(stage.center.offset(0, 0, -20)));
            bot.setHealth(20.0F);
            titan.act(Act.SINK);
            toss(stage, titan.position().add(0.0, 5.0, 0.0));
        });
        boolean[] swatted = {false};
        helper.onEachTick(() -> swatted[0] |= titan.act() == Act.SWAT);
        helper.runAfterDelay(125, () -> {
            helper.assertTrue(swatted[0], "No devolvió el segundo frasco");
            helper.assertFalse(blown[0], "Le hizo algo fuera de la boca");
            titan.act(Act.BREATHE, TitanConfig.MUD_BREATH.get());
        });
        helper.runAfterDelay(135, () -> toss(stage, titan.maw().add(0.0, 1.5, 0.0)));
        helper.runAfterDelay(185, () -> {
            helper.assertTrue(blown[0] && titan.act() == Act.BEACHED && !titan.isMud(titan.getX(), titan.getZ()), "No quedó en la orilla: " + titan.act() + " " + titan.position());
            helper.assertTrue(stab(stage, 2), "Panza arriba no se lo lastima");
            done(helper, stage);
        });
    }

    /** El remolino se lleva hasta al que está en la orilla. Con el gancho clavado, no. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 500)
    public static void delRemolinoSalvaElGancho(GameTestHelper helper) {
        Stage stage = stage(helper, 5);
        TitanPholiderpeton titan = stage.titan;
        PholiBot held = stage.bot;
        PholiBot loose = new PholiBot(stage.level, Vec3.atBottomCenterOf(stage.center.offset(26, 0, 0)), titan);
        held.setPos(Vec3.atBottomCenterOf(stage.center.offset(0, 0, -26)));
        for (PholiBot bot : List.of(held, loose)) {
            bot.getAttribute(Attributes.ARMOR).setBaseValue(15.0);
        }
        helper.runAfterDelay(20, () -> {
            titan.skipTo(2);
            titan.force(TitanMove.WHIRLPOOL);
            held.setItemInHand(InteractionHand.MAIN_HAND, ModItems.HOOK.toStack());
            held.setXRot(80.0F);
            ModItems.HOOK.get().use(stage.level, held, InteractionHand.MAIN_HAND);
        });
        helper.onEachTick(() -> {
            if (titan.act() == Act.WHIRL) {
                for (PholiBot bot : List.of(held, loose)) {
                    bot.setPos(bot.position().add(bot.getDeltaMovement().multiply(1.0, 0.0, 1.0)));
                    bot.setDeltaMovement(Vec3.ZERO);
                }
            }
        });
        helper.runAfterDelay(20 + TitanConfig.MUD_WHIRL_WARNING.get() + TitanConfig.MUD_WHIRL.get() + 5, () -> {
            helper.assertTrue(!loose.isAlive(), "Sin gancho quedó con " + loose.getHealth() + " en " + loose.position().subtract(Vec3.atBottomCenterOf(stage.center)));
            helper.assertTrue(held.getHealth() == held.getMaxHealth() && held.position().distanceTo(Vec3.atBottomCenterOf(stage.center.offset(0, 0, -26))) < 1.0, "Con el gancho se lo llevó: " + held.getHealth());
            done(helper, stage);
        });
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 6000)
    public static void elNovatoNoLeGanaAlPholiderpeton(GameTestHelper helper) {
        Stage stage = stage(helper, 6);
        stage.titan.guests.clear();
        NovatoTests.lose(helper, stage.titan, Vec3.atBottomCenterOf(stage.center.offset(0, 0, -16)), () -> done(helper, stage));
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

    private static void toss(Stage stage, Vec3 spot) {
        ThrownGasBottle bottle = new ThrownGasBottle(stage.level, stage.bot);
        bottle.setPos(spot);
        stage.level.addFreshEntity(bottle);
    }
}
