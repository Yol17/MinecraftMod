package io.github.yol17.finalera.item;

import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.entity.Trait;
import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Muestra de ADN o huevo de una especie. Dice cuánto ADN vivo tiene. */
public class GeneticItem extends Item {
    private final Species species;

    public GeneticItem(Species species, Properties properties) {
        super(properties);
        this.species = species;
    }

    public static boolean isEgg(ItemStack stack) {
        return stack.getItem() instanceof GeneticItem item && stack.is(ModItems.egg(item.species, 0).getItem());
    }

    public Species species() {
        return species;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (stack.getOrDefault(ModDataComponents.WILD.get(), false)) {
            tooltip.add(Component.translatable("tooltip.finalera.wild").withStyle(ChatFormatting.GOLD));
            return;
        }
        int genome = stack.getOrDefault(ModDataComponents.GENOME.get(), 0);
        tooltip.add(Component.translatable("tooltip.finalera.genome", genome)
                .withStyle(genome >= 100 ? ChatFormatting.GREEN : ChatFormatting.GOLD));
        Trait trait = stack.get(ModDataComponents.TRAIT.get());
        if (trait != null) {
            tooltip.add(Component.translatable("tooltip.finalera.trait", trait.title()).withStyle(ChatFormatting.AQUA));
        }
    }
}
