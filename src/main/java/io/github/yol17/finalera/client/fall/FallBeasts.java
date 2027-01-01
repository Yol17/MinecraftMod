package io.github.yol17.finalera.client.fall;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.AnimatedDinosaur;
import io.github.yol17.finalera.entity.Carnotaurus;
import io.github.yol17.finalera.entity.Wildlife;
import io.github.yol17.finalera.registry.ModEntities;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;

/** Los animales que se ven por los vidrios: con su modelo y su animación de verdad, dibujados aparte sobre un fondo vacío. */
final class FallBeasts {
    /** El alto del cuadro en bloques, cuánto avanza por tick, hacia dónde mira y dónde se lo pone en el paisaje. */
    enum Kind {
        CARNOTAURUS(6.2F, 0.16, 66.0F, 0.6F, -4.3F, 9.0F, 9.0F),
        PATAGOTITAN(17.0F, 0.055, 112.0F, -2.0F, -7.6F, 28.0F, 27.0F),
        MEGANEURA(2.6F, 0.12, 40.0F, -2.3F, -1.2F, 6.5F, 9.0F),
        ARTHROPLEURA(3.2F, 0.06, 70.0F, -1.5F, -3.9F, 9.0F, 6.5F);

        final float frame;
        final double pace;
        final float yaw;
        final float x;
        final float y;
        final float far;
        final float tall;

        Kind(float frame, double pace, float yaw, float x, float y, float far, float tall) {
            this.frame = frame;
            this.pace = pace;
            this.yaw = yaw;
            this.x = x;
            this.y = y;
            this.far = far;
            this.tall = tall;
        }

        /** Para qué lado camina en la imagen. */
        float heading() {
            return yaw < 90.0F ? -1.0F : 1.0F;
        }
    }

    static final float RATIO = 1.75F;
    private final TextureTarget target = new TextureTarget(896, 512, true, Minecraft.ON_OSX);
    private final Mob[] cast = new Mob[Kind.values().length];
    private double lastTick = -1.0;

    FallBeasts() {
        target.setFilterMode(0x2601);
    }

    int texture() {
        return target.getColorTextureId();
    }

    /** Lo dibuja como está en ese momento. Falso si no se pudo. */
    boolean draw(int which, double clock) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return false;
        }
        Kind kind = Kind.values()[which];
        Mob mob = cast[which];
        if (mob == null || mob.level() != mc.level) {
            EntityType<? extends Mob> type = switch (kind) {
                case CARNOTAURUS -> ModEntities.CARNOTAURUS.get();
                case PATAGOTITAN -> ModEntities.PATAGOTITAN.get();
                case MEGANEURA -> ModEntities.MEGANEURA.get();
                case ARTHROPLEURA -> ModEntities.ARTHROPLEURA.get();
            };
            mob = cast[which] = type.create(mc.level);
            if (mob == null) {
                return false;
            }
            mob.setSilent(true);
            mob.setNoAi(true);
            mob.setOnGround(kind != Kind.MEGANEURA);
            for (int i = 0; i < 30; i++) {
                step(mob, kind);
            }
        }
        double tick = clock * 20.0;
        while (lastTick < 0.0 || Math.floor(lastTick) < Math.floor(tick)) {
            step(mob, kind);
            lastTick = lastTick < 0.0 ? tick : lastTick + 1.0;
        }
        target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
        target.clear(Minecraft.ON_OSX);
        target.bindWrite(true);
        float high = kind.frame;
        float wide = high * RATIO;
        RenderSystem.backupProjectionMatrix();
        RenderSystem.setProjectionMatrix(new Matrix4f().setOrtho(-wide / 2.0F, wide / 2.0F, -high * 0.06F, high * 0.94F, -60.0F, 60.0F), VertexSorting.ORTHOGRAPHIC_Z);
        Matrix4fStack view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        view.identity();
        RenderSystem.applyModelViewMatrix();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.depthFunc(0x0203);
        RenderSystem.enableCull();
        Lighting.setupForEntityInInventory();
        try {
            PoseStack pose = new PoseStack();
            // Apenas desde abajo: se lo ve más grande.
            pose.mulPose(Axis.XP.rotationDegrees(-4.0F));
            EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
            dispatcher.setRenderShadow(false);
            dispatcher.overrideCameraOrientation(new org.joml.Quaternionf());
            MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
            dispatcher.render(mob, 0.0, 0.0, 0.0, 0.0F, (float) (tick - Math.floor(tick)), pose, buffers, LightTexture.FULL_BRIGHT);
            buffers.endBatch();
            dispatcher.setRenderShadow(true);
            return true;
        } catch (RuntimeException broken) {
            FinalEra.LOGGER.error("No se pudo dibujar el animal de la caída", broken);
            return false;
        } finally {
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.restoreProjectionMatrix();
            Lighting.setupFor3DItems();
        }
    }

    private static void step(Mob mob, Kind kind) {
        mob.tickCount++;
        // Camina en el lugar: se le cuenta que viene de más atrás.
        mob.setPos(0.0, 0.0, 0.0);
        mob.xo = -kind.pace;
        mob.yo = mob.zo = 0.0;
        mob.setYRot(kind.yaw);
        mob.yRotO = mob.yBodyRot = mob.yBodyRotO = mob.yHeadRot = mob.yHeadRotO = kind.yaw;
        if (mob instanceof Carnotaurus hunter) {
            hunter.parade(kind.pace);
        } else if (mob instanceof AnimatedDinosaur dinosaur) {
            dinosaur.motion().tick(false);
        } else if (mob instanceof Wildlife animal) {
            animal.motion().tick(false);
        }
        // Al dibujar no tiene que correrse del medio.
        mob.xo = mob.xOld = mob.yOld = mob.zOld = 0.0;
    }

    void close() {
        target.destroyBuffers();
    }
}
