package io.github.yol17.finalera.item;

import io.github.yol17.finalera.FinalEra;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Capa de helecho: caminando con ella, los animales reaccionan como si uno fuera agachado. Corriendo no sirve. Casi no protege, y se quema fácil. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public class FernCapeItem extends ArmorItem {
    public FernCapeItem(Holder<ArmorMaterial> material, Properties properties) {
        super(material, Type.CHESTPLATE, properties);
    }

    /** La lleva puesta y no está corriendo. */
    public static boolean hides(Entity entity) {
        return entity instanceof LivingEntity living && !living.isSprinting() && living.getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof FernCapeItem;
    }

    /** Los que buscan presa o se escapan lo ven desde más cerca; agachado, desde más cerca todavía. */
    @SubscribeEvent
    public static void onSeen(LivingEvent.LivingVisibilityEvent event) {
        if (hides(event.getEntity())) {
            event.modifyVisibility(event.getEntity().isCrouching() ? 0.35 : 0.6);
        }
    }

    @SubscribeEvent
    public static void onBurn(LivingIncomingDamageEvent event) {
        if (event.getSource().is(DamageTypeTags.IS_FIRE) && event.getEntity().getItemBySlot(EquipmentSlot.CHEST).getItem() instanceof FernCapeItem) {
            event.setAmount(event.getAmount() * 1.5F);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.fern_cape").withStyle(ChatFormatting.GOLD));
    }
}
