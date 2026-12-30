package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Pez pulmonado: sube a tragar aire, descansa metido en el barro del fondo y, si queda en seco, se entierra y espera el agua. */
public class Gnathorhiza extends WaterFauna implements AirBreather {
    private static final EntityDataAccessor<Boolean> BURIED = SynchedEntityData.defineId(Gnathorhiza.class, EntityDataSerializers.BOOLEAN);
    private int gulp;
    private int nextRest;
    private int dry;

    public Gnathorhiza(EntityType<? extends Gnathorhiza> type, Level level) {
        super(type, level, 0.55);
        gulp = 300 + random.nextInt(900);
        nextRest = 400 + random.nextInt(1200);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 8.0).add(Attributes.MOVEMENT_SPEED, 0.55);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BURIED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new BreatheGoal<>(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, WaterHunter.class, 6.0F, 1.3, 1.7, hunter -> !isBuried()));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 3.0F, 1.2, 1.5, player -> !isBuried() && WildAnimal.scary(player)));
        goalSelector.addGoal(4, new RestGoal());
        goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 30));
    }

    /** Barro o tierra blanda, donde se puede meter. */
    public static boolean soft(BlockState state) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.MUD) || state.is(Blocks.CLAY) || state.is(Blocks.SAND) || state.is(Blocks.GRAVEL);
    }

    public boolean isBuried() {
        return entityData.get(BURIED);
    }

    private void bury(boolean in) {
        if (in != isBuried()) {
            entityData.set(BURIED, in);
            playSound(net.minecraft.sounds.SoundEvents.MUD_STEP, 0.6F, 0.8F);
        }
    }

    /** Para las pruebas. */
    public void breathless() {
        gulp = 0;
    }

    @Override
    public String pose() {
        return isBuried() ? "hide" : null;
    }

    @Override
    public boolean needsAir() {
        return tickCount > gulp && !isBuried();
    }

    @Override
    public void breathed() {
        gulp = tickCount + 900 + random.nextInt(900);
    }

    /** Tiene pulmones: en seco no se ahoga. */
    @Override
    protected void handleAirSupply(int airSupply) {
    }

    @Override
    public boolean flopsAshore() {
        return false;
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isBuried() && !isInWater();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            return;
        }
        if (isBuried() && !isInWater() && (hurtTime > 0 || !soft(getBlockStateOn()))) {
            bury(false);
            dry = 0;
        } else if (isInWater() && dry > 0) {
            // Volvió el agua: sale del barro.
            dry = 0;
            bury(false);
        }
    }

    /** En seco: si pisa algo blando se entierra; si no, se arrastra a los coletazos hacia el agua. */
    @Override
    protected void stranded() {
        dry++;
        if (isBuried()) {
            setDeltaMovement(0.0, getDeltaMovement().y, 0.0);
            return;
        }
        if (soft(getBlockStateOn()) && hurtTime == 0) {
            if (dry > 40) {
                bury(true);
            }
            return;
        }
        if (dry % 12 == 0) {
            BlockPos water = WildAnimal.water(level(), blockPosition(), 8);
            Vec3 way = water == null ? Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F) : Vec3.atCenterOf(water).subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
            setDeltaMovement(way.x * 0.16, 0.16, way.z * 0.16);
            setYRot((float) (Math.atan2(way.z, way.x) * 180.0 / Math.PI) - 90.0F);
            hasImpulse = true;
        }
    }

    /** Descansa un rato metido en el barro del fondo. */
    private class RestGoal extends Goal {
        private int left;
        private int sinking;

        RestGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return tickCount >= nextRest && isInWater() && !needsAir();
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && sinking < 200 && isInWater() && hurtTime == 0
                    && level().getNearestPlayer(getX(), getY(), getZ(), 1.5, entity -> entity instanceof LivingEntity living && WildAnimal.scary(living)) == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            left = 300 + random.nextInt(600);
            sinking = 0;
            navigation.stop();
        }

        @Override
        public void tick() {
            if (onGround() && soft(getBlockStateOn())) {
                left--;
                setDeltaMovement(0.0, -0.02, 0.0);
                bury(true);
            } else {
                sinking += onGround() ? 200 : 1;
                setDeltaMovement(getDeltaMovement().x * 0.8, -0.06, getDeltaMovement().z * 0.8);
            }
        }

        @Override
        public void stop() {
            bury(false);
            nextRest = tickCount + 600 + random.nextInt(1200);
            if (isInWater()) {
                setDeltaMovement(getDeltaMovement().add(0.0, 0.12, 0.0));
            }
        }
    }
}
