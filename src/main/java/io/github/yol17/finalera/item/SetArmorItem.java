package io.github.yol17.finalera.item;

import io.github.yol17.finalera.registry.ModArmor;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Armaduras de la forja: con las cuatro piezas puestas dan algo que ninguna otra da. */
public class SetArmorItem extends ArmorItem {
    private final String set;

    public SetArmorItem(Holder<ArmorMaterial> material, Type type, Properties properties, String set) {
        super(material, type, properties);
        this.set = set;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.full_set").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("tooltip.finalera.set_" + set).withStyle(ChatFormatting.GOLD));
    }

    /** La quitina negra es quitina mejorada: conserva lo que hacía, también mezclada con piezas de la común. */
    private static boolean counts(ArmorMaterial piece, ArmorMaterial wanted) {
        return piece == wanted || wanted == ModArmor.CHITIN.value() && piece == ModArmor.BLACK_CHITIN.value();
    }

    public static boolean wears(LivingEntity entity, Holder<ArmorMaterial> material) {
        for (EquipmentSlot slot : List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET)) {
            if (!(entity.getItemBySlot(slot).getItem() instanceof ArmorItem piece) || !counts(piece.getMaterial().value(), material.value())) {
                return false;
            }
        }
        return true;
    }

    /** Quitina: los rayos no hacen nada y las caídas duelen la mitad. Volcánica: el fuego no quema y la lava, muy poco. */
    public static void onDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (event.getSource().is(DamageTypeTags.IS_LIGHTNING) && wears(entity, ModArmor.CHITIN)) {
            event.setCanceled(true);
        } else if (event.getSource().is(DamageTypeTags.IS_FALL) && wears(entity, ModArmor.CHITIN)) {
            event.setAmount(event.getAmount() * 0.5F);
        } else if (event.getSource().is(DamageTypeTags.IS_FIRE) && wears(entity, ModArmor.VOLCANIC)) {
            if (entity.isInLava()) {
                event.setAmount(event.getAmount() * 0.2F);
            } else {
                entity.clearFire();
                event.setCanceled(true);
            }
        }
    }
}
