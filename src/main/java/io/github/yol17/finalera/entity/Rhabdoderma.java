package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Celacanto chico y solitario. Pasa el día quieto en un hueco entre las piedras del fondo, medio cabeza abajo. */
public class Rhabdoderma extends WaterFauna {
    private static final EntityDataAccessor<Boolean> SHELTERED = SynchedEntityData.defineId(Rhabdoderma.class, EntityDataSerializers.BOOLEAN);
    private int nextRest;

    public Rhabdoderma(EntityType<? extends Rhabdoderma> type, Level level) {
        super(type, level, 0.5);
        nextRest = 100 + random.nextInt(300);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.5);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(SHELTERED, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new PanicGoal(this, 2.0));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, WaterHunter.class, 6.0F, 1.4, 1.9, hunter -> !isSheltered()));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Rhabdoderma.class, 4.0F, 1.0, 1.2, other -> !isSheltered()));
        goalSelector.addGoal(4, new ShelterGoal());
        goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 40));
    }

    public boolean isSheltered() {
        return entityData.get(SHELTERED);
    }

    /** Las ganas de esconderse, para no esperar. */
    public void shy() {
        nextRest = 0;
    }

    @Override
    public String pose() {
        return isSheltered() ? "hide" : null;
    }

    /** Agua del fondo con piedra al menos en dos costados. */
    public static boolean nook(net.minecraft.world.level.LevelReader level, BlockPos pos) {
        if (!level.getFluidState(pos).is(FluidTags.WATER) || !level.getBlockState(pos.below()).isSolid()) {
            return false;
        }
        int walls = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            walls += level.getBlockState(pos.relative(side)).isSolid() ? 1 : 0;
        }
        return walls == 2 || walls == 3;
    }

    private class ShelterGoal extends Goal {
        private BlockPos spot;
        private int left;
        private int ticks;

        ShelterGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (tickCount < nextRest || !isInWater() || random.nextInt(reducedTickDelay(20)) != 0) {
                return false;
            }
            spot = BlockPos.findClosestMatch(blockPosition(), 10, 5, pos -> nook(level(), pos) && level().getEntitiesOfClass(Rhabdoderma.class, new net.minecraft.world.phys.AABB(pos), other -> other != Rhabdoderma.this).isEmpty()).map(BlockPos::immutable).orElse(null);
            if (spot == null) {
                nextRest = tickCount + 200;
            }
            return spot != null;
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && ticks < 400 && isInWater() && hurtTime == 0 && nook(level(), spot)
                    && level().getNearestPlayer(getX(), getY(), getZ(), 1.6, entity -> entity instanceof Player player && WildAnimal.scary(player)) == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            left = 600 + random.nextInt(1200);
            ticks = 0;
        }

        @Override
        public void tick() {
            double x = spot.getX() + 0.5 - getX();
            double y = spot.getY() + 0.25 - getY();
            double z = spot.getZ() + 0.5 - getZ();
            if (x * x + y * y + z * z > 1.2 && !isSheltered()) {
                if (ticks++ % 10 == 0) {
                    navigation.moveTo(spot.getX() + 0.5, spot.getY() + 0.25, spot.getZ() + 0.5, 1.1);
                }
                return;
            }
            navigation.stop();
            entityData.set(SHELTERED, true);
            left--;
            setDeltaMovement(x * 0.08, y * 0.08, z * 0.08);
        }

        @Override
        public void stop() {
            entityData.set(SHELTERED, false);
            nextRest = tickCount + 300 + random.nextInt(600);
        }
    }
}
