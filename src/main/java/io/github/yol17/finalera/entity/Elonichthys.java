package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import java.util.List;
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
import net.minecraft.world.phys.Vec3;

/** Pez de cardumen: van todos detrás del mismo, y si uno se asusta se abren y se vuelven a juntar. */
public class Elonichthys extends WaterFauna {
    public Elonichthys(EntityType<? extends Elonichthys> type, Level level) {
        super(type, level, 0.75);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 3.0).add(Attributes.MOVEMENT_SPEED, 0.75);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, WaterHunter.class, 6.0F, 1.4, 1.8));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 3.0F, 1.3, 1.6, WildAnimal::scary));
        goalSelector.addGoal(4, new SchoolGoal());
        goalSelector.addGoal(5, new RandomSwimmingGoal(this, 1.0, 15));
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 8;
    }

    /** Adelante va el de menor número; cada uno tiene su lugar en el grupo. */
    private class SchoolGoal extends Goal {
        private Elonichthys leader;

        SchoolGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        private Vec3 seat() {
            double angle = getId() * 2.4;
            double away = 0.6 + getId() % 3 * 0.35;
            return leader.position().add(Math.cos(angle) * away, (getId() % 5 - 2) * 0.12, Math.sin(angle) * away);
        }

        @Override
        public boolean canUse() {
            if (random.nextInt(reducedTickDelay(6)) != 0) {
                return false;
            }
            leader = Elonichthys.this;
            List<Elonichthys> near = level().getEntitiesOfClass(Elonichthys.class, getBoundingBox().inflate(9.0, 4.0, 9.0), Mob::isInWater);
            for (Elonichthys other : near) {
                if (other.getId() < leader.getId()) {
                    leader = other;
                }
            }
            return leader != Elonichthys.this && distanceToSqr(seat()) > 1.5;
        }

        @Override
        public boolean canContinueToUse() {
            return leader.isAlive() && isInWater() && distanceToSqr(leader) < 200.0 && distanceToSqr(seat()) > 0.4;
        }

        @Override
        public void tick() {
            Vec3 to = seat();
            if (tickCount % 5 == 0 || navigation.isDone()) {
                navigation.moveTo(to.x, to.y, to.z, distanceToSqr(to) > 9.0 ? 1.6 : 1.15);
            }
        }
    }
}
