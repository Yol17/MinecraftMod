package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

/** El tiburón tijera: casi siete metros y una fila de dientes en el medio de cada mandíbula. Parte los botes al medio. */
public class Edestus extends WaterHunter {
    public Edestus(EntityType<? extends Edestus> type, Level level) {
        super(type, level, 1.15, 160);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 90.0).add(Attributes.MOVEMENT_SPEED, 1.15).add(Attributes.ATTACK_DAMAGE, 11.0).add(Attributes.ARMOR, 2.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.ATTACK_KNOCKBACK, 1.0).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new RamGoal());
    }

    @Override
    protected boolean eats(WaterFauna prey) {
        return prey instanceof Dracopristis || prey instanceof Iniopteryx || prey instanceof Stethacanthus;
    }

    @Override
    protected boolean notices(LivingEntity player) {
        return distanceToSqr(player) < 324.0 && !(player.getVehicle() instanceof Boat);
    }

    /** Al que va en bote no lo persigue: primero le parte el bote. */
    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (getTarget() != null && getTarget().getVehicle() instanceof Boat) {
            setTarget(null);
        }
    }

    @Override
    public float getVoicePitch() {
        return 0.5F + random.nextFloat() * 0.1F;
    }

    @Override
    public float getPickRadius() {
        return 0.8F;
    }

    public static boolean canSpawnOffshore(EntityType<? extends WaterFauna> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return canSpawnDeep(type, level, reason, pos, random) && level.getFluidState(pos.below(7)).is(FluidTags.WATER);
    }

    /** Va contra el bote desde abajo. */
    private class RamGoal extends Goal {
        private Boat boat;
        private int ticks;

        RamGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (rest > 0 || random.nextInt(reducedTickDelay(20)) != 0) {
                return false;
            }
            boat = null;
            for (Boat near : level().getEntitiesOfClass(Boat.class, getBoundingBox().inflate(22.0, 14.0, 22.0), near -> near.getFirstPassenger() instanceof LivingEntity rider && canAttack(rider))) {
                boat = near;
            }
            return boat != null;
        }

        @Override
        public boolean canContinueToUse() {
            return boat != null && boat.isAlive() && ticks < 500 && distanceToSqr(boat) < 1200.0;
        }

        @Override
        public void start() {
            ticks = 0;
            playSound(SoundEvents.ELDER_GUARDIAN_AMBIENT, 1.5F, 0.5F);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (ticks++ % 8 == 0) {
                navigation.moveTo(boat.getX(), boat.getY() - 1.0, boat.getZ(), 1.8);
            }
            if (getBoundingBox().inflate(1.0).intersects(boat.getBoundingBox())) {
                triggerAnim("action", "attack");
                playSound(SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 1.2F, 0.7F);
                boat.ejectPassengers();
                boat.hurt(damageSources().mobAttack(Edestus.this), 100.0F);
                if (boat.isAlive()) {
                    boat.kill();
                }
                boat = null;
                // Un respiro antes de volver por el que quedó en el agua.
                rest = 100;
            }
        }
    }
}
