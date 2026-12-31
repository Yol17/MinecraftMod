package io.github.yol17.finalera.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.item.FieldNotebookItem;
import io.github.yol17.finalera.notebook.TitanLore;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModEffects;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanMeganeura;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Lo que se ve en pantalla en las peleas: el barro en los ojos, la soga del gancho, y el cuaderno cuando tiene algo nuevo. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
public final class TitanScreenEffects {
    private static final ResourceLocation MUD = ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/gui/mud_eyes.png");
    private static final ResourceLocation ROPE = ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "textures/entity/rope.png");
    /** Dónde estaba cada punta en el tick anterior, para que no salte. */
    private static final Map<AbstractClientPlayer, Vec3[]> TIPS = new WeakHashMap<>();
    private static boolean riding;

    @EventBusSubscriber(modid = FinalEra.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static final class Layers {
        @SubscribeEvent
        public static void onLayers(RegisterGuiLayersEvent event) {
            event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "mud_eyes"), (graphics, delta) -> {
                Minecraft mc = Minecraft.getInstance();
                MobEffectInstance mud = mc.player == null ? null : mc.player.getEffect(ModEffects.MUD_EYES);
                if (mud == null) {
                    return;
                }
                float left = mud.getDuration() - delta.getGameTimeDeltaPartialTick(false);
                // Se va escurriendo.
                float strength = Mth.clamp(left / 25.0F, 0.0F, 1.0F);
                int slide = (int) ((1.0F - strength) * graphics.guiHeight() * 0.25F);
                RenderSystem.enableBlend();
                graphics.setColor(1.0F, 1.0F, 1.0F, strength);
                graphics.blit(MUD, 0, slide, 0, 0.0F, 0.0F, graphics.guiWidth(), graphics.guiHeight(), graphics.guiWidth(), graphics.guiHeight());
                graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.disableBlend();
            });
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            FieldNotebookItem.glows = false;
            return;
        }
        FieldNotebookItem.glows = TitanLore.of(mc.player).glows();
        // El juego avisa cómo bajarse apenas uno se sube: en la pelea, nada de carteles.
        boolean now = mc.player.getVehicle() instanceof Titan;
        if (now && !riding) {
            mc.gui.setOverlayMessage(Component.empty(), false);
        }
        riding = now;
        for (AbstractClientPlayer player : mc.level.players()) {
            Vec3 tip = player.getData(ModAttachments.ROPE).orElse(null);
            if (tip == null) {
                TIPS.remove(player);
            } else {
                Vec3[] last = TIPS.get(player);
                TIPS.put(player, new Vec3[] {last == null ? player.getEyePosition() : last[1], tip});
            }
        }
    }

    /** Arriba de la Meganeura, el corcoveo sacude la vista. Respeta la opción del juego que baja los efectos de pantalla. */
    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !(mc.player.getVehicle() instanceof TitanMeganeura titan)) {
            return;
        }
        float partial = (float) event.getPartialTick();
        float shake = titan.shaking(partial) * mc.options.screenEffectScale().get().floatValue();
        float time = titan.stateTime(partial);
        event.setRoll(event.getRoll() + Mth.sin(time * 1.1F) * 14.0F * shake);
        event.setPitch(event.getPitch() + Mth.sin(time * 1.7F) * 5.0F * shake);
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || TIPS.isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 camera = event.getCamera().getPosition();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        RenderType type = RenderType.entityCutoutNoCull(ROPE);
        VertexConsumer buffer = buffers.getBuffer(type);
        pose.pushPose();
        pose.translate(-camera.x, -camera.y, -camera.z);
        TIPS.forEach((player, tips) -> {
            Vec3 to = tips[0].lerp(tips[1], partial);
            Vec3 look = player.getViewVector(partial);
            boolean own = player == mc.player && mc.options.getCameraType().isFirstPerson();
            Vec3 side = new Vec3(-look.z, 0.0, look.x).normalize();
            Vec3 from = own ? player.getEyePosition(partial).add(look.scale(0.7)).add(side.scale(0.35)).add(0.0, -0.35, 0.0)
                    : player.getPosition(partial).add(0.0, 1.2, 0.0).add(side.scale(0.35));
            strand(pose.last(), buffer, from, to, camera);
        });
        pose.popPose();
        buffers.endBatch(type);
    }

    /** Una cinta que siempre mira a la cámara, con la trenza repetida a lo largo. */
    private static void strand(PoseStack.Pose pose, VertexConsumer buffer, Vec3 from, Vec3 to, Vec3 camera) {
        Vec3 way = to.subtract(from);
        double length = way.length();
        if (length < 0.05) {
            return;
        }
        int pieces = Mth.clamp((int) (length * 2.0), 1, 90);
        Vec3 before = from;
        for (int i = 1; i <= pieces; i++) {
            double t = (double) i / pieces;
            // Un poco de comba.
            Vec3 next = from.add(way.scale(t)).add(0.0, -Math.sin(t * Math.PI) * length * 0.015, 0.0);
            Vec3 across = way.cross(next.subtract(camera));
            across = across.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : across.normalize();
            across = across.scale(0.024);
            float v = (float) (length / pieces * 2.0);
            vertex(pose, buffer, before.subtract(across), 0.0F, 0.0F);
            vertex(pose, buffer, before.add(across), 1.0F, 0.0F);
            vertex(pose, buffer, next.add(across), 1.0F, v);
            vertex(pose, buffer, next.subtract(across), 0.0F, v);
            before = next;
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer buffer, Vec3 at, float u, float v) {
        buffer.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    private TitanScreenEffects() {
    }
}
