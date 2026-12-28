package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Adentro del humo se ve a pocos bloques. Y en lo hondo del Carbonífero la neblina no brilla: ahí no llega el cielo. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
public final class SmokeFog {
    /** Cuánto cielo le llega a la cámara, de 0 a 1. Cambia de a poco, para que entrar y salir no sea un salto. */
    private static float sky = 1.0F;

    private static float sky(Camera camera) {
        var level = Minecraft.getInstance().level;
        var era = level == null ? null : io.github.yol17.finalera.world.Era.of(level.dimension());
        float now = era == null || !io.github.yol17.finalera.world.PaleoMap.covers(era) ? 1.0F : Math.min(1.0F, level.getBrightness(net.minecraft.world.level.LightLayer.SKY, camera.getBlockPosition()) / 5.0F);
        sky += (now - sky) * 0.04F;
        return sky;
    }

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
        } else if (event.getCamera().getFluidInCamera() == net.minecraft.world.level.material.FogType.NONE) {
            float shade = 0.10F + 0.90F * sky(event.getCamera());
            if (shade < 0.995F) {
                event.setRed(event.getRed() * shade);
                event.setGreen(event.getGreen() * shade);
                event.setBlue(event.getBlue() * shade);
            }
        }
    }

    private SmokeFog() {
    }
}
