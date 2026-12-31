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
public record Craft(Room room, int stage, ItemLike item, int count, Trait trait, List<Supply> needs, ItemLike from) {
    /** Lo que deja el Arthropleura titán, una por pieza. Es de otro código: si no está, no se pide. */
    private static final net.minecraft.resources.ResourceLocation PLATE = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(io.github.yol17.finalera.FinalEra.MOD_ID, "arthropleura_plate");

    /** Mejora algo que ya existe: conserva encantamientos, nombre y poderes, y el desgaste queda en la misma proporción. */
    private static Craft improve(ItemLike to, ItemLike from, boolean armor, Supply... needs) {
        List<Supply> all = new ArrayList<>(List.of(needs));
        if (armor && net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(PLATE)) {
            all.add(new Supply(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(PLATE), 1));
        }
        return new Craft(Room.WORKSHOP, 2, to, 1, null, List.copyOf(all), from);
    }

    /** Templar no cambia el objeto: dura la mitad más. */
    public boolean tempers() {
        return from == ModItems.STEEL_INGOT;
    }

    public static boolean canTemper(ItemStack stack) {
        return stack.isDamageableItem() && !stack.getOrDefault(ModDataComponents.TEMPERED.get(), false);
    }

    private static List<Craft> all;

    private static Craft make(Room room, int stage, ItemLike item, int count, Supply... needs) {
        return new Craft(room, stage, item, count, null, List.of(needs), null);
    }

    private static Craft gene(int stage, Trait trait, Supply... needs) {
        return new Craft(Room.LABORATORY, stage, ModItems.RIFT_AMBER, 1, trait, List.of(needs), null);
    }

    private static Supply of(ItemLike item, int count) {
        return new Supply(item, count);
    }

    /** Todas las recetas, en el orden en que se muestran. */
    public static List<Craft> all() {
        if (all == null) {
            all = List.of(
                    make(Room.WORKSHOP, 1, ModItems.CHITIN_SPEAR, 1, of(ModItems.CHITIN, 4), of(ModBlocks.LEPIDODENDRON_PLANKS, 6), of(Items.COPPER_INGOT, 2)),
                    make(Room.WORKSHOP, 1, ModItems.CHITIN_PICKAXE, 1, of(ModItems.CHITIN, 3), of(ModBlocks.LEPIDODENDRON_PLANKS, 4), of(Items.COPPER_INGOT, 2)),
                    make(Room.WORKSHOP, 1, ModItems.SCALE_SHIELD, 1, of(ModItems.HARD_SCALE, 8), of(ModBlocks.LEPIDODENDRON_PLANKS, 4), of(Items.COPPER_INGOT, 3)),
                    make(Room.WORKSHOP, 1, ModItems.CHITIN_HELMET, 1, of(ModItems.CHITIN, 5), of(Items.COPPER_INGOT, 3)),
                    make(Room.WORKSHOP, 1, ModItems.CHITIN_CHESTPLATE, 1, of(ModItems.CHITIN, 8), of(Items.COPPER_INGOT, 5)),
                    make(Room.WORKSHOP, 1, ModItems.CHITIN_LEGGINGS, 1, of(ModItems.CHITIN, 7), of(Items.COPPER_INGOT, 4)),
                    make(Room.WORKSHOP, 1, ModItems.CHITIN_BOOTS, 1, of(ModItems.CHITIN, 4), of(Items.COPPER_INGOT, 3)),
                    new Craft(Room.WORKSHOP, 1, ModItems.MUD_BOOTS, 1, null, List.of(of(ModItems.PHOLIDERPETON_HIDE, 5), of(ModItems.RESIN, 4)), ModItems.CHITIN_BOOTS),
                    make(Room.WORKSHOP, 1, ModItems.GLIDER, 1, of(ModItems.MEGANEURA_WING, 4), of(ModItems.CHITIN, 4), of(ModItems.RESIN, 4)),
                    make(Room.WORKSHOP, 1, ModItems.DIVER_HELMET, 1, of(ModItems.NACRE_SHELL, 5), of(Items.GLASS, 2), of(ModItems.CHITIN, 2)),
                    make(Room.WORKSHOP, 2, ModItems.HOOK, 1, of(ModItems.CHITIN, 4), of(Items.IRON_INGOT, 4), of(ModBlocks.WALCHIA_PLANKS, 8), of(Items.COAL, 8)),
                    make(Room.WORKSHOP, 2, ModItems.BOLAS, 4, of(Items.COBBLESTONE, 6), of(ModBlocks.CHARRED_LOG, 2), of(ModItems.CHITIN, 1)),
                    improve(ModItems.BLACK_CHITIN_PICKAXE, ModItems.CHITIN_PICKAXE, false, of(ModItems.BLACK_CHITIN, 3), of(ModItems.STEEL_INGOT, 1)),
                    improve(ModItems.BLACK_CHITIN_SPEAR, ModItems.CHITIN_SPEAR, false, of(ModItems.BLACK_CHITIN, 4), of(ModItems.STEEL_INGOT, 1)),
                    improve(ModItems.BLACK_CHITIN_HELMET, ModItems.CHITIN_HELMET, true, of(ModItems.BLACK_CHITIN, 4), of(ModItems.STEEL_INGOT, 1)),
                    improve(ModItems.BLACK_CHITIN_CHESTPLATE, ModItems.CHITIN_CHESTPLATE, true, of(ModItems.BLACK_CHITIN, 7), of(ModItems.STEEL_INGOT, 2)),
                    improve(ModItems.BLACK_CHITIN_LEGGINGS, ModItems.CHITIN_LEGGINGS, true, of(ModItems.BLACK_CHITIN, 6), of(ModItems.STEEL_INGOT, 2)),
                    improve(ModItems.BLACK_CHITIN_BOOTS, ModItems.CHITIN_BOOTS, true, of(ModItems.BLACK_CHITIN, 3), of(ModItems.STEEL_INGOT, 1)),
                    new Craft(Room.WORKSHOP, 2, ModItems.STEEL_INGOT, 1, null, List.of(of(ModItems.STEEL_INGOT, 3)), ModItems.STEEL_INGOT),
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
        return trait != null ? trait.title() : tempers() ? Component.translatable("craft.finalera.temper.title") : icon().getHoverName();
    }

    public Component describe() {
        return trait != null ? trait.describe() : tempers() ? Component.translatable("craft.finalera.temper") : Component.translatable("craft.finalera." + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.asItem()).getPath());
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

    /** Lo guardado en el depósito, según le contó el servidor al cliente. */
    private static java.util.Map<Integer, Integer> known = java.util.Map.of();

    public static void receive(java.util.Map<Integer, Integer> counts) {
        known = counts;
    }

    /** Cuántos tiene a mano: encima y, si ya hay bocas, en el depósito. */
    public static int count(Player player, ItemLike item) {
        int carried = player.getInventory().countItem(item.asItem());
        if (player.level().isClientSide) {
            return carried + known.getOrDefault(net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(item.asItem()), 0);
        }
        Depot depot = Depot.supplier(player);
        return carried + (depot == null ? 0 : depot.count(item.asItem()));
    }

    /** Le cuenta al cliente qué hay guardado de lo que se usa en las mesas. */
    public static void tell(Player player) {
        if (player instanceof net.minecraft.server.level.ServerPlayer listener) {
            Depot depot = Depot.supplier(player);
            java.util.Map<Integer, Integer> counts = new java.util.HashMap<>();
            if (depot != null) {
                all().stream().flatMap(craft -> craft.needs.stream()).map(need -> need.item().asItem()).distinct()
                        .forEach(item -> counts.put(net.minecraft.core.registries.BuiltInRegistries.ITEM.getId(item), depot.count(item)));
            }
            io.github.yol17.finalera.network.DepotPayloads.send(listener, new io.github.yol17.finalera.network.DepotPayloads.Stock(counts));
        }
    }

    /** Dónde está lo que se va a mejorar: para templar, lo que tiene en la mano. Menos uno si no lo tiene. */
    public int base(Player player) {
        if (tempers()) {
            return canTemper(player.getMainHandItem()) ? player.getInventory().selected : -1;
        }
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(from.asItem())) {
                return slot;
            }
        }
        return -1;
    }

    private ItemStack improved(ItemStack old) {
        double worn = old.getDamageValue() / (double) Math.max(1, old.getMaxDamage());
        boolean tempered = tempers() || old.getOrDefault(ModDataComponents.TEMPERED.get(), false);
        ItemStack better = tempers() ? old.copy() : old.transmuteCopy(item, 1);
        if (tempered) {
            better.set(ModDataComponents.TEMPERED.get(), true);
            better.set(net.minecraft.core.component.DataComponents.MAX_DAMAGE, better.getItem().components().getOrDefault(net.minecraft.core.component.DataComponents.MAX_DAMAGE, 1) * 3 / 2);
        }
        better.setDamageValue((int) Math.round(better.getMaxDamage() * worn));
        return better;
    }

    public boolean isReady(Player player) {
        if (trait != null && egg(player.getInventory()) < 0 || from != null && base(player) < 0) {
            return false;
        }
        return player.isCreative() || needs.stream().allMatch(need -> count(player, need.item()) >= need.count());
    }

    /** Cobra los materiales y entrega. */
    public boolean perform(Player player) {
        if (!isReady(player)) {
            return false;
        }
        List<ItemStack> given = new ArrayList<>();
        if (from != null) {
            int slot = base(player);
            ItemStack better = improved(player.getInventory().getItem(slot));
            // Queda en el mismo lugar: lo puesto sigue puesto.
            player.getInventory().setItem(slot, better);
        } else if (trait == null) {
            given.add(icon());
        } else {
            ItemStack egg = player.getInventory().removeItem(egg(player.getInventory()), 1);
            egg.set(ModDataComponents.TRAIT.get(), trait);
            given.add(egg);
        }
        if (!player.isCreative()) {
            // Primero lo que lleva encima; lo que falte sale del depósito.
            Supply.gather(player, needs, new int[needs.size()], Depot.supplier(player));
        }
        given.forEach(stack -> player.getInventory().placeItemBackInInventory(stack));
        return true;
    }
}
