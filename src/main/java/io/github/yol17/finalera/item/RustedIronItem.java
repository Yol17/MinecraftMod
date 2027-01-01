package io.github.yol17.finalera.item;

import io.github.yol17.finalera.registry.ModDataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Lingotes, pepitas y bloques de hierro después de la caída. Recuerda qué era cada uno. */
public class RustedIronItem extends Item {
    public RustedIronItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        return stack.has(ModDataComponents.METAL.get()) ? Component.translatable("item.finalera.rusted_iron.of", BuiltInRegistries.ITEM.get(stack.get(ModDataComponents.METAL.get())).getDescription())
                : super.getName(stack);
    }
}
