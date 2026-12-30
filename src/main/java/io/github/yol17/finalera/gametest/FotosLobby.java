package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.ship.CoreRifts;
import io.github.yol17.finalera.ship.Fleet;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.world.Era;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** El lobby desde la puerta, desde arriba y desde el puente. */
final class FotosLobby {
    private record View(String name, double x, double y, double z, double toX, double toY, double toZ) {
    }

    private static final View[] VIEWS = {
            new View("1_puerta", 8.0, 1.6, 2.5, -8.0, 7.5, -1.0), new View("2_puente", -7.6, 8.75, 0.0, 9.0, 7.0, 0.0), new View("3_mandos", -6.6, 9.0, 0.3, -4.6, 7.6, 0.2),
            new View("4_arriba", -10.6, 15.6, 8.0, 5.0, 3.0, -5.0), new View("5_grietas", -1.5, 1.7, 9.0, 1.0, 2.0, -5.0), new View("6_ventana", -3.0, 1.7, -8.0, 9.0, 8.0, 3.0)};
    private static BlockPos center;
    private static int since;
    private static int view = -1;

    static void tick(Minecraft mc, int ticks) throws Exception {
        if (ticks == 40) {
            Fotografo.onServer(mc, player -> {
                ServerLevel past = player.server.getLevel(Era.PANTANO.dimension);
                UUID id = UUID.randomUUID();
                BlockPos origin = new BlockPos(0, 80, 0);
                TimeMachineBlockEntity.settle(past, RiftTravel.home(past, origin, Era.PANTANO), id, origin);
                Fleet.get(player.server).board(player.getUUID(), id);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                past.setDayTime(5000L);
                player.server.overworld().setDayTime(5000L);
                CoreRifts.preview(2);
                Interior.enter(player, id);
                TimeMachineBlockEntity machine = Interior.machine(player.server, id);
                machine.setEnergy(70);
                center = machine.getBlockPos();
            });
        }
        if (ticks > 60 && mc.screen != null && ticks % 60 != 59) {
            mc.setScreen(null);
        }
        if (center == null || mc.level.dimension() != Interior.LEVEL) {
            return;
        }
        since++;
        if (since < (view < 0 ? 900 : 170)) {
            return;
        }
        if (view >= 0) {
            Fotografo.shoot(mc, "lobby_" + VIEWS[view].name);
        }
        view++;
        since = 0;
        if (view == VIEWS.length) {
            System.out.println("FOTO listo");
            Runtime.getRuntime().halt(0);
        }
        View now = VIEWS[view];
        Fotografo.onServer(mc, player -> {
            Vec3 eye = Vec3.atBottomCenterOf(center).add(now.x, now.y, now.z);
            Vec3 way = Vec3.atBottomCenterOf(center).add(now.toX, now.toY, now.toZ).subtract(eye);
            player.connection.teleport(eye.x, eye.y - player.getEyeHeight(), eye.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
            player.getAbilities().flying = true;
            player.onUpdateAbilities();
        });
    }

    private FotosLobby() {
    }
}
