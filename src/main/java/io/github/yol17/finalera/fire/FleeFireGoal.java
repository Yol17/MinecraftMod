package io.github.yol17.finalera.fire;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.WildAnimal;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Correr para el otro lado cuando hay un incendio cerca. Se lo suma a cada animal al entrar al mundo, sin tocar a ninguna especie. */
public class FleeFireGoal extends Goal {
    private static final int SIGHT = 9;
    private static final double SPEED = 1.6;

    private final PathfinderMob mob;
    private Vec3 refuge;
    private int look;

    public FleeFireGoal(PathfinderMob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof PathfinderMob mob && !(mob instanceof WaterAnimal)
                && BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getNamespace().equals(FinalEra.MOD_ID)) {
            mob.goalSelector.addGoal(0, new FleeFireGoal(mob));
        }
    }

    /** La llama más cercana, o nulo. */
    private BlockPos fire() {
        return BlockPos.findClosestMatch(mob.blockPosition(), SIGHT, 4, pos -> mob.level().getBlockState(pos).is(BlockTags.FIRE)).orElse(null);
    }

    @Override
    public boolean canUse() {
        if (--look > 0) {
            return false;
        }
        look = 8 + mob.getRandom().nextInt(6);
        if (!(mob.level() instanceof ServerLevel level) || !Wildfires.isClose(level, mob.blockPosition(), SIGHT) || mob.isPassenger() || mob.getControllingPassenger() != null
                || mob instanceof TamableAnimal pet && pet.isOrderedToSit()) {
            return false;
        }
        BlockPos fire = fire();
        if (fire == null) {
            return false;
        }
        refuge = null;
        for (int i = 0; i < 4 && refuge == null; i++) {
            Vec3 spot = DefaultRandomPos.getPosAway(mob, 16, 6, Vec3.atCenterOf(fire));
            refuge = spot != null && spot.distanceToSqr(Vec3.atCenterOf(fire)) > mob.distanceToSqr(Vec3.atCenterOf(fire)) ? spot : null;
        }
        return refuge != null;
    }

    @Override
    public boolean canContinueToUse() {
        return !mob.getNavigation().isDone();
    }

    @Override
    public void start() {
        if (mob instanceof WildAnimal wild) {
            wild.setClinging(false);
            wild.setLow(false);
        }
        mob.setTarget(null);
        mob.getNavigation().moveTo(refuge.x, refuge.y, refuge.z, SPEED);
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        // Por si todavía no se alejó lo suficiente.
        look = 0;
    }
}
