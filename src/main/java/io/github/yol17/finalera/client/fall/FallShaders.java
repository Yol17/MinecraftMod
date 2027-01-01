package io.github.yol17.finalera.client.fall;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.yol17.finalera.FinalEra;
import java.io.IOException;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** Los shaders de la caída. Las fichas .json las escribe tools/caida.py. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
final class FallShaders {
    static ShaderInstance well;
    static ShaderInstance glass;
    static ShaderInstance mark;
    static ShaderInstance dust;
    static ShaderInstance bolt;
    static ShaderInstance blur;
    static ShaderInstance lens;

    @SubscribeEvent
    public static void onRegister(RegisterShadersEvent event) throws IOException {
        event.registerShader(load(event, "fall_well", DefaultVertexFormat.POSITION), shader -> well = shader);
        event.registerShader(load(event, "fall_glass", DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), shader -> glass = shader);
        event.registerShader(load(event, "fall_mark", DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), shader -> mark = shader);
        event.registerShader(load(event, "fall_dust", DefaultVertexFormat.POSITION_TEX_COLOR), shader -> dust = shader);
        event.registerShader(load(event, "fall_bolt", DefaultVertexFormat.POSITION_TEX), shader -> bolt = shader);
        event.registerShader(load(event, "fall_blur", DefaultVertexFormat.POSITION), shader -> blur = shader);
        event.registerShader(load(event, "fall_lens", DefaultVertexFormat.POSITION), shader -> lens = shader);
    }

    private static ShaderInstance load(RegisterShadersEvent event, String name, VertexFormat format) throws IOException {
        return new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, name), format);
    }

    private FallShaders() {
    }
}
