package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEffects;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanConfig;
import io.github.yol17.finalera.titan.TitanGround;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanMeganeura;
import io.github.yol17.finalera.titan.TitanMeganeura.Act;
import io.github.yol17.finalera.titan.TitanMove;
import io.github.yol17.finalera.titan.TitanPart;
import io.github.yol17.finalera.titan.TitanWatch;
import java.util.HashMap;
import java.util.List;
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
                helper.assertTrue(acts.getOrDefault(Act.STUNNED, 0) > 0 && acts.getOrDefault(Act.REST, 0) > 0 && acts.getOrDefault(Act.BUCK, 0) > 0 && acts.getOrDefault(Act.TEMPEST, 0) > 0, "Faltó un truco: " + acts);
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

    /** Volando rebota, y el rayo a ella no la baja: la carga. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 900)
    public static void elRayoLaCargaYNoLaLastima(GameTestHelper helper) {
        Stage stage = stage(helper, 1);
        TitanMeganeura titan = stage.titan;
        stage.bot.setInvulnerable(true);
        stage.bot.setPos(Vec3.atBottomCenterOf(stage.center.offset(0, 0, -34)));
        helper.runAfterDelay(20, () -> titan.skipTo(2));
        helper.runAfterDelay(90, () -> titan.light(stage.site.arena().points(TitanArena.TIP).getFirst()));
        float[] health = {0.0F};
        helper.onEachTick(() -> {
            Act act = titan.act();
            if (act == Act.CIRCLE || act == Act.AIM || act == Act.DASH || act == Act.CHASER) {
                helper.assertFalse(stab(stage, 1), "Lo lastimó volando");
            }
            helper.assertFalse(act == Act.SHOCK, "El rayo la bajó");
            if (titan.litTip() != null) {
                // La trae al lado de la punta.
                health[0] = titan.getHealth();
                titan.setPos(Vec3.atBottomCenterOf(titan.litTip()).add(4.0, 1.0, 0.0));
            } else if (titan.isFurious()) {
                helper.assertTrue(titan.getHealth() == health[0], "El rayo la lastimó");
                done(helper, stage);
            }
        });
    }

    /** En la punta encendida: con la quitina completa queda cargado, y si ella lo embiste, cae. Sin quitina, lo mata. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 900)
    public static void elQueSeCargaEsElJugador(GameTestHelper helper) {
        Stage stage = stage(helper, 5);
        TitanMeganeura titan = stage.titan;
        MegaBot clad = stage.bot;
        MegaBot bare = new MegaBot(stage.level, clad.position(), titan);
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            bare.setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
        }
        Vec3 tip = Vec3.atBottomCenterOf(stage.site.arena().points(TitanArena.TIP).getFirst());
        helper.runAfterDelay(20, () -> titan.skipTo(2));
        helper.runAfterDelay(60, () -> titan.light(BlockPos.containing(tip)));
        helper.onEachTick(() -> {
            clad.setPos(tip);
            bare.setPos(tip.add(1.0, 0.0, 0.0));
            if (!clad.hasEffect(ModEffects.CHARGED)) {
                clad.setHealth(20.0F);
            } else {
                helper.assertTrue(!bare.isAlive(), "Sin quitina quedó con " + bare.getHealth());
            }
            if (titan.act() == Act.SHOCK) {
                helper.assertFalse(clad.hasEffect(ModEffects.CHARGED), "Sigue cargado después del golpe");
                done(helper, stage);
            }
        });
    }

    /** En todo el árbol no hay dónde estar, salvo los huecos. Tiene que haber uno cerca de cada plataforma, y que entre uno parado. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 900)
    public static void deLaTempestadSalvanLosHuecos(GameTestHelper helper) {
        Stage stage = stage(helper, 6);
        TitanMeganeura titan = stage.titan;
        List<BlockPos> hollows = stage.site.arena().points(TitanArena.HOLLOW);
        helper.assertTrue(hollows.size() == 9, "Hay " + hollows.size() + " huecos");
        MegaBot out = stage.bot;
        MegaBot in = new MegaBot(stage.level, out.position(), titan);
        for (BlockPos hollow : hollows) {
            in.setPos(Vec3.atBottomCenterOf(hollow));
            helper.assertTrue(stage.level.noBlockCollision(in, in.getBoundingBox()), "No se entra en " + hollow.subtract(stage.center));
            helper.assertTrue(titan.isSheltered(in), "No tapa el de " + hollow.subtract(stage.center));
            helper.assertTrue(!stage.level.isEmptyBlock(hollow.below()), "Sin piso el de " + hollow.subtract(stage.center));
        }
        for (BlockPos perch : stage.site.arena().points(TitanArena.PERCH)) {
            out.setPos(Vec3.atBottomCenterOf(perch));
            helper.assertFalse(titan.isSheltered(out), "La plataforma de " + perch.subtract(stage.center) + " cuenta como hueco");
        }
        helper.runAfterDelay(20, () -> {
            titan.skipTo(2);
            titan.force(TitanMove.TEMPEST);
        });
        helper.runAfterDelay(20 + TitanConfig.SKY_TEMPEST_WARNING.get() + TitanConfig.SKY_TEMPEST.get(), () -> {
            helper.assertTrue(!out.isAlive() && in.getHealth() == in.getMaxHealth(), "Afuera quedó con " + out.getHealth() + ", adentro con " + in.getHealth());
            done(helper, stage);
        });
    }

    /** La soga sale, se clava y arrastra; recién al llegar lo sube. Un volantazo la corta. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 900)
    public static void laSogaArrastraYSeCorta(GameTestHelper helper) {
        Stage stage = stage(helper, 7);
        TitanMeganeura titan = stage.titan;
        MegaBot bot = stage.bot;
        bot.setInvulnerable(true);
        Vec3 spot = Vec3.atBottomCenterOf(stage.center.offset(38, 34, 0));
        int[] step = {0};
        int[] since = {0};
        double[] far = {0.0};
        helper.runAfterDelay(20, () -> {
            titan.skipTo(3);
            step[0] = 1;
            since[0] = 0;
        });
        helper.onEachTick(() -> {
            since[0]++;
            if ((step[0] == 1 || step[0] == 3) && since[0] < 3) {
                titan.hover();
                // Los pedazos se acomodan recién en el tick de ella.
                titan.setPos(spot.add(0.0, 4.0, 18.0));
                titan.act(Act.CIRCLE, 1);
                return;
            }
            if (step[0] == 1 || step[0] == 3) {
                bot.setPos(spot);
                bot.setDeltaMovement(Vec3.ZERO);
                titan.act(step[0] == 1 ? Act.CIRCLE : Act.SWERVE, step[0] == 1 ? 1 : 6);
                Vec3 way = titan.getParts()[1].getBoundingBox().getCenter().subtract(bot.getEyePosition());
                bot.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
                bot.setXRot((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
                ModItems.HOOK.get().use(stage.level, bot, InteractionHand.MAIN_HAND);
                helper.assertTrue(bot.isUsingItem() && bot.getVehicle() == null, "Se subió de un salto");
                far[0] = way.length();
                step[0]++;
                since[0] = 0;
            } else if (step[0] == 2) {
                bot.getUseItem().onUseTick(stage.level, bot, 100);
                bot.setPos(bot.position().add(bot.getDeltaMovement()));
                if (bot.getVehicle() == titan) {
                    helper.assertTrue(since[0] >= 12 && titan.act() == Act.RIDDEN, "Llegó en " + since[0] + " ticks desde " + far[0]);
                    bot.stopRiding();
                    bot.stopUsingItem();
                    step[0] = 3;
                    since[0] = 0;
                }
                helper.assertTrue(since[0] < 80, "No llegó nunca: a " + titan.position().distanceTo(bot.position()));
            } else if (step[0] == 4) {
                if (bot.isUsingItem()) {
                    bot.getUseItem().onUseTick(stage.level, bot, 100);
                } else {
                    helper.assertTrue(bot.getVehicle() == null, "El volantazo no la cortó");
                    done(helper, stage);
                }
                helper.assertTrue(since[0] < 40, "No se cortó");
            }
        });
    }

    /** La última fase arranca atacando: no se deja enganchar hasta que vino a buscarlo, y al que tira lo persigue. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 1600)
    public static void enLaUltimaFaseAtacaAntesDeCansarse(GameTestHelper helper) {
        Stage stage = stage(helper, 11);
        TitanMeganeura titan = stage.titan;
        MegaBot bot = stage.bot;
        bot.setInvulnerable(true);
        BlockPos deck = titan.arena().points(TitanArena.PERCH).stream().min(java.util.Comparator.comparingInt(BlockPos::getY)).orElseThrow();
        List<Act> seen = new java.util.ArrayList<>();
        int[] step = {0};
        helper.runAfterDelay(20, () -> titan.skipTo(2));
        helper.runAfterDelay(40, () -> {
            titan.setHealth(titan.getMaxHealth() * 0.33F);
            step[0] = 1;
        });
        helper.onEachTick(() -> {
            if (!bot.isPassenger()) {
                bot.setPos(Vec3.atBottomCenterOf(deck));
                bot.setDeltaMovement(Vec3.ZERO);
            }
            if (step[0] == 0 || titan.phase() != 3) {
                return;
            }
            if (seen.isEmpty() || seen.getLast() != titan.act()) {
                seen.add(titan.act());
            }
            if (step[0] == 1 && seen.size() > 1) {
                helper.assertTrue(seen.contains(Act.DASH) || !titan.isSteady(), "Se dejaba enganchar sin haber atacado: " + seen);
                if (titan.act() == Act.CARRY) {
                    titan.force(TitanMove.BUCK);
                    step[0] = 2;
                }
            } else if (step[0] == 2 && !bot.isPassenger()) {
                helper.assertTrue(titan.act() == Act.AIM && !titan.isSteady(), "Lo tiró y no lo persigue: " + titan.act());
                step[0] = 3;
            } else if (step[0] == 3 && titan.act() == Act.CARRY) {
                step[0] = 4;
                titan.free(false);
            } else if (step[0] == 4 && titan.isSteady()) {
                helper.assertTrue(seen.contains(Act.CHASER), "Se cansó sin tirarle los rayos: " + seen);
                FinalEra.LOGGER.info("TITAN cielo, ultima fase: {}", seen);
                done(helper, stage);
            }
        });
    }

    /** Por el aire: agachándose no se baja; con el gancho se pasa al lomo; sin agarrarse, el corcoveo lo tira. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 900)
    public static void delLomoSeCaeElQueNoSeAgarra(GameTestHelper helper) {
        Stage stage = stage(helper, 2);
        TitanMeganeura titan = stage.titan;
        MegaBot bot = stage.bot;
        bot.setPos(Vec3.atBottomCenterOf(stage.center.offset(0, 0, -34)));
        helper.runAfterDelay(20, () -> {
            titan.skipTo(3);
            titan.setPos(Vec3.atBottomCenterOf(stage.center.offset(0, 40, -34)));
            titan.force(TitanMove.CARRY);
        });
        int[] step = {0};
        int[] since = {0};
        helper.onEachTick(() -> {
            since[0]++;
            if (step[0] == 0 && titan.act() == Act.CARRY) {
                bot.stopRiding();
                helper.assertTrue(bot.getVehicle() == titan, "Se bajó solo");
                step[0] = 1;
                since[0] = 0;
            } else if (step[0] == 1 && since[0] == 26) {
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
                titan.force(TitanMove.BUCK);
                step[0] = 4;
            } else if (step[0] == 4 && bot.getVehicle() == null) {
                helper.assertTrue(titan.act() == Act.AIM && !titan.isSteady(), "Lo tiró y se quedó dando vueltas: " + titan.act());
                done(helper, stage);
            }
        });
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 6000)
    public static void elNovatoNoLeGanaALaMeganeura(GameTestHelper helper) {
        Stage stage = stage(helper, 8);
        stage.titan.guests.clear();
        NovatoTests.lose(helper, stage.titan, Vec3.atBottomCenterOf(stage.center.offset(0, 0, -26)), () -> done(helper, stage));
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
            helper.assertTrue(stage.bot.getHealth() == 16.0F, "Despierta, quedó con " + stage.bot.getHealth());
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
