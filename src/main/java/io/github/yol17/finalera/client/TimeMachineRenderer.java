package io.github.yol17.finalera.client;

import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.registry.ModBlockEntities;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class TimeMachineRenderer extends GeoBlockRenderer<TimeMachineBlockEntity> {
    public TimeMachineRenderer() {
        super(ModBlockEntities.TIME_MACHINE.get());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** Los aros salen del bloque: sin esto desaparecen al mirar para arriba. */
    @Override
    public AABB getRenderBoundingBox(TimeMachineBlockEntity machine) {
        return new AABB(machine.getBlockPos()).inflate(1.0, 0.0, 1.0).expandTowards(0.0, 2.2, 0.0);
    }
}
