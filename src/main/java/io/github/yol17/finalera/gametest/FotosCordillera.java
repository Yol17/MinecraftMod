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
    static void tick(Minecraft mc, int step) throws Exception {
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
            BlockState trunk = ModBlocks.CORDAITES_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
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
            put(player, ModEntities.ACANTHERPESTES.get(), 0.98, -0.45, 35.0F).triggerAnim("action", "eat");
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
}
