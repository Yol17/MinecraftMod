package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.registry.ModBlockEntities;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class TimeMachineRenderer extends GeoBlockRenderer<TimeMachineBlockEntity> {
    public TimeMachineRenderer() {
        super(ModBlockEntities.TIME_MACHINE.get());
        addRenderLayer(new AutoGlowingGeoLayer<>(this) {
            @Override
            public void render(PoseStack pose, TimeMachineBlockEntity machine, BakedGeoModel model, RenderType type, MultiBufferSource buffers,
                    VertexConsumer buffer, float partialTick, int light, int overlay) {
                if (machine.isLit()) {
                    super.render(pose, machine, model, type, buffers, buffer, partialTick, light, overlay);
                }
            }
        });
    }

    /** Apagada, el centro está vacío. */
    @Override
    public void preRender(PoseStack pose, TimeMachineBlockEntity machine, BakedGeoModel model, MultiBufferSource buffers, VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int color) {
        super.preRender(pose, machine, model, buffers, buffer, isReRender, partialTick, light, overlay, color);
        model.getBone("core").ifPresent(core -> core.setHidden(!machine.isLit()));
    }

    /** Los aros salen del bloque: sin esto desaparecen al mirar para arriba. */
    @Override
    public AABB getRenderBoundingBox(TimeMachineBlockEntity machine) {
        return new AABB(machine.getBlockPos()).inflate(1.0, 0.0, 1.0).expandTowards(0.0, 2.2, 0.0);
    }
}
