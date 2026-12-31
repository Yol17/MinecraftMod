package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.client.screen.StationScreen;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.ship.Room;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Fotos de los objetos, escena «objetos»: una pared con todos, las armaduras puestas, el escudo y el taller. */
final class FotosObjetos {
    private static final BlockPos HOME = new BlockPos(0, -60, 0);
    private static final int WIDE = 11;

    static void run(Minecraft mc, int ticks) throws Exception {
        if (ticks == 40) {
            Fotografo.onServer(mc, FotosObjetos::build);
        }
        if (ticks == 60) {
            mc.setScreen(null);
        }
        switch (ticks) {
            case 200 -> Fotografo.shoot(mc, "objetos_1_pared");
            case 205 -> Fotografo.onServer(mc, player -> FotosTitan.look(player, new Vec3(30.5, -58.2, 5.6), new Vec3(30.5, -58.9, 0.5)));
            case 260 -> Fotografo.shoot(mc, "objetos_2_armaduras");
            case 265 -> Fotografo.onServer(mc, player -> {
                player.setGameMode(GameType.SURVIVAL);
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                player.connection.teleport(30.5, -60.0, 12.5, 0.0F, 5.0F);
                player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.CHITIN_PICKAXE.toStack());
                player.setItemInHand(InteractionHand.OFF_HAND, ModItems.SCALE_SHIELD.toStack());
                player.setItemSlot(EquipmentSlot.HEAD, ModItems.BLACK_CHITIN_HELMET.toStack());
                player.setItemSlot(EquipmentSlot.CHEST, ModItems.BLACK_CHITIN_CHESTPLATE.toStack());
                player.setItemSlot(EquipmentSlot.LEGS, ModItems.BLACK_CHITIN_LEGGINGS.toStack());
                player.setItemSlot(EquipmentSlot.FEET, ModItems.BLACK_CHITIN_BOOTS.toStack());
            });
            case 300 -> {
                mc.options.hideGui = false;
                Fotografo.shoot(mc, "objetos_3_en_mano");
            }
            case 302 -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
            case 312 -> Fotografo.shoot(mc, "objetos_4_de_frente");
            case 313 -> mc.options.keyUse.setDown(true);
            case 330 -> Fotografo.shoot(mc, "objetos_5_escudo_arriba");
            case 331 -> mc.options.setCameraType(CameraType.FIRST_PERSON);
            case 340 -> Fotografo.shoot(mc, "objetos_6_escudo_arriba_yo");
            case 341 -> {
                mc.options.keyUse.setDown(false);
                mc.setScreen(new StationScreen(HOME, Room.WORKSHOP));
            }
            case 350 -> Fotografo.shoot(mc, "objetos_7_taller");
            case 351 -> mc.screen.mouseScrolled(0.0, 0.0, 0.0, -1.0);
            case 352, 353, 354, 355, 356, 357, 358, 359, 360 -> mc.screen.mouseScrolled(0.0, 0.0, 0.0, -1.0);
            case 365 -> {
                Fotografo.shoot(mc, "objetos_8_taller_abajo");
                System.out.println("FOTO listo");
                mc.stop();
            }
            default -> {
            }
        }
    }

    private static void build(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        level.setDayTime(5000);
        List<Item> items = BuiltInRegistries.ITEM.stream().filter(item -> {
            var key = BuiltInRegistries.ITEM.getKey(item);
            String name = key.getPath();
            return key.getNamespace().equals("finalera") && !name.endsWith("spawn_egg") && !name.endsWith("_fossil") && !name.matches("(gasparinisaura|amargasaurus|carnotaurus|patagotitan|buitreraptor|patagopelta|archaeothyris)_.*")
                    && (!(item instanceof BlockItem) || List.of("cave_pearls", "stalactite", "footprints", "gastrolith").contains(name));
        }).toList();
        int rows = (items.size() + WIDE - 1) / WIDE;
        for (int i = 0; i < rows * WIDE; i++) {
            BlockPos wall = HOME.offset(i % WIDE, rows - 1 - i / WIDE, 0);
            level.setBlockAndUpdate(wall, Blocks.SMOOTH_STONE.defaultBlockState());
            if (i < items.size()) {
                ItemFrame frame = new ItemFrame(level, wall.south(), Direction.SOUTH);
                frame.setItem(new ItemStack(items.get(i)), false);
                frame.setInvisible(true);
                level.addFreshEntity(frame);
            }
        }
        var sets = List.of(List.of(ModItems.CHITIN_HELMET, ModItems.CHITIN_CHESTPLATE, ModItems.CHITIN_LEGGINGS, ModItems.CHITIN_BOOTS),
                List.of(ModItems.BLACK_CHITIN_HELMET, ModItems.BLACK_CHITIN_CHESTPLATE, ModItems.BLACK_CHITIN_LEGGINGS, ModItems.BLACK_CHITIN_BOOTS),
                List.of(ModItems.BLACK_CHITIN_HELMET, ModItems.BLACK_CHITIN_CHESTPLATE, ModItems.BLACK_CHITIN_LEGGINGS, ModItems.BLACK_CHITIN_BOOTS));
        for (int i = 0; i < 3; i++) {
            ArmorStand stand = EntityType.ARMOR_STAND.create(level);
            stand.setPos(28.7 + i * 1.8, -60.0, 0.5);
            stand.setYRot(i == 2 ? 180.0F : 0.0F);
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int k = 0; k < 4; k++) {
                stand.setItemSlot(slots[k], sets.get(i).get(k).toStack());
            }
            level.addFreshEntity(stand);
        }
        double middle = WIDE / 2.0;
        FotosTitan.look(player, new Vec3(middle, HOME.getY() + rows / 2.0, 6.4), new Vec3(middle, HOME.getY() + rows / 2.0, 1.0));
    }

    private FotosObjetos() {
    }
}
