package io.github.yol17.finalera.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.yol17.finalera.entity.Stranded;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Dibuja al animal con su propio modelo, tirado de lado y sin que se le mueva nada. */
public class StrandedRenderer extends EntityRenderer<Stranded> {
    private final Map<Stranded.Kind, Mob> bodies = new EnumMap<>(Stranded.Kind.class);
    private Level made;

    public StrandedRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    private Mob body(Stranded.Kind kind, Level level) {
        if (made != level) {
            bodies.clear();
            made = level;
        }
        return bodies.computeIfAbsent(kind, any -> kind.type.get().create(level));
    }

    @Override
    public void render(Stranded stranded, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Stranded.Kind kind = stranded.kind();
        Mob body = body(kind, stranded.level());
        if (body == null) {
            return;
        }
        // Siempre el mismo instante: así la animación no avanza. En seco y apoyado, los peces ya se dibujan de lado.
        body.tickCount = 1;
        body.setOnGround(true);
        body.setPos(stranded.getX(), stranded.getY(), stranded.getZ());
        body.setYRot(0.0F);
        body.yRotO = 0.0F;
        body.yBodyRot = 0.0F;
        body.yBodyRotO = 0.0F;
        body.yHeadRot = 0.0F;
        body.yHeadRotO = 0.0F;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-stranded.getYRot()));
        pose.scale(kind.size, kind.size, kind.size);
        var renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(body);
        GeoBone head = null;
        if (kind == Stranded.Kind.ORTHOCONE && renderer instanceof GeoEntityRenderer<?> geo) {
            head = geo.getGeoModel().getBone("head").orElse(null);
            pose.translate(0.0, -0.12, 0.0);
            pose.mulPose(Axis.ZP.rotationDegrees(9.0F));
        }
        // El modelo es uno solo para todos: después hay que devolverle la cabeza.
        if (head != null) {
            head.setHidden(true);
        }
        renderer.render(body, 0.0F, 0.0F, pose, buffers, light);
        if (head != null) {
            head.setHidden(false);
        }
        pose.popPose();
        super.render(stranded, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(Stranded stranded) {
        return ResourceLocation.withDefaultNamespace("textures/misc/white.png");
    }
}
