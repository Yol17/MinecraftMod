package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.TitanFireBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanArthropleura;
import io.github.yol17.finalera.titan.TitanArthropleura.Act;
import io.github.yol17.finalera.titan.TitanConfig;
import io.github.yol17.finalera.titan.TitanGround;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanPart;
import io.github.yol17.finalera.titan.TitanRifts;
import io.github.yol17.finalera.titan.TitanWatch;
import io.github.yol17.finalera.world.Era;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Las peleas de los titanes. Cada prueba arma su propio campo, lejos de las demás. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class TitanTests {
    private static final String BATCH = "titanes";

    /** Un campo con su titán y un jugador. */
    private record Stage(ServerLevel level, BlockPos center, TitanArenas.Site site, TitanArthropleura titan, TitanBot bot) {
    }

    private static Stage stage(GameTestHelper helper, int number) {
        ServerLevel level = helper.getLevel();
        BlockPos center = new BlockPos(20000 + number * 320, 120, 20000);
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                level.setChunkForced((center.getX() >> 4) + x, (center.getZ() >> 4) + z, true);
            }
        }
        TitanArenas.Site site = TitanGround.build(level, TitanKind.ARTHROPLEURA, center);
        TitanArthropleura titan = (TitanArthropleura) TitanWatch.spawn(level, site);
        return new Stage(level, center, site, titan, new TitanBot(level, Vec3.atBottomCenterOf(center.offset(0, 0, -26)), titan));
    }

    /** En su campo se callan los animales: si un titán, o lo que se le tira, contara como animal, la pelea sería muda. */
    @GameTest(template = "prueba_vacia", batch = "titanes_sonido")
    public static void titansAreHeardInTheirField(GameTestHelper helper) {
        for (var type : List.of(ModEntities.TITAN_ARTHROPLEURA, ModEntities.TITAN_PHOLIDERPETON, ModEntities.TITAN_MEGANEURA, ModEntities.GAS_BOTTLE, ModEntities.TAR_BOMB, ModEntities.DNA_DART, ModEntities.BOLAS)) {
            SoundSource source = type.get().create(helper.getLevel()).getSoundSource();
            helper.assertTrue(source != SoundSource.NEUTRAL && source != SoundSource.AMBIENT, type.getId() + " queda mudo en el campo: " + source);
        }
        helper.succeed();
    }

    private static void done(GameTestHelper helper, Stage stage) {
        TitanGround.clear(stage.level, stage.site);
        ServerLevel level = stage.level;
        for (int x = -4; x <= 4; x++) {
            for (int z = -4; z <= 4; z++) {
                level.setChunkForced((stage.center.getX() >> 4) + x, (stage.center.getZ() >> 4) + z, false);
            }
        }
        helper.succeed();
    }

    private static boolean stab(Stage stage, int part) {
        stage.titan.invulnerableTime = 0;
        return ((TitanPart) stage.titan.getParts()[part]).hurt(stage.level.damageSources().playerAttack(stage.bot), 10.0F);
    }

    @GameTest(template = "prueba_vacia", batch = BATCH)
    public static void elCampoSeGuardaYJuntaSusPuntos(GameTestHelper helper) {
        TitanArena one = TitanArena.at(TitanKind.MEGANEURA, new BlockPos(-90000, 70, 5), 30).with(TitanArena.TIP, new BlockPos(1, 2, 3));
        TitanArenas all = new TitanArenas();
        all.add(one);
        all.add(TitanArena.at(TitanKind.MEGANEURA, one.center(), 30).with(TitanArena.TIP, new BlockPos(1, 2, 3), new BlockPos(4, 5, 6)).with(TitanArena.PERCH, new BlockPos(7, 8, 9)));
        helper.assertTrue(all.all().size() == 1, "Lo anotó dos veces");
        TitanArena joined = all.all().getFirst().arena();
        helper.assertTrue(joined.points(TitanArena.TIP).size() == 2 && joined.points(TitanArena.PERCH).size() == 1 && joined.points("nada").isEmpty(), "No juntó los puntos: " + joined);
        CompoundTag tag = all.save(new CompoundTag(), helper.getLevel().registryAccess());
        TitanArena back = TitanArena.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag.getList("Sites", 10).getCompound(0).get("Arena")).getOrThrow();
        helper.assertTrue(back.equals(joined), "No se guarda igual: " + back);
        helper.succeed();
    }

    /** Con la quitina común se muere a los 5 golpes. Con el equipo fuerte (19 de armadura y 4 de dureza) se aguantan más. */
    @GameTest(template = "prueba_vacia", batch = BATCH)
    public static void losGolpesQueSeAguantan(GameTestHelper helper) {
        TitanArthropleura titan = ModEntities.TITAN_ARTHROPLEURA.get().create(helper.getLevel());
        int armor = 0;
        float tough = 0.0F;
        for (var item : List.of(ModItems.CHITIN_HELMET, ModItems.CHITIN_CHESTPLATE, ModItems.CHITIN_LEGGINGS, ModItems.CHITIN_BOOTS)) {
            armor += ((ArmorItem) item.get()).getDefense();
            tough += ((ArmorItem) item.get()).getToughness();
        }
        for (double damage : new double[] {TitanConfig.DAMAGE.get(), TitanConfig.ROLL_DAMAGE.get(), TitanConfig.MUD_DAMAGE.get(), TitanConfig.SKY_DAMAGE.get()}) {
            int common = blows(helper, titan, damage, armor, tough);
            int strong = blows(helper, titan, damage, 19, 4);
            FinalEra.LOGGER.info("TITAN golpes: sin nada {}, quitina ({} y {}) {}, equipo fuerte {}", blows(helper, titan, damage, 0, 0), armor, tough, common, strong);
            helper.assertTrue(common == 5, "Con quitina muere al golpe " + common);
            helper.assertTrue(strong >= 7 && strong <= 9, "Con el equipo fuerte muere al golpe " + strong);
        }
        helper.succeed();
    }

    private static int blows(GameTestHelper helper, TitanArthropleura titan, double damage, double armor, double tough) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getAttribute(Attributes.ARMOR).setBaseValue(armor);
        player.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(tough);
        int count = 0;
        while (player.getHealth() > 0.0F && count < 60) {
            player.invulnerableTime = 0;
            player.hurt(helper.getLevel().damageSources().mobAttack(titan), (float) damage);
            count++;
        }
        return count;
    }

    /** La pelea entera, jugada como hay que jugarla: con troncos, frascos y golpes a lo que brilla. No rompe nada y deja el premio y la grieta. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 9000)
    public static void sePuedeGanar(GameTestHelper helper) {
        play(helper, 0, new Vec3(0.0, 0.0, -26.0));
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 9000)
    public static void sePuedeGanarDesdeOtroLado(GameTestHelper helper) {
        play(helper, 5, new Vec3(22.0, 0.0, 14.0));
    }

    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 9000)
    public static void sePuedeGanarDesdeCerca(GameTestHelper helper) {
        play(helper, 6, new Vec3(-9.0, 0.0, 6.0));
    }

    private static void play(GameTestHelper helper, int number, Vec3 start) {
        Stage stage = stage(helper, number);
        stage.bot.setPos(Vec3.atBottomCenterOf(stage.center).add(start));
        TitanArthropleura titan = stage.titan;
        TitanBot bot = stage.bot;
        // Con la quitina puesta.
        bot.getAttribute(Attributes.ARMOR).setBaseValue(15.0);
        Map<Integer, Integer> phases = new HashMap<>();
        Map<Act, Integer> acts = new HashMap<>();
        Act[] before = {Act.SLEEP};
        // Una casita puesta en el medio del campo.
        BlockPos house = stage.center.offset(6, 0, 3);
        for (BlockPos wall : BlockPos.betweenClosed(house, house.offset(2, 0, 2))) {
            stage.level.setBlockAndUpdate(wall, Blocks.OAK_PLANKS.defaultBlockState());
        }
        int peat = count(stage, ModBlocks.PEAT.get().defaultBlockState());
        int logs = count(stage, ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState());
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
                    FinalEra.LOGGER.info("TITAN tierra va por la fase {} con {} de vida, {} golpes dados y {} recibidos {}", titan.phase(), titan.getHealth(), bot.hitsGiven, bot.hitsTaken, acts);
                }
                if (titan.stateTime(0.0F) > 260.0F && !titan.isAsleep()) {
                    helper.fail("Se trabó en " + titan.act() + " en " + titan.position().subtract(Vec3.atBottomCenterOf(stage.center)) + ", el bot en " + bot.position().subtract(Vec3.atBottomCenterOf(stage.center)) + " " + acts);
                }
                if (!bot.isAlive()) {
                    helper.fail("Mató al bot: " + phases + " " + acts + ", golpes recibidos " + bot.hitsTaken);
                }
                return;
            }
            if (++end[0] == 110) {
                FinalEra.LOGGER.info("TITAN ganado: fases {}, actos {}, frascos {}, golpes dados {}, recibidos {}", phases, acts, bot.bottles, bot.hitsGiven, bot.hitsTaken);
                helper.assertTrue(phases.values().stream().mapToInt(Integer::intValue).sum() < 8500, "Tardó demasiado: " + phases + acts);
                helper.assertTrue(phases.size() == 3, "Se salteó una fase: " + phases);
                helper.assertTrue(count(stage, ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState()) == logs && count(stage, Blocks.OAK_PLANKS.defaultBlockState()) == 9, "Rompió algo: " + count(stage, ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState()) + " troncos de " + logs);
                helper.assertTrue(count(stage, ModBlocks.PEAT.get().defaultBlockState()) == peat && count(stage, ModBlocks.TITAN_FIRE.get().defaultBlockState()) < 200 && stage.site.scars.isEmpty(), "El piso no volvió: " + count(stage, ModBlocks.PEAT.get().defaultBlockState()) + " de " + peat);
                helper.assertTrue(acts.getOrDefault(Act.OPEN, 0) > 1 && acts.getOrDefault(Act.BLAZE, 0) > 0 && acts.getOrDefault(Act.BREACH, 0) > 3, "Faltó algo: " + acts);
                helper.assertTrue(stage.site.isBeaten(), "El campo no quedó ganado");
                BlockPos rift = find(stage, ModBlocks.TITAN_RIFT.get().defaultBlockState());
                helper.assertTrue(rift != null, "No dejó la grieta");
                int plates = stage.level.getEntitiesOfClass(ItemEntity.class, new AABB(rift).inflate(12.0), item -> item.getItem().is(ModItems.ARTHROPLEURA_PLATE.get())).stream().mapToInt(item -> item.getItem().getCount()).sum();
                helper.assertTrue(plates == 4, "Dejó " + plates + " placas");
                catchRift(helper, stage, rift);
                done(helper, stage);
            }
        });
    }

    /** El gas de un frasco, adentro de un pozo y rodeado de turba, explota sin romper el piso. */
    @GameTest(template = "prueba_vacia", batch = BATCH)
    public static void elGasNoRompeElCampo(GameTestHelper helper) {
        Stage stage = stage(helper, 11);
        BlockPos hole = stage.center.offset(4, -1, 4);
        stage.level.setBlock(hole, ModBlocks.SWAMP_GAS.get().defaultBlockState(), 2);
        int peat = count(stage, ModBlocks.PEAT.get().defaultBlockState());
        io.github.yol17.finalera.gas.GasPocket.ignite(stage.level, hole);
        helper.assertTrue(stage.level.isEmptyBlock(hole), "No explotó");
        helper.assertTrue(count(stage, ModBlocks.PEAT.get().defaultBlockState()) == peat, "Rompió el piso del campo");
        done(helper, stage);
    }

    private static void catchRift(GameTestHelper helper, Stage stage, BlockPos rift) {
        TitanRifts rifts = TitanRifts.get(stage.level.getServer());
        rifts.forget(TitanKind.ARTHROPLEURA);
        int had = rifts.count(Era.PANTANO);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(rift), Direction.UP, rift, false);
        BlockState state = stage.level.getBlockState(rift);
        state.useItemOn(player.getMainHandItem(), stage.level, player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(stage.level.getBlockState(rift).is(ModBlocks.TITAN_RIFT.get()) && !rifts.has(TitanKind.ARTHROPLEURA), "Sin ámbar, la grieta no esperó");
        player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.AMBER.toStack(2));
        state.useItemOn(player.getMainHandItem(), stage.level, player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(stage.level.isEmptyBlock(rift) && rifts.has(TitanKind.ARTHROPLEURA) && player.getMainHandItem().getCount() == 1, "El ámbar no la atrapó");
        helper.assertTrue(rifts.count(Era.QUEMADO) == had + 1, "No contó la grieta");
        rifts.forget(TitanKind.ARTHROPLEURA);
    }

    private static int count(Stage stage, BlockState state) {
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(stage.center.offset(-36, -1, -36), stage.center.offset(36, 11, 36))) {
            found += stage.level.getBlockState(pos).is(state.getBlock()) ? 1 : 0;
        }
        return found;
    }

    private static BlockPos find(Stage stage, BlockState state) {
        for (BlockPos pos : BlockPos.betweenClosed(stage.center.offset(-36, -1, -36), stage.center.offset(36, 11, 36))) {
            if (stage.level.getBlockState(pos).is(state.getBlock())) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** Con costras, todo rebota; mareado, solo entra en la parte que levanta. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 400)
    public static void losGolpesRebotan(GameTestHelper helper) {
        Stage stage = stage(helper, 1);
        TitanArthropleura titan = stage.titan;
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(titan.isAsleep() && titan.crusts() == 12, "No arranca dormido y entero");
            helper.assertFalse(stab(stage, 0), "Lo lastimó con las costras puestas");
            helper.assertTrue(titan.act() == Act.ROAR, "El golpe no lo despertó");
            for (int part = 0; part < titan.getParts().length; part++) {
                helper.assertFalse(stab(stage, part), "Lo lastimó en el pedazo " + part);
            }
            helper.assertFalse(titan.hurt(stage.level.damageSources().playerAttack(stage.bot), 10.0F), "Entró por el cuerpo entero");
            helper.assertTrue(titan.getHealth() == titan.getMaxHealth(), "Perdió vida");
            titan.skipTo(3);
            titan.act(Act.OPEN);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(titan.act() == Act.OPEN, "No quedó mareado: " + titan.act());
            float before = titan.getHealth();
            helper.assertFalse(stab(stage, 5), "Entró en el lomo");
            helper.assertTrue(stab(stage, 1) && titan.getHealth() == before - 10.0F, "No entró en la panza: " + before + " a " + titan.getHealth());
            done(helper, stage);
        });
    }

    /** Quedarse quieto atrás de un tronco no sirve para sacarle las costras gratis: lo rodea. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 700)
    public static void alQueSeEscondeLoRodea(GameTestHelper helper) {
        Stage stage = stage(helper, 7);
        TitanArthropleura titan = stage.titan;
        // Un tronco solo, justo en el medio de los dos.
        for (BlockPos tree : TitanGround.trees(stage.center)) {
            for (BlockPos log : BlockPos.betweenClosed(tree, tree.offset(2, 9, 2))) {
                stage.level.setBlockAndUpdate(log, Blocks.AIR.defaultBlockState());
            }
        }
        for (BlockPos log : BlockPos.betweenClosed(stage.center.offset(-1, 0, 15), stage.center.offset(1, 9, 17))) {
            stage.level.setBlockAndUpdate(log, ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState());
        }
        stage.bot.setInvulnerable(true);
        stage.bot.setPos(Vec3.atBottomCenterOf(stage.center.offset(0, 0, 22)));
        helper.runAfterDelay(20, () -> titan.act(Act.AIM));
        boolean[] charged = {false};
        helper.onEachTick(() -> {
            if (titan.act() == Act.CHARGE) {
                charged[0] = true;
            } else if (charged[0]) {
                helper.assertTrue(titan.crusts() == 12, "Se dio contra el tronco que tenía a la vista");
                done(helper, stage);
            }
        });
    }

    /** Si se van, vuelve a su lugar, entero y dormido. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 600)
    public static void siSeVanSeCura(GameTestHelper helper) {
        Stage stage = stage(helper, 2);
        TitanArthropleura titan = stage.titan;
        helper.runAfterDelay(20, () -> titan.skipTo(2));
        helper.runAfterDelay(90, () -> {
            helper.assertTrue(titan.crusts() == TitanConfig.SECOND_PHASE.get() && titan.getHealth() < titan.getMaxHealth(), "No estaba peleando");
            stage.bot.setPos(stage.bot.position().add(0.0, 0.0, -60.0));
        });
        helper.runAfterDelay(90 + TitanConfig.PATIENCE.get() + 60, () -> {
            helper.assertTrue(titan.isAsleep() && titan.crusts() == 12 && titan.getHealth() == titan.getMaxHealth(), "Quedó " + titan.act() + " con " + titan.crusts() + " costras y " + titan.getHealth());
            helper.assertTrue(titan.position().distanceTo(Vec3.atBottomCenterOf(stage.center)) < 1.5, "No volvió: " + titan.position());
            done(helper, stage);
        });
    }

    /** Se cierra el juego en plena pelea y al volver sigue igual. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 400)
    public static void laPeleaSeGuarda(GameTestHelper helper) {
        Stage stage = stage(helper, 3);
        TitanArthropleura titan = stage.titan;
        helper.runAfterDelay(20, () -> {
            titan.skipTo(2);
            titan.act(Act.DIG);
        });
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(titan.isBuried(), "Tendría que estar enterrado: " + titan.act());
            CompoundTag tag = new CompoundTag();
            helper.assertTrue(titan.saveAsPassenger(tag), "No se guarda");
            int crusts = titan.crusts();
            float health = titan.getHealth();
            titan.discard();
            TitanArthropleura back = (TitanArthropleura) net.minecraft.world.entity.EntityType.create(tag, stage.level).orElseThrow();
            helper.assertTrue(back.act() == titan.act() && back.crusts() == crusts && back.phase() == 2 && back.getHealth() == health, "Volvió " + back.act() + ", " + back.crusts() + " costras, " + back.getHealth());
            helper.assertTrue(back.home().equals(stage.center) && back.getUUID().equals(stage.site.guard()), "No se acuerda de su campo");
            back.guests.add(stage.bot);
            stage.level.addFreshEntity(back);
            helper.runAfterDelay(30, () -> {
                helper.assertTrue(back.isAlive() && !back.isAsleep(), "No siguió la pelea: " + back.act());
                done(helper, stage);
            });
        });
    }

    /** Con dos jugadores tiene más vida, sin perder el avance. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 400)
    public static void conMasGenteTieneMasVida(GameTestHelper helper) {
        Stage stage = stage(helper, 4);
        TitanArthropleura titan = stage.titan;
        helper.runAfterDelay(20, () -> titan.skipTo(2));
        helper.runAfterDelay(30, () -> {
            float share = titan.getHealth() / titan.getMaxHealth();
            float before = titan.getMaxHealth();
            new TitanBot(stage.level, Vec3.atBottomCenterOf(stage.center.offset(3, 0, -26)), titan);
            helper.runAfterDelay(5, () -> {
                helper.assertTrue(Math.abs(titan.getMaxHealth() - before * (1.0F + TitanConfig.EXTRA_HEALTH.get().floatValue())) < 0.5F, "Tiene " + titan.getMaxHealth());
                helper.assertTrue(Math.abs(titan.getHealth() / titan.getMaxHealth() - share) < 0.01F, "Cambió el avance");
                done(helper, stage);
            });
        });
    }

    /** Su fuego se apaga solo y no prende lo de al lado. */
    @GameTest(template = "prueba_grande", batch = BATCH, timeoutTicks = 500)
    public static void suFuegoNoSePropaga(GameTestHelper helper) {
        BlockPos fire = new BlockPos(6, 1, 6);
        helper.setBlock(fire.below(), Blocks.STONE);
        helper.setBlock(fire.east(), Blocks.OAK_PLANKS);
        helper.setBlock(fire.west(), Blocks.WHITE_WOOL);
        helper.setBlock(fire, ModBlocks.TITAN_FIRE.get().defaultBlockState().setValue(TitanFireBlock.TALL, true));
        helper.runAfterDelay(TitanConfig.FIRE_TIME.get() + 40, () -> {
            helper.assertBlockPresent(Blocks.AIR, fire);
            helper.assertBlockPresent(Blocks.OAK_PLANKS, fire.east());
            helper.assertBlockPresent(Blocks.WHITE_WOOL, fire.west());
            helper.succeed();
        });
    }

    /** El que no sabe ningún truco se muere, y sin sacarlo de la primera fase. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 6000)
    public static void elNovatoNoGana(GameTestHelper helper) {
        Stage stage = stage(helper, 8);
        stage.titan.guests.clear();
        NovatoTests.lose(helper, stage.titan, Vec3.atBottomCenterOf(stage.center.offset(0, 0, -20)), () -> done(helper, stage));
    }

    /** Cada pozo la traba una vez, y los troncos ya no la frenan: quedan los tocones, y al final vuelve todo. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 900)
    public static void soloUnPozoTrabaLaRueda(GameTestHelper helper) {
        Stage stage = stage(helper, 9);
        TitanArthropleura titan = stage.titan;
        stage.bot.setInvulnerable(true);
        int logs = count(stage, ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState());
        BlockPos tree = TitanGround.trees(stage.center).get(1);
        int[] step = {0};
        helper.runAfterDelay(20, () -> {
            titan.skipTo(3);
            // Derecho a un tronco, con el jugador atrás.
            Vec3 way = Vec3.atBottomCenterOf(tree.offset(1, 0, 1)).subtract(Vec3.atBottomCenterOf(stage.center)).normalize();
            titan.setPos(Vec3.atBottomCenterOf(stage.center).add(way.scale(12.0)));
            stage.bot.setPos(Vec3.atBottomCenterOf(stage.center).add(way.scale(32.0)));
            titan.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
            titan.act(Act.ROLL);
            step[0] = 1;
        });
        helper.onEachTick(() -> {
            if (step[0] == 1) {
                helper.assertTrue(titan.act() == Act.ROLL, "Se frenó contra el tronco: " + titan.act());
                int left = count(stage, ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState());
                if (left < logs - 60) {
                    helper.assertTrue(stage.level.getBlockState(tree.offset(1, 1, 1)).is(ModBlocks.LEPIDODENDRON_LOG.get()) && stage.level.isEmptyBlock(tree.offset(1, 2, 1)), "No quedó el tocón");
                    step[0] = 2;
                    titan.act(Act.RUMBLE, 1);
                }
            } else if (step[0] == 2 && !titan.pits().isEmpty()) {
                BlockPos pit = titan.pits().getFirst();
                helper.assertTrue(stage.level.isEmptyBlock(pit) && stage.level.isEmptyBlock(pit.above()), "El pozo no es un pozo");
                titan.setPos(pit.getX() + 0.5, stage.center.getY(), pit.getZ() - 6.0);
                titan.setYRot(0.0F);
                stage.bot.setPos(pit.getX() + 0.5, stage.center.getY(), pit.getZ() + 9.0);
                titan.act(Act.ROLL);
                step[0] = 3;
            } else if (step[0] == 3 && titan.act() == Act.OPEN) {
                helper.assertTrue(titan.pits().isEmpty(), "El pozo quedó para otra vez");
                helper.assertTrue(stab(stage, 1), "Trabada en el pozo no se la lastima");
                step[0] = 4;
            } else if (step[0] == 4 && titan.act() != Act.OPEN) {
                titan.reset();
                helper.assertTrue(count(stage, ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState()) == logs && stage.site.scars.isEmpty(), "El campo no volvió a como estaba");
                done(helper, stage);
            }
        });
    }

    /** Arde todo: en el piso se muere uno, arriba de la madera no pasa nada. */
    @GameTest(template = "prueba_vacia", batch = BATCH, timeoutTicks = 500)
    public static void delIncendioSalvaLaMadera(GameTestHelper helper) {
        Stage stage = stage(helper, 10);
        TitanBot safe = new TitanBot(stage.level, Vec3.atBottomCenterOf(TitanGround.trees(stage.center).get(0).offset(1, 1, -1)), stage.titan);
        TitanBot burnt = stage.bot;
        burnt.getAttribute(Attributes.ARMOR).setBaseValue(15.0);
        helper.runAfterDelay(20, () -> {
            stage.titan.skipTo(3);
            stage.titan.force(io.github.yol17.finalera.titan.TitanMove.WILDFIRE);
        });
        helper.runAfterDelay(20 + TitanConfig.BLAZE_WARNING.get() + TitanConfig.BLAZE_TIME.get() + 5, () -> {
            helper.assertTrue(!burnt.isAlive(), "En el piso quedó con " + burnt.getHealth());
            helper.assertTrue(safe.getHealth() == safe.getMaxHealth(), "Arriba de la raíz quedó con " + safe.getHealth());
            done(helper, stage);
        });
    }

    /** Para pasar por primera vez al Triásico hacen falta las tres grietas del Carbonífero. A lo demás, no se le pide nada. */
    @GameTest(template = "prueba_vacia", batch = "titanes_grietas")
    public static void elTriasicoPideLasTresGrietas(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        TitanRifts rifts = TitanRifts.get(server);
        for (TitanKind titan : TitanKind.values()) {
            rifts.forget(titan);
        }
        for (TitanKind titan : TitanKind.values()) {
            helper.assertTrue(TitanRifts.allows(server, Era.CENIZA) == !TitanConfig.NEEDS_RIFTS.get() && TitanRifts.allows(server, Era.QUEMADO), "Deja pasar con " + rifts.count(Era.PANTANO));
            rifts.capture(titan);
        }
        helper.assertTrue(TitanRifts.allows(server, Era.CENIZA), "Con las tres no deja pasar");
        for (TitanKind titan : TitanKind.values()) {
            rifts.forget(titan);
        }
        helper.succeed();
    }
}
