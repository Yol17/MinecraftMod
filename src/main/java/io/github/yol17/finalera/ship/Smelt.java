package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.item.Rust;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;

/**
 * Lo que sabe hacer cada cámara del horno. La primera quema turba y la segunda, antracita; para sumar otra alcanza con agregar su combustible, sus
 * recetas acá y subir {@link Foundry#WORKING}.
 *
 * @param chamber de una en más
 * @param icon lo que se muestra
 * @param main lo que va al fuego, y cuántos
 * @param extra lo que se agrega, uno por vez; nulo si no lleva nada
 */
public record Smelt(int chamber, ItemStack icon, Item show, Predicate<ItemStack> main, int count, Item extra, UnaryOperator<ItemStack> result) {
    /** Lo que tarda una tanda. */
    public static final int TICKS = 100;
    private static List<Smelt> all;

    private static Smelt simple(int chamber, ItemLike from, ItemLike to, int many) {
        return new Smelt(chamber, new ItemStack(to, many), from.asItem(), stack -> stack.is(from.asItem()), 1, null, stack -> new ItemStack(to, many));
    }

    public static List<Smelt> all() {
        if (all == null) {
            all = List.of(
                    new Smelt(1, new ItemStack(Items.COPPER_INGOT), Items.RAW_COPPER, stack -> stack.is(Items.RAW_COPPER) || stack.is(Tags.Items.ORES_COPPER), 1, null, stack -> new ItemStack(Items.COPPER_INGOT)),
                    new Smelt(2, new ItemStack(Items.IRON_INGOT), ModItems.SIDERITE.get(), stack -> stack.is(ModItems.SIDERITE.get()) || stack.is(ModBlocks.SIDERITE_NODULE.get().asItem()) || stack.is(Items.RAW_IRON)
                            || stack.is(Tags.Items.ORES_IRON), 1, null, stack -> new ItemStack(Items.IRON_INGOT)),
                    new Smelt(2, new ItemStack(Items.IRON_INGOT, 2), ModItems.ROASTED_SIDERITE.get(), stack -> stack.is(ModItems.ROASTED_SIDERITE.get()) || stack.is(ModBlocks.ROASTED_SIDERITE_NODULE.get().asItem()), 1, null,
                            stack -> new ItemStack(Items.IRON_INGOT, 2)),
                    new Smelt(2, new ItemStack(ModItems.STEEL_INGOT.get()), Items.IRON_INGOT, stack -> stack.is(Items.IRON_INGOT), 1, Items.COAL, stack -> new ItemStack(ModItems.STEEL_INGOT.get())),
                    new Smelt(2, new ItemStack(ModItems.BLACK_CHITIN.get()), ModItems.CHITIN.get(), stack -> stack.is(ModItems.CHITIN.get()), 2, ModItems.ANTHRACITE.get(), stack -> new ItemStack(ModItems.BLACK_CHITIN.get())),
                    new Smelt(2, new ItemStack(ModItems.RUSTED_IRON.get()), ModItems.RUSTED_IRON.get(), Rust::isRusted, 1, null, Rust::restore));
        }
        return all;
    }

    /** Qué quema esa cámara. Nulo si todavía no se sabe. */
    public static Item fuel(int chamber) {
        return chamber == 1 ? ModBlocks.PEAT.get().asItem() : chamber == 2 ? ModItems.ANTHRACITE.get() : null;
    }

    /** Cuántas tandas da cada pedazo. */
    public static int burns(int chamber) {
        return chamber == 1 ? 4 : 8;
    }

    /** La que sale con eso puesto, o nulo. */
    public static Smelt find(int chamber, ItemStack main, ItemStack extra) {
        for (Smelt smelt : all()) {
            if (smelt.chamber == chamber && smelt.main.test(main) && main.getCount() >= smelt.count && (smelt.extra == null || extra.is(smelt.extra))) {
                return smelt;
            }
        }
        return null;
    }

    public static boolean isMain(int chamber, ItemStack stack) {
        return all().stream().anyMatch(smelt -> smelt.chamber == chamber && smelt.main.test(stack));
    }

    public static boolean isExtra(int chamber, ItemStack stack) {
        return all().stream().anyMatch(smelt -> smelt.chamber == chamber && smelt.extra != null && stack.is(smelt.extra));
    }

    public boolean restores() {
        return show == ModItems.RUSTED_IRON.get();
    }
}
