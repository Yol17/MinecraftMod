package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.entity.Trait;
import io.github.yol17.finalera.item.GeneticItem;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;

/** Lo que solo se puede hacer adentro de la máquina: en la forja del taller o en la mesa de genes del laboratorio. */
public record Craft(Room room, int stage, ItemLike item, int count, Trait trait, List<Supply> needs) {
    private static List<Craft> all;

    private static Craft make(Room room, int stage, ItemLike item, int count, Supply... needs) {
        return new Craft(room, stage, item, count, null, List.of(needs));
    }

    private static Craft gene(int stage, Trait trait, Supply... needs) {
        return new Craft(Room.LABORATORY, stage, ModItems.RIFT_AMBER, 1, trait, List.of(needs));
    }

    private static Supply of(ItemLike item, int count) {
        return new Supply(item, count);
    }

    /** Todas las recetas, en el orden en que se muestran. */
    public static List<Craft> all() {
        if (all == null) {
            all = List.of(
                    make(Room.WORKSHOP, 1, ModItems.CHITIN_SPEAR, 1, of(ModItems.CHITIN, 4), of(ModBlocks.LEPIDODENDRON_PLANKS, 6), of(Items.COPPER_INGOT, 2)),
                    make(Room.WORKSHOP, 1, ModItems.CHITIN_PICKAXE, 1, of(ModItems.CHITIN, 5), of(ModBlocks.LEPIDODENDRON_PLANKS, 4), of(Items.COPPER_INGOT, 2)),
                    make(Room.WORKSHOP, 1, ModItems.SCALE_SHIELD, 1, of(ModItems.HARD_SCALE, 8), of(ModBlocks.LEPIDODENDRON_PLANKS, 4), of(Items.COPPER_INGOT, 3)),
                    make(Room.WORKSHOP, 1, ModItems.CHITIN_HELMET, 1, of(ModItems.CHITIN, 5), of(Items.COPPER_INGOT, 3)),
                    make(Room.WORKSHOP, 1, ModItems.CHITIN_CHESTPLATE, 1, of(ModItems.CHITIN, 8), of(Items.COPPER_INGOT, 5)),
                    make(Room.WORKSHOP, 1, ModItems.CHITIN_LEGGINGS, 1, of(ModItems.CHITIN, 7), of(Items.COPPER_INGOT, 4)),
                    make(Room.WORKSHOP, 1, ModItems.CHITIN_BOOTS, 1, of(ModItems.CHITIN, 4), of(Items.COPPER_INGOT, 3)),
                    make(Room.WORKSHOP, 1, ModItems.BLACK_CHITIN_HELMET, 1, of(ModItems.CHITIN_HELMET, 1), of(ModItems.ARTHROPLEURA_PLATE, 1), of(ModItems.ANTHRACITE, 4), of(ModItems.RESIN, 2)),
                    make(Room.WORKSHOP, 1, ModItems.BLACK_CHITIN_CHESTPLATE, 1, of(ModItems.CHITIN_CHESTPLATE, 1), of(ModItems.ARTHROPLEURA_PLATE, 1), of(ModItems.ANTHRACITE, 4), of(ModItems.RESIN, 2)),
                    make(Room.WORKSHOP, 1, ModItems.BLACK_CHITIN_LEGGINGS, 1, of(ModItems.CHITIN_LEGGINGS, 1), of(ModItems.ARTHROPLEURA_PLATE, 1), of(ModItems.ANTHRACITE, 4), of(ModItems.RESIN, 2)),
                    make(Room.WORKSHOP, 1, ModItems.BLACK_CHITIN_BOOTS, 1, of(ModItems.CHITIN_BOOTS, 1), of(ModItems.ARTHROPLEURA_PLATE, 1), of(ModItems.ANTHRACITE, 4), of(ModItems.RESIN, 2)),
                    make(Room.WORKSHOP, 1, ModItems.MUD_BOOTS, 1, of(ModItems.CHITIN_BOOTS, 1), of(ModItems.PHOLIDERPETON_HIDE, 5), of(ModItems.RESIN, 4)),
                    make(Room.WORKSHOP, 1, ModItems.GLIDER, 1, of(ModItems.MEGANEURA_WING, 4), of(ModItems.CHITIN, 4), of(ModItems.RESIN, 4)),
                    make(Room.WORKSHOP, 1, ModItems.DIVER_HELMET, 1, of(ModItems.NACRE_SHELL, 5), of(Items.GLASS, 2), of(ModItems.CHITIN, 2)),
                    make(Room.WORKSHOP, 2, ModItems.HOOK, 1, of(ModItems.CHITIN, 4), of(Items.IRON_INGOT, 4), of(ModBlocks.WALCHIA_PLANKS, 8), of(Items.COAL, 8)),
                    make(Room.WORKSHOP, 2, ModItems.BOLAS, 4, of(Items.COBBLESTONE, 6), of(ModBlocks.CHARRED_LOG, 2), of(ModItems.CHITIN, 1)),
                    make(Room.WORKSHOP, 3, ModItems.VOLCANIC_AXE, 1, of(Items.OBSIDIAN, 4), of(Items.BONE, 6), of(ModBlocks.ASH, 16)),
                    make(Room.WORKSHOP, 3, ModItems.VOLCANIC_HELMET, 1, of(Items.BONE, 10), of(ModBlocks.ASH, 16), of(ModBlocks.GYPSUM, 8), of(Items.IRON_INGOT, 4)),
                    make(Room.WORKSHOP, 3, ModItems.VOLCANIC_CHESTPLATE, 1, of(Items.BONE, 16), of(ModBlocks.ASH, 28), of(ModBlocks.GYPSUM, 14), of(Items.IRON_INGOT, 7)),
                    make(Room.WORKSHOP, 3, ModItems.VOLCANIC_LEGGINGS, 1, of(Items.BONE, 14), of(ModBlocks.ASH, 24), of(ModBlocks.GYPSUM, 12), of(Items.IRON_INGOT, 6)),
                    make(Room.WORKSHOP, 3, ModItems.VOLCANIC_BOOTS, 1, of(Items.BONE, 8), of(ModBlocks.ASH, 12), of(ModBlocks.GYPSUM, 6), of(Items.IRON_INGOT, 3)),
                    gene(2, Trait.SWIFT, of(ModItems.AMBER, 3), of(ModBlocks.GINKGO_PLANKS, 16), of(Items.SUGAR, 8)),
                    gene(2, Trait.GENTLE, of(ModItems.AMBER, 3), of(ModBlocks.CLATHROPTERIS, 8), of(Items.HONEYCOMB, 2)),
                    gene(3, Trait.STRONG, of(ModItems.AMBER, 5), of(ModBlocks.SULFUR, 8), of(Items.BONE, 12)),
                    gene(3, Trait.TOUGH, of(ModItems.AMBER, 5), of(Blocks.BASALT, 24), of(ModItems.CHITIN, 8)),
                    gene(3, Trait.GIANT, of(ModItems.AMBER, 8), of(ModBlocks.GASTROLITH, 16), of(ModBlocks.SEQUOIA_LOG, 16)));
        }
        return all;
    }

    public static List<Craft> of(Room room) {
        return all().stream().filter(craft -> craft.room == room).toList();
    }

    public ItemStack icon() {
        return new ItemStack(item, count);
    }

    public Component title() {
        return trait != null ? trait.title() : icon().getHoverName();
    }

    public Component describe() {
        return trait != null ? trait.describe() : Component.translatable("craft.finalera." + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.asItem()).getPath());
    }

    /** Un huevo de clon sin tocar. */
    public static int egg(Inventory inventory) {
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (GeneticItem.isEgg(stack) && !stack.getOrDefault(ModDataComponents.WILD.get(), false) && !stack.has(ModDataComponents.TRAIT.get())) {
                return slot;
            }
        }
        return -1;
    }

    public boolean isReady(Player player) {
        if (trait != null && egg(player.getInventory()) < 0) {
            return false;
        }
        return player.isCreative() || needs.stream().allMatch(need -> player.getInventory().countItem(need.item().asItem()) >= need.count());
    }

    /** Si se mejora una pieza de armadura, la nueva se queda con los encantamientos y el nombre de la que se gasta. */
    private ItemStack inherit(Player player, ItemStack made) {
        for (Supply need : needs) {
            if (need.item().asItem() instanceof net.minecraft.world.item.ArmorItem old) {
                for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                    ItemStack worn = player.getInventory().getItem(slot);
                    if (worn.is(old)) {
                        made.set(net.minecraft.core.component.DataComponents.ENCHANTMENTS, worn.getEnchantments());
                        made.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, worn.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME));
                        return made;
                    }
                }
            }
        }
        return made;
    }

    /** Cobra los materiales y entrega. */
    public boolean perform(Player player) {
        if (!isReady(player)) {
            return false;
        }
        List<ItemStack> given = new ArrayList<>();
        if (trait == null) {
            given.add(inherit(player, icon()));
        } else {
            ItemStack egg = player.getInventory().removeItem(egg(player.getInventory()), 1);
            egg.set(ModDataComponents.TRAIT.get(), trait);
            given.add(egg);
        }
        if (!player.isCreative()) {
            for (Supply need : needs) {
                int left = need.count();
                for (int slot = 0; slot < player.getInventory().getContainerSize() && left > 0; slot++) {
                    ItemStack stack = player.getInventory().getItem(slot);
                    if (stack.is(need.item().asItem())) {
                        int taken = Math.min(left, stack.getCount());
                        stack.shrink(taken);
                        left -= taken;
                    }
                }
            }
        }
        given.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
        return true;
    }
}
