package io.github.yol17.finalera.item;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModArmor;
import io.github.yol17.finalera.registry.ModFluids;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Las botas de quitina forradas con cuero del Pholiderpeton titán: con ellas se camina arriba del barro líquido, y en el agua se anda y se nada más
 * rápido. Siguen contando como quitina para el juego completo. Agachándose uno se hunde igual que siempre.
 */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public class MudBootsItem extends SetArmorItem {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/models/armor/mud_boots.png");
    /** Con qué fuerza saca a flote al que cayó adentro, en bloques por tick. */
    private static final double LIFT = 0.14;

    public MudBootsItem(Properties properties) {
        super(ModArmor.CHITIN, Type.BOOTS, properties, "chitin");
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        return with(with(super.getDefaultAttributeModifiers(stack), Attributes.WATER_MOVEMENT_EFFICIENCY, 0.66), NeoForgeMod.SWIM_SPEED, 0.5);
    }

    private static ItemAttributeModifiers with(ItemAttributeModifiers base, Holder<Attribute> attribute, double amount) {
        return base.withModifierAdded(attribute, new AttributeModifier(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "mud_boots"), amount, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.FEET);
    }

    @Override
    public ResourceLocation getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, ArmorMaterial.Layer layer, boolean innerModel) {
        return TEXTURE;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.mud_boots").withStyle(ChatFormatting.GOLD));
        super.appendHoverText(stack, context, lines, flag);
    }

    /** Las tiene puestas y no quiere bajar. */
    public static boolean floats(Entity entity) {
        return entity instanceof LivingEntity living && living.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof MudBootsItem && !living.isShiftKeyDown() && !living.isPassenger();
    }

    /** Si cayó adentro del barro, lo saca a flote. Corre en los dos lados, porque el jugador se mueve en el suyo. */
    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (!player.isSpectator() && !player.getAbilities().flying && player.isInFluidType(ModFluids.MUD_TYPE.get()) && floats(player)) {
            player.setDeltaMovement(player.getDeltaMovement().x, Math.max(player.getDeltaMovement().y, LIFT), player.getDeltaMovement().z);
            player.resetFallDistance();
        }
    }
}
