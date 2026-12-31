package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.registry.ModItems;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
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
            case 205 -> Fotografo.onServer(mc, player -> FotosTitan.look(player, new Vec3(31.6, -58.3, 3.0), new Vec3(31.6, -58.8, 0.5)));
            case 260 -> Fotografo.shoot(mc, "objetos_2_capa_y_mascara");
            case 262 -> Fotografo.onServer(mc, player -> {
                splash(player.serverLevel());
                FotosTitan.look(player, new Vec3(50.5, -56.4, 7.5), new Vec3(50.5, -59.8, 1.5));
            });
            case 300 -> Fotografo.shoot(mc, "objetos_3_brea");
            case 301 -> Fotografo.onServer(mc, player -> io.github.yol17.finalera.block.TarPuddleBlock.light(player.serverLevel(), new BlockPos(47, -60, 1)));
            case 345 -> Fotografo.shoot(mc, "objetos_4_brea_prendida");
            case 350 -> Fotografo.onServer(mc, player -> FotosTitan.look(player, new Vec3(70.5, -58.0, 3.6), new Vec3(70.5, -59.6, 0.5)));
            case 470 -> Fotografo.shoot(mc, "objetos_5_carnada");
            case 475 -> {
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
        level.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING).set(false, player.server);
        level.getEntitiesOfClass(net.minecraft.world.entity.monster.Slime.class, new net.minecraft.world.phys.AABB(HOME).inflate(160.0)).forEach(net.minecraft.world.entity.Entity::discard);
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
                List.of(ModItems.MOSS_MASK, ModItems.FERN_CAPE, ModItems.CHITIN_LEGGINGS, ModItems.CHITIN_BOOTS));
        for (int i = 0; i < 3; i++) {
            ArmorStand stand = EntityType.ARMOR_STAND.create(level);
            stand.setPos(28.7 + i * 1.8, -60.0, 0.5);
            stand.setYRot(0.0F);
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int k = 0; k < 4; k++) {
                stand.setItemSlot(slots[k], sets.get(i).get(k).toStack());
            }
            level.addFreshEntity(stand);
        }
        // Un cazador suelto y una carnada a unos pasos.
        var hunter = io.github.yol17.finalera.registry.ModEntities.OPHIACODON.get().create(level);
        hunter.setPersistenceRequired();
        hunter.moveTo(76.5, -60.0, 0.5, 90.0F, 0.0F);
        for (int x = 60; x <= 82; x++) {
            for (int z = -6; z <= 5; z++) {
                if (x == 60 || x == 82 || z == -6 || z == 5) {
                    level.setBlockAndUpdate(new BlockPos(x, -60, z), Blocks.OAK_FENCE.defaultBlockState());
                }
            }
        }
        level.addFreshEntity(hunter);
        double middle = WIDE / 2.0;
        FotosTitan.look(player, new Vec3(middle, HOME.getY() + rows / 2.0, 5.0), new Vec3(middle, HOME.getY() + rows / 2.0, 1.0));
    }

    private static void splash(ServerLevel level) {
        io.github.yol17.finalera.block.TarPuddleBlock.splash(level, new BlockPos(47, -60, 1), false);
        io.github.yol17.finalera.block.TarPuddleBlock.splash(level, new BlockPos(54, -60, 1), false);
        level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, 70.5, -59.8, 0.5, ModItems.BAIT.toStack(), 0.0, 0.0, 0.0));
    }

    private FotosObjetos() {
    }
}
