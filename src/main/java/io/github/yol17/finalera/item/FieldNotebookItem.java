package io.github.yol17.finalera.item;

import io.github.yol17.finalera.notebook.TitanNotes;
import io.github.yol17.finalera.client.screen.ClientScreens;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModItems;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Cuaderno de campo. */
public class FieldNotebookItem extends Item {
    /** Si el del jugador de esta pantalla tiene algo nuevo para leer. Solo lo cambia el cliente. */
    public static boolean glows;

    public FieldNotebookItem(Properties properties) {
        super(properties);
    }

    /** La primera vez que entra a la máquina aparece en el inventario. El que ya tenía uno no recibe otro. */
    public static void give(Player player) {
        if (player.getData(ModAttachments.NOTEBOOK_GIVEN)) {
            return;
        }
        player.setData(ModAttachments.NOTEBOOK_GIVEN, true);
        if (player.getInventory().contains(stack -> stack.getItem() instanceof FieldNotebookItem)) {
            return;
        }
        ItemStack book = ModItems.FIELD_NOTEBOOK.toStack();
        if (!player.getInventory().add(book)) {
            // Con el inventario lleno queda a sus pies.
            player.drop(book, false);
        }
        player.sendSystemMessage(Component.translatable("message.finalera.notebook_given"));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) {
            ClientScreens.openNotebook();
        } else {
            // La pantalla ya se quedó con la lista de lo nuevo.
            TitanNotes.read(player);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return glows || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.field_notebook").withStyle(ChatFormatting.GRAY));
    }
}
