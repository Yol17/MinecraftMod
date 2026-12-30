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
            new View("1_pared", 1.5, 2.2, 6.5, 5.2, 2.6, 15.0), new View("2_cajones", 4.6, 1.9, 10.6, 5.2, 2.2, 15.0), new View("3_todo", 5.4, 1.9, 12.0, 5.0, 1.5, 15.0),
            new View("4_minerales", 5.4, 1.9, 12.0, 5.0, 1.5, 15.0), new View("5_fabricar", 5.4, 1.9, 12.0, 5.0, 1.5, 15.0), new View("6_boca", -0.4, 1.7, 13.2, -1.6, 1.3, 18.6), new View("7_cofre", 6.4, 1.9, -18.6, 2.4, 1.0, -20.4)};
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
                center = machine.getBlockPos();
                ServerLevel inside = player.server.getLevel(Interior.LEVEL);
                var shop = (io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity) inside.getBlockEntity(Interior.console(center, io.github.yol17.finalera.ship.Room.WORKSHOP));
                shop.grow();
                var depot = io.github.yol17.finalera.ship.Depots.get(player.server).of(id);
                for (int i = 0; i < 3; i++) {
                    depot.grow();
                }
                int n = 0;
                for (var item : net.minecraft.core.registries.BuiltInRegistries.ITEM) {
                    boolean ours = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("finalera");
                    if (item != net.minecraft.world.item.Items.AIR && (ours ? n % 3 != 0 : n % 11 == 0)) {
                        for (int i = 0; i < 1 + n % 7; i++) {
                            depot.insert(new net.minecraft.world.item.ItemStack(item, Math.min(new net.minecraft.world.item.ItemStack(item).getMaxStackSize(), 1 + n * 7 % 64)));
                        }
                    }
                    n++;
                }
                var chest = (io.github.yol17.finalera.block.entity.CabinChestBlockEntity) inside.getBlockEntity(io.github.yol17.finalera.ship.Cabin.chest(center));
                player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                chest.load(player);
                chest.load(player);
                player.getInventory().add(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COPPER_INGOT, 20));
            });
        }
        if (ticks > 60 && !(mc.screen instanceof io.github.yol17.finalera.client.screen.DepotScreen) && mc.screen != null && ticks % 60 != 59) {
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
        if (view < VIEWS.length && VIEWS[view].name.equals("6_boca")) {
            mc.player.closeContainer();
        }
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
            if (view >= 2 && view <= 4) {
                BlockPos mouth = io.github.yol17.finalera.ship.DepotWall.mouth(center);
                player.openMenu(new net.minecraft.world.SimpleMenuProvider((id, inventory, any) -> new io.github.yol17.finalera.menu.DepotMenu(id, inventory,
                        io.github.yol17.finalera.ship.Depot.at(player), mouth), net.minecraft.network.chat.Component.literal("")));
            }
        });
        io.github.yol17.finalera.client.screen.DepotScreen.show(view == 3 ? 2 : view == 4 ? 6 : 0);
    }

    private FotosLobby() {
    }
}
