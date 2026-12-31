package io.github.yol17.finalera.item;

import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * El óxido de la caída. Las herramientas y armaduras de hierro siguen andando, pero gastadas y lentas; el hierro suelto no sirve para nada. La
 * cámara de antracita lo devuelve como estaba.
 */
public final class Rust {
    /** Hasta dónde llega el desgaste. */
    private static final double WORN = 0.8;

    public static boolean isRusted(ItemStack stack) {
        return stack.has(ModDataComponents.RUST.get()) || stack.is(ModItems.RUSTED_IRON.get()) && stack.has(ModDataComponents.METAL.get());
    }

    /** Lo mismo, oxidado. Lo que no se oxida vuelve igual. */
    public static ItemStack spoil(ItemStack stack) {
        if (stack.isEmpty() || isRusted(stack) || !stack.is(ModTags.RUSTS)) {
            return stack;
        }
        if (stack.isDamageableItem()) {
            ItemStack worn = stack.copy();
            worn.set(ModDataComponents.RUST.get(), stack.getDamageValue());
            worn.setDamageValue(Math.max(stack.getDamageValue(), (int) (stack.getMaxDamage() * WORN)));
            return worn;
        }
        // Con nombre o algo propio se deja como está, para no perderlo.
        if (!stack.getComponentsPatch().isEmpty()) {
            return stack;
        }
        ItemStack lump = new ItemStack(ModItems.RUSTED_IRON.get(), stack.getCount());
        lump.set(ModDataComponents.METAL.get(), BuiltInRegistries.ITEM.getKey(stack.getItem()));
        return lump;
    }

    /** Uno, como era. Lo que se gastó después de la caída queda gastado. */
    public static ItemStack restore(ItemStack stack) {
        Integer before = stack.get(ModDataComponents.RUST.get());
        if (before != null) {
            ItemStack clean = stack.copyWithCount(1);
            clean.remove(ModDataComponents.RUST.get());
            int fallen = Math.max(before, (int) (stack.getMaxDamage() * WORN));
            clean.setDamageValue(Math.max(0, before + stack.getDamageValue() - fallen));
            return clean;
        }
        Item metal = stack.has(ModDataComponents.METAL.get()) ? BuiltInRegistries.ITEM.get(stack.get(ModDataComponents.METAL.get())) : null;
        return metal == null ? stack.copyWithCount(1) : new ItemStack(metal);
    }

    /** La caída, una sola vez por jugador. */
    public static void fall(ServerPlayer player) {
        boolean any = false;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            ItemStack after = spoil(stack);
            if (after != stack) {
                player.getInventory().setItem(slot, after);
                any = true;
            }
        }
        if (any) {
            player.sendSystemMessage(Component.translatable("message.finalera.rusted").withStyle(ChatFormatting.GOLD));
        }
    }

    public static void onDig(PlayerEvent.BreakSpeed event) {
        if (event.getEntity().getMainHandItem().has(ModDataComponents.RUST.get())) {
            event.setNewSpeed(event.getNewSpeed() * 0.5F);
        }
    }

    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (isRusted(stack)) {
            event.getToolTip().add(1, Component.translatable("tooltip.finalera.rusted").withStyle(ChatFormatting.RED));
        }
        if (stack.getOrDefault(ModDataComponents.TEMPERED.get(), false)) {
            event.getToolTip().add(1, Component.translatable("tooltip.finalera.tempered").withStyle(ChatFormatting.AQUA));
        }
    }

    private Rust() {
    }
}
