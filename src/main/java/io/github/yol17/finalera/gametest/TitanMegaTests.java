package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanConfig;
import io.github.yol17.finalera.titan.TitanGround;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanMeganeura;
import io.github.yol17.finalera.titan.TitanMeganeura.Act;
import io.github.yol17.finalera.titan.TitanPart;
import io.github.yol17.finalera.titan.TitanWatch;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** La pelea de la Meganeura, en el mismo árbol que el de verdad. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class TitanMegaTests {
    private static final String BATCH = "titanes_cielo";

    private record Stage(ServerLevel level, BlockPos center, TitanArenas.Site site, TitanMeganeura titan, MegaBot bot) {
    }

    private static Stage stage(GameTestHelper helper, int number) {
        ServerLevel level = helper.getLevel();
        BlockPos center = new BlockPos(20000 + number * 320, 120, 28000);
        force(level, center, true);
        TitanArenas.Site site = TitanGround.build(level, TitanKind.MEGANEURA, center);
        TitanMeganeura titan = (TitanMeganeura) TitanWatch.spawn(level, site);
        return new Stage(level, center, site, titan, new MegaBot(level, Vec3.atBottomCenterOf(center.offset(0, 0, -26)), titan));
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

    private static boolean stab(Stage stage, int part) {
        stage.titan.invulnerableTime = 0;
        return ((TitanPart) stage.titan.getParts()[part]).hurt(stage.level.damageSources().playerAttack(stage.bot), 2.0F);
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 12000)
    public static void aLaMeganeuraSeLePuedeGanar(GameTestHelper helper) {
        Stage stage = stage(helper, 0);
        TitanMeganeura titan = stage.titan;
        MegaBot bot = stage.bot;
        bot.getAttribute(Attributes.ARMOR).setBaseValue(15.0);
        Map<Integer, Integer> phases = new HashMap<>();
        Map<Act, Integer> acts = new HashMap<>();
        Act[] before = {Act.SLEEP};
        int logs = logs(stage);
        int[] end = {0};
        helper.onEachTick(() -> {
            if (titan.isAlive()) {
                phases.merge(titan.phase(), 1, Integer::sum);
                if (titan.act() != before[0]) {
                    before[0] = titan.act();
                    acts.merge(before[0], 1, Integer::sum);
                }
                bot.play();
                if (titan.stateTime(0.0F) > 500.0F && !titan.isAsleep()) {
                    helper.fail("Se trabó en " + titan.act() + " en " + titan.position().subtract(Vec3.atBottomCenterOf(stage.center)) + " " + acts);
                }
                if (!bot.isAlive()) {
                    helper.fail("Mató al bot: " + phases + " " + acts);
                }
                return;
            }
            if (++end[0] == 110) {
                FinalEra.LOGGER.info("TITAN cielo ganado: fases {}, actos {}, dados {}, recibidos {}, levantadas {}, tiradas {}, viento {}", phases, acts, bot.hitsGiven, bot.hitsTaken, bot.carried, bot.thrown, bot.windiest);
                helper.assertTrue(phases.size() == 3, "Se salteó una fase: " + phases);
                helper.assertTrue(acts.getOrDefault(Act.STUNNED, 0) > 0 && acts.getOrDefault(Act.REST, 0) > 0 && acts.getOrDefault(Act.BUCK, 0) > 0, "Faltó un truco: " + acts);
                helper.assertTrue(phases.values().stream().mapToInt(Integer::intValue).sum() < 9000, "Tardó demasiado: " + phases);
                helper.assertTrue(logs(stage) == logs, "Cambió el árbol: de " + logs + " a " + logs(stage) + " bloques");
                helper.assertTrue(stage.site.isBeaten(), "El campo no quedó ganado");
                int wings = stage.level.getEntitiesOfClass(ItemEntity.class, new AABB(stage.center).inflate(20.0), item -> item.getItem().is(ModItems.MEGANEURA_WING.get())).stream().mapToInt(item -> item.getItem().getCount()).sum();
                helper.assertTrue(wings == 4, "Dejó " + wings + " alas");
                boolean rift = false;
                for (BlockPos pos : BlockPos.betweenClosed(stage.center.offset(-9, -1, -9), stage.center.offset(9, 6, 9))) {
                    rift |= stage.level.getBlockState(pos).is(ModBlocks.TITAN_RIFT.get());
                }
                helper.assertTrue(rift, "No dejó la grieta en el hueco");
                done(helper, stage);
            }
        });
    }

    private static int logs(Stage stage) {
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(stage.center.offset(-30, 0, -30), stage.center.offset(30, 88, 30))) {
            found += stage.level.isEmptyBlock(pos) || stage.level.getBlockState(pos).is(ModBlocks.TITAN_RIFT.get()) ? 0 : 1;
        }
        return found;
    }

    /** Volando rebota; el rayo la baja solo si está cerca de la punta. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 900)
    public static void volandoNoSeLaLastima(GameTestHelper helper) {
        Stage stage = stage(helper, 1);
        TitanMeganeura titan = stage.titan;
        stage.bot.setInvulnerable(true);
        // Lejos de cualquier punta: el rayo cae en el vacío.
        stage.bot.setPos(Vec3.atBottomCenterOf(stage.center.offset(0, 0, -34)));
        helper.runAfterDelay(20, () -> titan.skipTo(2));
        int[] bolts = {0};
        Act[] before = {Act.SLEEP};
        helper.onEachTick(() -> {
            Act act = titan.act();
            if (act == Act.CIRCLE || act == Act.AIM || act == Act.DASH) {
                helper.assertFalse(stab(stage, 1), "Lo lastimó volando");
            }
            helper.assertFalse(act == Act.SHOCK, "El rayo la agarró de lejos");
            if (before[0] == Act.DASH && act == Act.CIRCLE && ++bolts[0] == 2) {
                done(helper, stage);
            }
            before[0] = act;
        });
    }

    /** Con la quitina completa el rayo no hace nada; sin ella, mata. */
    @GameTest(template = "prueba_vacia", batch = BATCH)
    public static void laQuitinaSalvaDelRayo(GameTestHelper helper) {
        Player bare = helper.makeMockPlayer(GameType.SURVIVAL);
        Player clad = helper.makeMockPlayer(GameType.SURVIVAL);
        clad.setItemSlot(EquipmentSlot.HEAD, ModItems.CHITIN_HELMET.toStack());
        clad.setItemSlot(EquipmentSlot.CHEST, ModItems.CHITIN_CHESTPLATE.toStack());
        clad.setItemSlot(EquipmentSlot.LEGS, ModItems.CHITIN_LEGGINGS.toStack());
        clad.setItemSlot(EquipmentSlot.FEET, ModItems.MUD_BOOTS.toStack());
        for (Player player : new Player[] {bare, clad}) {
            player.hurt(helper.getLevel().damageSources().lightningBolt(), TitanConfig.SKY_BOLT.get().floatValue());
        }
        helper.assertTrue(bare.getHealth() <= 0.0F && clad.getHealth() == clad.getMaxHealth(), "Quedaron con " + bare.getHealth() + " y " + clad.getHealth());
        helper.succeed();
    }

    /** Por el aire: agachándose no se baja; con el gancho se pasa al lomo; sin agarrarse, el corcoveo lo tira. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 900)
    public static void delLomoSeCaeElQueNoSeAgarra(GameTestHelper helper) {
        Stage stage = stage(helper, 2);
        TitanMeganeura titan = stage.titan;
        MegaBot bot = stage.bot;
        bot.getAttribute(Attributes.ARMOR).setBaseValue(15.0);
        bot.setPos(Vec3.atBottomCenterOf(stage.center.offset(0, 0, -34)));
        helper.runAfterDelay(20, () -> titan.skipTo(3));
        int[] step = {0};
        int[] since = {0};
        helper.onEachTick(() -> {
            since[0]++;
            if (step[0] == 0 && titan.act() == Act.CARRY) {
                bot.stopRiding();
                helper.assertTrue(bot.getVehicle() == titan, "Se bajó solo");
                step[0] = 1;
                since[0] = 0;
            } else if (step[0] == 1 && since[0] == 15) {
                ModItems.HOOK.get().use(stage.level, bot, InteractionHand.MAIN_HAND);
                step[0] = 2;
                since[0] = 0;
            } else if (step[0] == 2 && since[0] == 4) {
                helper.assertTrue(titan.act() == Act.RIDDEN && bot.getVehicle() == titan, "No se pasó al lomo: " + titan.act());
                helper.assertTrue(stab(stage, 1), "Desde el lomo no le entra");
            } else if (step[0] == 2 && titan.act() == Act.BUCK) {
                step[0] = 3;
            } else if (step[0] == 3 && titan.act() == Act.RIDDEN) {
                helper.assertTrue(bot.getVehicle() == titan, "Agarrado, igual lo tiró");
                bot.stopUsingItem();
                step[0] = 4;
            } else if (step[0] == 4 && titan.act() == Act.CIRCLE) {
                helper.assertTrue(bot.getVehicle() == null, "Sin agarrarse no lo tiró");
                done(helper, stage);
            }
        });
    }

    /** Si se van, vuelve a dormir al hueco. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 900)
    public static void laMeganeuraVuelveADormir(GameTestHelper helper) {
        Stage stage = stage(helper, 3);
        helper.runAfterDelay(20, () -> stage.titan.skipTo(2));
        helper.runAfterDelay(120, () -> stage.bot.setPos(stage.bot.position().add(0.0, 0.0, -90.0)));
        helper.succeedWhen(() -> {
            helper.assertTrue(stage.titan.isAsleep() && stage.titan.getHealth() == stage.titan.getMaxHealth() && stage.titan.position().distanceTo(Vec3.atBottomCenterOf(stage.center)) < 1.0,
                    "Está " + stage.titan.act() + " en " + stage.titan.position());
            TitanGround.clear(stage.level, stage.site);
        });
    }

    /** Caerse desde lo más alto duele, pero no mata. Con ella dormida, es una caída cualquiera. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 200)
    public static void caerseDelArbolNoMata(GameTestHelper helper) {
        Stage stage = stage(helper, 4);
        stage.bot.setPos(Vec3.atBottomCenterOf(stage.center.offset(0, 0, -34)));
        helper.runAfterDelay(20, () -> {
            stage.titan.skipTo(1);
            stage.bot.causeFallDamage(70.0F, 1.0F, stage.level.damageSources().fall());
            helper.assertTrue(stage.bot.getHealth() == 12.0F, "Despierta, quedó con " + stage.bot.getHealth());
            stage.titan.act(Act.SLEEP);
            stage.bot.invulnerableTime = 0;
            stage.bot.causeFallDamage(70.0F, 1.0F, stage.level.damageSources().fall());
            helper.assertTrue(stage.bot.getHealth() <= 0.0F, "Dormida, quedó con " + stage.bot.getHealth());
            done(helper, stage);
        });
    }

    /** Con el planeador en la mano se baja despacio y sin lastimarse; agachado se cae. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 200)
    public static void elPlaneador(GameTestHelper helper) {
        Player glides = helper.makeMockPlayer(GameType.SURVIVAL);
        Player falls = helper.makeMockPlayer(GameType.SURVIVAL);
        glides.setItemInHand(InteractionHand.OFF_HAND, ModItems.GLIDER.toStack());
        falls.setItemInHand(InteractionHand.OFF_HAND, ModItems.GLIDER.toStack());
        falls.setShiftKeyDown(true);
        Vec3 start = helper.absoluteVec(new Vec3(1.5, 60.0, 1.5));
        glides.setPos(start);
        falls.setPos(start.add(2.0, 0.0, 0.0));
        helper.onEachTick(() -> {
            glides.tick();
            falls.tick();
        });
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(start.y - glides.getY() < 6.0 && glides.fallDistance < 1.0F, "Bajó " + (start.y - glides.getY()) + ", caída " + glides.fallDistance);
            helper.assertTrue(glides.position().subtract(start).horizontalDistance() > 12.0, "Avanzó " + glides.position().subtract(start).horizontalDistance());
            helper.assertTrue(start.y - falls.getY() > 25.0, "Agachado no se cae: " + (start.y - falls.getY()));
            helper.succeed();
        });
    }
}
