package io.github.yol17.finalera.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

/**
 * Nado de los animales chicos. El del delfín solo avanza hacia donde apunta el hocico, y un pez que gira despacio
 * se queda dando vueltas alrededor del lugar al que quiere llegar. Este frena para doblar, y sube o baja sin tener que
 * ponerse de punta.
 */
public class SwimControl extends MoveControl {
    private static final float TURN = 14.0F;

    public SwimControl(Mob mob) {
        super(mob);
    }

    @Override
    public void tick() {
        mob.setSpeed(0.0F);
        mob.setZza(0.0F);
        mob.setYya(0.0F);
        if (operation != Operation.MOVE_TO || mob.getNavigation().isDone() || !mob.isInWater()) {
            return;
        }
        double x = wantedX - mob.getX();
        double y = wantedY - mob.getY();
        double z = wantedZ - mob.getZ();
        double flat = Math.sqrt(x * x + z * z);
        double distance = Math.sqrt(flat * flat + y * y);
        if (distance < 0.1) {
            return;
        }
        double push = speedModifier * mob.getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.02;
        double ahead = 0.0;
        // Casi arriba o casi abajo del lugar, el rumbo no dice nada: no se lo persigue.
        if (flat > 0.3) {
            float course = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F;
            mob.setYRot(rotlerp(mob.getYRot(), course, TURN));
            mob.yBodyRot = mob.getYRot();
            mob.yHeadRot = mob.getYRot();
            float off = Math.abs(Mth.wrapDegrees(course - mob.getYRot()));
            ahead = push * Mth.clamp(1.0 - off / 60.0, 0.05, 1.0) * Math.min(1.0, flat);
        }
        Vec3 nose = Vec3.directionFromRotation(0.0F, mob.getYRot()).scale(ahead);
        mob.setDeltaMovement(mob.getDeltaMovement().add(nose.x, push * 0.8 * y / distance, nose.z));
    }
}
