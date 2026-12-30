package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.item.GliderItem;
import io.github.yol17.finalera.registry.ModItems;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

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

    private GliderClient() {
    }
}
