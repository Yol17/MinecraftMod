package io.github.yol17.finalera.item;

import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** ADN de un animal del Carbonífero. Dice de cuál es; clonarlos todavía no se puede. */
public class AncientDnaItem extends Item {
    /** Los del mod que de verdad aparecieron adentro de estas bochas, en Mazon Creek. */
    private static final List<Supplier<? extends EntityType<?>>> FOUND = List.of(ModEntities.TULLIMONSTRUM, ModEntities.AMPHIBAMUS, ModEntities.BANDRINGA,
            ModEntities.MAZOTHAIROS, ModEntities.ARTHROLYCOSA);

    public AncientDnaItem(Properties properties) {
        super(properties);
    }

    public static ItemStack roll(RandomSource random) {
        ItemStack stack = ModItems.ANCIENT_DNA.toStack();
        stack.set(ModDataComponents.ANIMAL.get(), BuiltInRegistries.ENTITY_TYPE.getKey(FOUND.get(random.nextInt(FOUND.size())).get()));
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (stack.has(ModDataComponents.ANIMAL.get())) {
            tooltip.add(BuiltInRegistries.ENTITY_TYPE.get(stack.get(ModDataComponents.ANIMAL.get())).getDescription().copy().withStyle(ChatFormatting.GREEN));
        }
        tooltip.add(Component.translatable("tooltip.finalera.not_yet").withStyle(ChatFormatting.GRAY));
    }
}
