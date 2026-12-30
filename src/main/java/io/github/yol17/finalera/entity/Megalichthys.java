package io.github.yol17.finalera.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** El dueño del pozo hondo. Siente el chapoteo: el que cruza agachado pasa; al que corre o nada fuerte lo muerde y lo tira río abajo. */
public class Megalichthys extends WaterHunter {
    private static final double REACH = 14.0;
    private Player heard;
    private Vec3 mark = Vec3.ZERO;
    /** Cuánto hace que lo oyó por última vez, en ticks. */
    private int silence = 1000;

    public Megalichthys(EntityType<? extends Megalichthys> type, Level level) {
        super(type, level, 0.95, 140);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30.0).add(Attributes.MOVEMENT_SPEED, 0.95).add(Attributes.ATTACK_DAMAGE, 6.0).add(Attributes.ARMOR, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.6).add(Attributes.FOLLOW_RANGE, 18.0);
    }

    @Override
    protected boolean eats(WaterFauna prey) {
        return prey instanceof Elonichthys || prey instanceof Rhabdoderma && !((Rhabdoderma) prey).isSheltered();
    }

    @Override
    protected boolean notices(LivingEntity player) {
        return player == heard && silence <= 10 && distanceToSqr(player) < REACH * REACH;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        silence++;
        if (tickCount % 5 == 0) {
            Player player = level().getNearestPlayer(this, REACH);
            // Moverse sin agacharse hace ruido; quedarse quieto o ir agachado, no.
            if (player != null && player == heard && wet(player) && !player.isCrouching() && player.position().distanceToSqr(mark) > 0.04) {
                silence = 0;
            }
            heard = player;
            mark = player == null ? Vec3.ZERO : player.position();
        }
        if (getTarget() instanceof Player && silence > 60) {
            setTarget(null);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity) {
            Vec3 down = downstream();
            target.push(down.x * 1.1, 0.18, down.z * 1.1);
            target.hurtMarked = true;
        }
        return hit;
    }

    /** Hacia dónde baja el río. Si el agua corre, para ahí; si es un remanso, por el agua, hacia donde el terreno baja. */
    public Vec3 downstream() {
        BlockPos here = blockPosition();
        Vec3 flow = level().getFluidState(here).getFlow(level(), here);
        if (flow.horizontalDistanceSqr() > 1.0E-4) {
            return flow.multiply(1.0, 0.0, 1.0).normalize();
        }
        Vec3 best = Vec3.directionFromRotation(0.0F, getYRot());
        double bestScore = -1.0E9;
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * i / 8.0;
            Vec3 way = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
            int run = 0;
            while (run < 20 && level().getFluidState(BlockPos.containing(getX() + way.x * (run + 1), getY(), getZ() + way.z * (run + 1))).is(FluidTags.WATER)) {
                run++;
            }
            double score = Math.min(run, 12);
            if (run >= 3 && level() instanceof ServerLevel server) {
                var source = server.getChunkSource();
                score -= 0.25 * source.getGenerator().getBaseHeight((int) (getX() + way.x * 96.0), (int) (getZ() + way.z * 96.0), Heightmap.Types.OCEAN_FLOOR_WG, server, source.randomState());
            } else {
                score -= 1000.0;
            }
            if (score > bestScore) {
                bestScore = score;
                best = way;
            }
        }
        return best;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.7F;
    }

    @Override
    public float getPickRadius() {
        return 0.4F;
    }
}
