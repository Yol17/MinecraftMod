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
            new View("1_puente", -7.4, 8.9, 1.0, -4.6, 7.8, 1.0), new View("2_enchufes", -6.3, 8.9, 2.2, -4.7, 7.9, 2.0), new View("3_entrada", 7.2, 1.7, -8.5, 5.4, 1.3, -20.0),
            new View("4_camas", 7.6, 1.9, -18.2, 2.6, 1.0, -22.2), new View("5_ventanita", 2.6, 1.8, -18.4, 9.0, 1.7, -21.3), new View("6_mesa", 5.4, 1.8, -19.2, 6.2, 0.9, -23.0)};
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
                machine.setEnergy(99);
                var dock = (io.github.yol17.finalera.block.entity.CellDockBlockEntity) player.server.getLevel(Interior.LEVEL).getBlockEntity(io.github.yol17.finalera.ship.Lobby.dock(machine.getBlockPos()));
                for (int charge : new int[] {1, 100, 55}) {
                    var cell = io.github.yol17.finalera.registry.ModItems.RIFT_CELL.toStack();
                    io.github.yol17.finalera.item.RiftCellItem.setCharge(cell, charge);
                    dock.put(cell);
                }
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
