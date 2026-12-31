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

/** El taller, el laboratorio, la cámara de abajo y la galería. */
final class FotosSalas {
    private record View(String name, double x, double y, double z, double toX, double toY, double toZ) {
    }

    private static final View[] WORKS = {
            new View("1_taller", -1.6, 2.6, 19.4, -2.0, 4.6, 27.0), new View("2_horno", -2.6, 1.9, 20.6, -2.2, 1.7, 26.0), new View("3_fundicion", -2.6, 1.9, 20.6, -2.2, 1.7, 26.0),
            new View("4_laboratorio", -14.6, 2.4, 14.6, -19.5, 2.6, 19.5), new View("5_entrepiso", -15.0, 7.9, 22.6, -21.0, 1.5, 18.0), new View("6_forja", -2.6, 1.9, 20.6, -2.2, 1.7, 26.0)};
    private static final View[] SHOWS = {
            new View("1_galeria", -3.8, 2.2, -27.0, -4.2, 1.7, -40.0), new View("2_vitrina", -5.0, 1.8, -34.4, -7.0, 1.4, -36.0), new View("3_vuelta", -7.0, 2.6, -52.0, -17.0, 1.6, -59.0),
            new View("4_atril", -3.8, 2.2, -27.0, -4.2, 1.7, -40.0), new View("5_camara", -14.0, -12.0, 24.0, -26.0, -20.0, 26.0), new View("6_maquinas", -19.5, 1.9, 16.2, -23.0, 1.0, 21.0)};
    private static View[] VIEWS;
    private static BlockPos center;
    private static int since;
    private static int view = -1;

    static void tick(Minecraft mc, int ticks, String scene) throws Exception {
        VIEWS = scene.equals("base_a") ? WORKS : SHOWS;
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
                machine.setEnergy(70);
                for (var room : io.github.yol17.finalera.ship.Room.values()) {
                    if (room.isOpen() && room != io.github.yol17.finalera.ship.Room.CORRAL) {
                        var console = (io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity) inside.getBlockEntity(Interior.console(center, room));
                        for (int i = 0; i < (scene.equals("base_b") ? room.levels() : room.open()); i++) {
                            console.grow();
                            while (console.isGrowing()) {
                                io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity.serverTick(inside, console.getBlockPos(), console.getBlockState(), console);
                            }
                        }
                    }
                }
                var foundry = io.github.yol17.finalera.ship.Foundry.find(inside, center);
                foundry.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.RAW_COPPER, 64));
                foundry.setItem(2, new net.minecraft.world.item.ItemStack(io.github.yol17.finalera.registry.ModBlocks.PEAT.get(), 40));
                foundry.setItem(4, new net.minecraft.world.item.ItemStack(io.github.yol17.finalera.registry.ModItems.SIDERITE.get(), 64));
                foundry.setItem(6, new net.minecraft.world.item.ItemStack(io.github.yol17.finalera.registry.ModItems.ANTHRACITE.get(), 30));
                var items = new java.util.ArrayList<net.minecraft.world.item.Item>();
                for (var collection : io.github.yol17.finalera.ship.Gallery.Collection.values()) {
                    items.addAll(collection.items());
                }
                int n = 0;
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-40, 1, -70), center.offset(9, 1, -20))) {
                    if (n < 13 && inside.getBlockEntity(pos) instanceof io.github.yol17.finalera.block.entity.ShowcaseBlockEntity showcase) {
                        showcase.show(new net.minecraft.world.item.ItemStack(items.get(n++)));
                    }
                }
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8, 1, -46), center.offset(0, 1, -28))) {
                    if (inside.getBlockEntity(pos) instanceof io.github.yol17.finalera.block.entity.ShowcaseBlockEntity showcase && showcase.shown().isEmpty()) {
                        showcase.show(new net.minecraft.world.item.ItemStack(items.get((n++ * 5) % items.size())));
                    }
                }
            });
        }
        if (ticks > 60 && (view < 0 || !VIEWS[view].name.matches(".*(fundicion|forja|atril)")) && mc.screen != null && ticks % 60 != 59) {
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
            Fotografo.shoot(mc, "sala_" + VIEWS[view].name);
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
            if (now.name.equals("3_fundicion")) {
                player.openMenu(io.github.yol17.finalera.ship.Foundry.find(player.serverLevel(), center));
            }
        });
        if (now.name.equals("4_laboratorio")) {
            mc.player.closeContainer();
        } else if (now.name.equals("6_forja")) {
            io.github.yol17.finalera.client.screen.ClientScreens.openStation(io.github.yol17.finalera.ship.Interior.at(center, io.github.yol17.finalera.ship.Room.WORKSHOP, 0.0, 0.0).offset(3, 0, -4), io.github.yol17.finalera.ship.Room.WORKSHOP);
        } else if (now.name.equals("4_atril")) {
            io.github.yol17.finalera.client.screen.ClientScreens.openCollections(io.github.yol17.finalera.ship.Gallery.board(center));
        } else if (now.name.equals("5_camara")) {
            mc.setScreen(null);
        }
    }

    private FotosSalas() {
    }
}
