package io.github.yol17.finalera.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Un animal entero adentro de una bocha de siderita. Sale sin identificar: el laboratorio dice de quién es. */
public class PerfectFossilItem extends Item {
    public PerfectFossilItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.finalera.unidentified").withStyle(ChatFormatting.GRAY));
    }
}
