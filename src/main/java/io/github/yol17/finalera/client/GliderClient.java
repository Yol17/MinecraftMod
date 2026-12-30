package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.item.GliderItem;
import io.github.yol17.finalera.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** El planeador se ve abierto solo mientras se planea. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GliderClient {
    @SubscribeEvent
    public static void onSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(ModItems.GLIDER.get(), ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "gliding"), (stack, level, holder, seed) -> {
            InteractionHand hand = holder instanceof Player player ? GliderItem.hand(player) : null;
            return hand != null && holder.getItemInHand(hand) == stack ? 1.0F : 0.0F;
        }));
    }

    /** El brazo que lo agarra va para arriba. */
    @SubscribeEvent
    public static void onExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity holder, InteractionHand hand, ItemStack stack) {
                return holder instanceof Player player && GliderItem.hand(player) == hand ? HumanoidModel.ArmPose.THROW_SPEAR : null;
            }
        }, ModItems.GLIDER.get());
    }

    @SubscribeEvent
    public static void onLayers(EntityRenderersEvent.AddLayers event) {
        for (PlayerSkin.Model skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new Wings(renderer));
            }
        }
    }

    /** Las alas abiertas, arriba de la cabeza. */
    private static class Wings extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
        Wings(PlayerRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player, float limb, float amount, float partial, float age, float yaw, float pitch) {
            InteractionHand hand = GliderItem.hand(player);
            if (hand == null || player.isInvisible()) {
                return;
            }
            pose.pushPose();
            // El modelo del jugador está cabeza abajo.
            pose.mulPose(Axis.ZP.rotationDegrees(180.0F));
            pose.translate(0.0F, 0.7F, 0.0F);
            // Un poco de punta, así de atrás se ven las alas.
            pose.mulPose(Axis.XP.rotationDegrees(-22.0F));
            pose.scale(1.4F, 1.4F, 1.4F);
            Minecraft.getInstance().getItemRenderer().renderStatic(player, player.getItemInHand(hand), ItemDisplayContext.NONE, false, pose, buffers, player.level(), light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }

    private GliderClient() {
    }
}
