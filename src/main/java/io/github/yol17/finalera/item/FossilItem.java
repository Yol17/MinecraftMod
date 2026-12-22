package io.github.yol17.finalera.item;

import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Hueso suelto o enyesado: muestra qué pieza es y en qué estado está. */
public class FossilItem extends Item {
    public FossilItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        FossilBone bone = stack.get(ModDataComponents.BONE.get());
        if (bone != null) {
            tooltip.add(Component.translatable("item.finalera.gasparinisaura_" + bone.getSerializedName())
                    .withStyle(ChatFormatting.GRAY));
        }
        BoneCondition condition = stack.getOrDefault(ModDataComponents.CONDITION.get(), BoneCondition.INTACT);
        tooltip.add(Component.translatable("condition.finalera." + condition.getSerializedName())
                .withStyle(condition == BoneCondition.INTACT ? ChatFormatting.GREEN : ChatFormatting.GOLD));
    }
}
