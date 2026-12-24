package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.Era;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** Lo que la máquina necesita para salir de cada época. Siempre son cosas que se consiguen ahí mismo. */
public record Supply(ItemLike item, int count) {
    public static final int KINDS = 2;

    public static List<Supply> of(Era era) {
        return switch (era) {
            case PANTANO -> List.of(new Supply(Items.COAL, 24), new Supply(ModBlocks.LEPIDODENDRON_PLANKS, 32));
            case LLANURA -> List.of(new Supply(ModBlocks.TAR, 8), new Supply(ModBlocks.CHEIROLEPIS_PLANKS, 32));
            case BOSQUE -> List.of(new Supply(ModItems.AMBER, 4), new Supply(ModBlocks.ARAUCARIA_PLANKS, 48));
            case DESIERTO -> List.of(new Supply(ModBlocks.PETRIFIED_LOG, 16), new Supply(Items.BONE, 12));
            case COSTA -> List.of(new Supply(ModBlocks.COQUINA, 32), new Supply(ModBlocks.PALM_PLANKS, 24));
        };
    }

    public ItemStack stack() {
        return new ItemStack(item);
    }
}
