package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Adentro del humo se ve a pocos bloques. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
public final class SmokeFog {
    private static boolean covers(Camera camera) {
        return Minecraft.getInstance().level != null && Minecraft.getInstance().level.getBlockState(camera.getBlockPosition()).is(ModBlocks.COAL_SMOKE.get());
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (covers(event.getCamera())) {
            event.setNearPlaneDistance(0.0F);
            event.setFarPlaneDistance(6.0F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onColor(ViewportEvent.ComputeFogColor event) {
        if (covers(event.getCamera())) {
            event.setRed(0.12F);
            event.setGreen(0.105F);
            event.setBlue(0.10F);
        }
    }

    private SmokeFog() {
    }
}
