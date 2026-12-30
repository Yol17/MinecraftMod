package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.entity.Acantherpestes;
import io.github.yol17.finalera.entity.WildAnimal;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Los animales nuevos de la cordillera, en su bioma, al lado de un tronco caído. */
final class FotosCordillera {
    private static final List<Mob> CAST = new ArrayList<>();
    private static BlockPos log;
    private static Direction front;

    private FotosCordillera() {
    }

    /** step: ticks desde que cargó el paisaje. */
    /** Buscar el cauce tarda: los segundos se cuentan recién desde que lo encontró. */
    private static volatile boolean ready;
    private static int late;

    static void tick(Minecraft mc, String scene, int ticks) throws Exception {
        int step = ticks - late;
        if (!scene.equals("cordillera")) {
            if (ticks > 1 && !ready) {
                late++;
                return;
            }
            if (ticks == 0) {
                Fotografo.onServer(mc, player -> {
                    player.serverLevel().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, player.server);
                    if (scene.startsWith("cordillera_rio")) {
                        stream(player);
                    } else {
                        place(player);
                    }
                    ready = true;
                });
            }
            for (int shot = 1; shot <= 3; shot++) {
                int now = shot;
                if (step == shot * 100 + 200) {
                    Fotografo.onServer(mc, player -> {
                        if (scene.startsWith("cordillera_rio")) {
                            swim(player, scene, now);
                        } else {
                            den(player, now);
                        }
                    });
                }
                if (step == shot * 100 + 270) {
                    Fotografo.shoot(mc, scene.substring(11) + "_" + shot);
                }
            }
            if (step == 580) {
                System.out.println("FOTO listo");
                mc.stop();
            }
            return;
        }
        if (step == 0) {
            Fotografo.onServer(mc, player -> {
                player.serverLevel().getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, player.server);
                place(player);
            });
        }
        if (step == 100 || step == 200 || step == 300) {
            int shot = step / 100;
            Fotografo.onServer(mc, player -> pose(player, shot));
        }
        if (step == 160 || step == 260 || step == 360) {
            Fotografo.shoot(mc, "cord_" + step / 100);
        }
        if (step == 370) {
            System.out.println("FOTO listo");
            mc.stop();
        }
    }

    private static boolean flat(ServerLevel level, BlockPos log, Direction front) {
        Direction side = front.getClockWise();
        for (int away = 1; away <= 3; away++) {
            for (int along = -2; along <= 2; along++) {
                BlockPos pos = log.relative(front, away).relative(side, along);
                if (!level.getBlockState(pos.below()).isSolid() || level.getBlockState(pos).isSolid() || level.getBlockState(pos.above()).isSolid() || !level.getFluidState(pos).isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void place(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        double best = Double.MAX_VALUE;
        for (int dx = -72; dx <= 72; dx++) {
            for (int dz = -72; dz <= 72; dz++) {
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.offset(dx, 0, dz)).below();
                if (!Acantherpestes.fallenLog(level, top) || dx * dx + dz * dz >= best) {
                    continue;
                }
                for (Direction way : Direction.Plane.HORIZONTAL) {
                    if (way.getAxis() != level.getBlockState(top).getValue(RotatedPillarBlock.AXIS) && flat(level, top, way)) {
                        best = dx * dx + dz * dz;
                        log = top;
                        front = way;
                    }
                }
            }
        }
        if (log == null) {
            // Ninguno en un lugar parejo: se arma uno, y se avisa.
            log = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center);
            front = Direction.SOUTH;
            for (BlockPos pos : BlockPos.betweenClosed(log.offset(-3, 0, -1), log.offset(3, 3, 5))) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                level.setBlockAndUpdate(new BlockPos(pos.getX(), log.getY() - 1, pos.getZ()), Blocks.GRASS_BLOCK.defaultBlockState());
            }
            BlockState trunk = (level.getBiome(center).is(io.github.yol17.finalera.world.ModBiomes.PANGEA_RANGE_305) ? ModBlocks.HOLLOW_LOG : ModBlocks.CORDAITES_LOG).get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
            for (int i = -2; i <= 2; i++) {
                level.setBlockAndUpdate(log.offset(i, 0, 0), trunk);
            }
            System.out.println("FOTO tronco puesto a mano");
        }
        // Los yuyos de adelante taparían a los bichos.
        Direction side = front.getClockWise();
        for (int away = 1; away <= 3; away++) {
            for (int along = -2; along <= 2; along++) {
                for (int up = 0; up < 3; up++) {
                    BlockPos pos = log.relative(front, away).relative(side, along).above(up);
                    if (!level.getBlockState(pos).isSolid()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        System.out.println("FOTO tronco en " + log + " hacia " + front + ", " + level.getBiome(log).unwrapKey().orElseThrow().location());
        camera(player, 2.6, 1.1, 24.0F);
    }

    private static void camera(ServerPlayer player, double away, double up, float pitch) {
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.connection.teleport(log.getX() + 0.5 + front.getStepX() * away, log.getY() + up - 1.62, log.getZ() + 0.5 + front.getStepZ() * away, front.getOpposite().toYRot(), pitch);
    }

    /** away: bloques desde el tronco hacia la cámara; along: hacia el costado; turn: grados desde "de espaldas a la cámara". */
    private static <T extends Mob> T put(ServerPlayer player, EntityType<T> type, double away, double along, float turn) {
        ServerLevel level = player.serverLevel();
        Direction side = front.getClockWise();
        T one = type.create(level);
        one.moveTo(log.getX() + 0.5 + front.getStepX() * away + side.getStepX() * along, log.getY(), log.getZ() + 0.5 + front.getStepZ() * away + side.getStepZ() * along, front.getOpposite().toYRot() + turn, 0.0F);
        one.yBodyRot = one.yHeadRot = one.getYRot();
        one.goalSelector.removeAllGoals(goal -> true);
        one.targetSelector.removeAllGoals(goal -> true);
        one.setPersistenceRequired();
        level.addFreshEntity(one);
        CAST.add(one);
        return one;
    }

    private static void pose(ServerPlayer player, int shot) {
        CAST.forEach(Mob::discard);
        CAST.clear();
        if (shot == 1) {
            // Uno raspando el tronco y otro de costado.
            put(player, ModEntities.ACANTHERPESTES.get(), 1.0, -0.4, 12.0F).triggerAnim("action", "eat");
            put(player, ModEntities.ACANTHERPESTES.get(), 1.3, 0.45, 70.0F);
            camera(player, 2.15, 0.8, 27.0F);
        } else if (shot == 2) {
            // Enroscado, con el Carbonodraco que lo quiere morder.
            put(player, ModEntities.ACANTHERPESTES.get(), 1.35, 0.35, 90.0F).curlUp();
            put(player, ModEntities.CARBONODRACO.get(), 1.35, -0.55, -70.0F);
            camera(player, 2.2, 0.95, 37.0F);
        } else {
            // De escala, algo del alto de un jugador que no se queme al sol.
            put(player, EntityType.HUSK, 1.2, -1.0, 180.0F);
            put(player, ModEntities.ACANTHERPESTES.get(), 1.5, 0.4, 90.0F);
            camera(player, 3.6, 1.3, 12.0F);
        }
    }

    // ---------- Archaeothyris y su tronco ----------

    private static void den(ServerPlayer player, int shot) {
        CAST.forEach(Mob::discard);
        CAST.clear();
        ServerLevel level = player.serverLevel();
        Direction side = front.getClockWise();
        // La punta del tronco más cercana, y un lugar parejo adelante de ella.
        BlockPos tip = log;
        while (level.getBlockState(tip.relative(side)).is(ModBlocks.HOLLOW_LOG.get())) {
            tip = tip.relative(side);
        }
        if (shot == 1) {
            for (int along = 1; along <= 3; along++) {
                for (int away = -1; away <= 2; away++) {
                    BlockPos pos = tip.relative(side, along).relative(front, away);
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
                    if (!level.getBlockState(pos.below()).isSolid()) {
                        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
                    }
                }
            }
            System.out.println("FOTO entrada en " + tip + ", hueco " + level.getBlockState(tip) + ", abre a " + io.github.yol17.finalera.entity.Archaeothyris.opening(level, tip));
        }
        double x = tip.getX() + 0.5;
        double z = tip.getZ() + 0.5;
        if (shot < 3) {
            var animal = ModEntities.ARCHAEOTHYRIS.get().create(level);
            // Asomado, o recién salido.
            double from = shot == 1 ? 0.42 : 1.35;
            animal.moveTo(x + side.getStepX() * from, tip.getY() + (shot == 1 ? 0.19 : 0.0), z + side.getStepZ() * from, side.toYRot() + (shot == 1 ? 0.0F : -25.0F), 0.0F);
            animal.yBodyRot = animal.yHeadRot = animal.getYRot();
            animal.setNoAi(true);
            animal.setNoGravity(shot == 1);
            animal.noPhysics = true;
            level.addFreshEntity(animal);
            CAST.add(animal);
            look(player, x + side.getStepX() * 2.3 + front.getStepX() * 1.4, tip.getY() + 1.0, z + side.getStepZ() * 2.3 + front.getStepZ() * 1.4, x + side.getStepX() * 0.8, tip.getY() + 0.3, z + side.getStepZ() * 0.8);
        } else {
            put(player, EntityType.HUSK, 1.2, -1.0, 180.0F);
            put(player, ModEntities.ARCHAEOTHYRIS.get(), 1.5, 0.5, 90.0F);
            camera(player, 3.8, 1.3, 12.0F);
        }
    }

    private static void look(ServerPlayer player, double x, double y, double z, double atX, double atY, double atZ) {
        player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        double dx = atX - x;
        double dz = atZ - z;
        float yaw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0F;
        float pitch = (float) (-Math.atan2(atY - y, Math.sqrt(dx * dx + dz * dz)) * 180.0 / Math.PI);
        player.connection.teleport(x, y - 1.62, z, yaw, pitch);
    }

    // ---------- el río ----------

    /** El lugar más hondo de un río angosto, y para qué lado sigue el agua. */
    private static void stream(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        for (int bottom = 4; bottom > 0; bottom--) {
            BlockPos bed = CordilleraTests.narrowRiver(level, level.getBiome(center).unwrapKey().orElseThrow(), center, 1600, bottom, new int[2]);
            if (bed != null) {
                center = bed;
                break;
            }
        }
        System.out.println("FOTO cauce en " + center);
        double best = -1.0E9;
        for (int dx = -40; dx <= 40; dx++) {
            for (int dz = -40; dz <= 40; dz++) {
                level.getChunk(center.getX() + dx >> 4, center.getZ() + dz >> 4);
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, center.offset(dx, 0, dz)).below();
                if (!level.getFluidState(top).isSource()) {
                    continue;
                }
                int depth = io.github.yol17.finalera.entity.RiverFish.depth(level, top);
                for (Direction way : Direction.Plane.HORIZONTAL) {
                    int run = 0;
                    while (run < 9 && level.getFluidState(top.relative(way, run)).isSource() && io.github.yol17.finalera.entity.RiverFish.depth(level, top.relative(way, run)) >= Math.min(depth, 3)) {
                        run++;
                    }
                    int across = 0;
                    for (int i = -9; i <= 9; i++) {
                        across += level.getFluidState(top.relative(way.getClockWise(), i)).isSource() ? 1 : 0;
                    }
                    double score = Math.min(depth, 4) * 4.0 + run * 2.0 - Math.max(0, across - 8) * 0.8 - Math.sqrt(dx * dx + dz * dz) * 0.02;
                    if (run >= 5 && score > best) {
                        best = score;
                        log = top;
                        front = way;
                    }
                }
            }
        }
        if (log == null) {
            System.out.println("FOTO sin río cerca de " + center);
            log = center;
            front = Direction.SOUTH;
            return;
        }
        System.out.println("FOTO río en " + log + " hacia " + front + ", hondura " + io.github.yol17.finalera.entity.RiverFish.depth(level, log) + ", " + level.getBiome(log).unwrapKey().orElseThrow().location());
        look(player, log.getX() + 0.5, log.getY() + 6.0, log.getZ() + 0.5, log.getX() + 0.5 + front.getStepX() * 4.0, log.getY(), log.getZ() + 0.5 + front.getStepZ() * 4.0);
        player.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 9999));
        player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, io.github.yol17.finalera.registry.ModItems.DIVER_HELMET.toStack());
    }

    private static <T extends Mob> T fish(ServerPlayer player, EntityType<T> type, double away, double along, double down, float turn) {
        Direction side = front.getClockWise();
        ServerLevel level = player.serverLevel();
        T one = type.create(level);
        one.moveTo(log.getX() + 0.5 + front.getStepX() * away + side.getStepX() * along, log.getY() + 0.9 - down, log.getZ() + 0.5 + front.getStepZ() * away + side.getStepZ() * along, front.toYRot() + turn, 0.0F);
        one.yBodyRot = one.yHeadRot = one.getYRot();
        one.goalSelector.removeAllGoals(goal -> true);
        one.targetSelector.removeAllGoals(goal -> true);
        one.setNoGravity(true);
        one.setPersistenceRequired();
        level.addFreshEntity(one);
        CAST.add(one);
        return one;
    }

    private static void swim(ServerPlayer player, String scene, int shot) {
        CAST.forEach(Mob::discard);
        CAST.clear();
        double deep = Math.min(io.github.yol17.finalera.entity.RiverFish.depth(player.serverLevel(), log), 4) * 0.5;
        double away = scene.endsWith("305") ? 1.8 : shot == 3 ? 2.6 : 1.8;
        if (scene.endsWith("305")) {
            fish(player, ModEntities.GNATHORHIZA.get(), away, 0.0, deep, 80.0F);
            if (shot > 1) {
                fish(player, ModEntities.GNATHORHIZA.get(), away + 0.8, 0.7, deep - 0.4, -60.0F);
            }
        } else if (shot == 1) {
            for (int i = 0; i < 6; i++) {
                fish(player, ModEntities.ELONICHTHYS.get(), away + i % 3 * 0.5, (i % 2 - 0.5) * 0.9 + i * 0.05, deep - 0.4 + i % 3 * 0.35, 75.0F);
            }
        } else if (shot == 2) {
            fish(player, ModEntities.RHABDODERMA.get(), 1.9, 0.1, deep, 80.0F);
        } else {
            fish(player, ModEntities.MEGALICHTHYS.get(), away, 0.0, deep + 0.2, 70.0F);
            fish(player, ModEntities.ELONICHTHYS.get(), away - 1.4, -0.8, deep - 0.3, 100.0F);
        }
        look(player, log.getX() + 0.5, log.getY() + 0.9 - deep + 0.25, log.getZ() + 0.5, log.getX() + 0.5 + front.getStepX() * away, log.getY() + 0.9 - deep, log.getZ() + 0.5 + front.getStepZ() * away);
    }
}
