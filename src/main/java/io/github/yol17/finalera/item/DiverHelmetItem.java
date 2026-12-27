package io.github.yol17.finalera.item;

import io.github.yol17.finalera.FinalEra;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Escafandra de nácar: las cámaras de las conchas guardan aire. Se ve lejos bajo el agua y se pica como en tierra. */
public class DiverHelmetItem extends ArmorItem {
    public DiverHelmetItem(Holder<ArmorMaterial> material, Properties properties) {
        super(material, Type.HELMET, properties);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        // El aire dura siete veces más, y se nada y se pica sin tanta resistencia.
        return with(with(with(super.getDefaultAttributeModifiers(stack), Attributes.OXYGEN_BONUS, 6.0), Attributes.SUBMERGED_MINING_SPEED, 0.8), Attributes.WATER_MOVEMENT_EFFICIENCY, 0.33);
    }

    private static ItemAttributeModifiers with(ItemAttributeModifiers base, Holder<Attribute> attribute, double amount) {
        return base.withModifierAdded(attribute, new AttributeModifier(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "diver"), amount, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HEAD);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.diver").withStyle(ChatFormatting.GOLD));
    }
}
