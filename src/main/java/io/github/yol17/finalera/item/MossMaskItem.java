package io.github.yol17.finalera.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Máscara de musgo y carbón: en el humo de las cuevas el aire dura ocho veces más. Se gasta mientras filtra. Ver SmokeBreath. */
public class MossMaskItem extends ArmorItem {
    /** Cada cuántos ticks se le va un punto de aire al que la lleva. Sin ella se van dos por tick. */
    public static final int FILTER = 4;
    /** Cada cuántos ticks se gasta. */
    public static final int WEAR = 40;

    public MossMaskItem(Holder<ArmorMaterial> material, Properties properties) {
        super(material, Type.HELMET, properties);
    }

    public static boolean wears(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof MossMaskItem;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.moss_mask").withStyle(ChatFormatting.GOLD));
    }
}
