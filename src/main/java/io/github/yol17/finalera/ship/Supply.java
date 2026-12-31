package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.Era;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

/** Lo que la máquina necesita para salir de cada época. Siempre son cosas que se consiguen ahí mismo. */
public record Supply(ItemLike item, int count) {
    public static final int KINDS = 2;

    public static List<Supply> of(Era era) {
        return switch (era) {
            case PANTANO -> List.of(new Supply(Items.COAL, 24), new Supply(ModBlocks.LEPIDODENDRON_PLANKS, 32));
            case QUEMADO -> List.of(new Supply(ModBlocks.CHARRED_LOG, 16), new Supply(ModBlocks.WALCHIA_PLANKS, 32));
            case CENIZA -> List.of(new Supply(ModBlocks.ASH, 32), new Supply(ModBlocks.DICROIDIUM_PLANKS, 32));
            case SALINA -> List.of(new Supply(ModBlocks.GYPSUM, 24), new Supply(ModBlocks.GINKGO_PLANKS, 24));
            case POLAR -> List.of(new Supply(ModBlocks.SULFUR, 12), new Supply(ModBlocks.PODOCARP_PLANKS, 32));
            case SABANA -> List.of(new Supply(ModBlocks.GASTROLITH, 12), new Supply(ModBlocks.SEQUOIA_PLANKS, 48));
            case LLANURA -> List.of(new Supply(ModItems.TAR, 8), new Supply(ModBlocks.CHEIROLEPIS_PLANKS, 32));
            case BOSQUE -> List.of(new Supply(ModItems.AMBER, 4), new Supply(ModBlocks.ARAUCARIA_PLANKS, 48));
            case DESIERTO -> List.of(new Supply(ModBlocks.PETRIFIED_LOG, 16), new Supply(Items.BONE, 12));
            case COSTA -> List.of(new Supply(ModBlocks.COQUINA, 32), new Supply(ModBlocks.PALM_PLANKS, 24));
        };
    }

    /** Pasa de la mochila, y si no alcanza del depósito, lo que falte. El depósito puede ser nulo. */
    public static boolean gather(Player player, List<Supply> needs, int[] loaded, Depot depot) {
        boolean any = false;
        for (int i = 0; i < needs.size(); i++) {
            Item item = needs.get(i).item().asItem();
            int count = needs.get(i).count();
            for (int slot = 0; slot < player.getInventory().getContainerSize() && loaded[i] < count; slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.is(item)) {
                    int taken = Math.min(stack.getCount(), count - loaded[i]);
                    stack.shrink(taken);
                    loaded[i] += taken;
                    any = true;
                }
            }
            if (depot != null && loaded[i] < count) {
                int taken = depot.spend(item, count - loaded[i]);
                loaded[i] += taken;
                any |= taken > 0;
            }
        }
        return any;
    }

    public static boolean isFull(List<Supply> needs, int[] loaded) {
        for (int i = 0; i < needs.size(); i++) {
            if (loaded[i] < needs.get(i).count()) {
                return false;
            }
        }
        return true;
    }

    public ItemStack stack() {
        return new ItemStack(item);
    }
}
