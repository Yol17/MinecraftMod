package io.github.yol17.finalera.event;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.entity.WildAnimal;
import java.util.EnumSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;

/** Ir todos para el mismo lado cuando un evento lo pide. Se lo suma a cada animal al entrar al mundo, sin tocar a ninguna especie. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public class HerdGoal extends Goal {
    private final PathfinderMob mob;
    private Herd herd;
    private int look;
    private int step;

    public HerdGoal(PathfinderMob mob) {
        this.mob = mob;
        // El salto queda libre: con él flotan.
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** Los de tierra que son salvajes. Los clones, los peces y los bichos que vuelan siguen en lo suyo. */
    public static boolean follows(PathfinderMob mob) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).getNamespace().equals(FinalEra.MOD_ID) && !(mob instanceof WaterAnimal)
                && mob.getType().getCategory() != MobCategory.AMBIENT;
    }

    private static boolean isOwned(PathfinderMob mob) {
        return mob instanceof TamableAnimal pet && pet.isTame() || mob instanceof Dinosaur dinosaur && dinosaur.isClone();
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof PathfinderMob mob && follows(mob)) {
            // Antes que cualquier otra cosa que quiera hacer.
            mob.goalSelector.addGoal(-1, new HerdGoal(mob));
        }
    }

    /** Lo que le toca ahora, o nulo. */
    static Herd of(PathfinderMob mob) {
        return isOwned(mob) ? null : EventDirector.herd(mob);
    }

    /** Mientras huyen o toman agua juntos, los cazadores no eligen a nadie. */
    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent event) {
        if (event.getNewAboutToBeSetTarget() != null && event.getEntity() instanceof PathfinderMob mob && !mob.level().isClientSide && follows(mob)) {
            Herd herd = of(mob);
            if (herd != null && herd.calm()) {
                // Nulo y no cancelado: si ya tenía a alguien en la mira, también lo suelta.
                event.setNewAboutToBeSetTarget(null);
            }
        }
    }

    @Override
    public boolean canUse() {
        if (--look > 0) {
            return false;
        }
        look = 4 + mob.getRandom().nextInt(5);
        herd = mob.isPassenger() || mob.isVehicle() ? null : of(mob);
        return herd != null;
    }

    @Override
    public boolean canContinueToUse() {
        herd = of(mob);
        return herd != null;
    }

    @Override
    public boolean isInterruptable() {
        return false;
    }

    @Override
    public void start() {
        step = 0;
        if (mob instanceof WildAnimal wild) {
            wild.setClinging(false);
            wild.setLow(false);
        }
        mob.setTarget(null);
        mob.getNavigation().stop();
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
        herd = null;
    }

    @Override
    public void tick() {
        if (herd.calm() && mob.getTarget() != null) {
            mob.setTarget(null);
        }
        if (herd.arrived().test(mob)) {
            mob.getNavigation().stop();
            mob.getLookControl().setLookAt(herd.place().x, herd.place().y, herd.place().z);
            return;
        }
        if (--step > 0 && !mob.getNavigation().isDone()) {
            return;
        }
        step = 12 + mob.getRandom().nextInt(8);
        Vec3 next = null;
        for (int i = 0; i < 3 && next == null; i++) {
            next = herd.away() ? DefaultRandomPos.getPosAway(mob, 16, 7, herd.place()) : DefaultRandomPos.getPosTowards(mob, 14, 7, herd.place(), Math.PI / 2.0);
        }
        // Ya casi llegó, o no encontró un paso intermedio: derecho.
        if (!herd.away() && (next == null || mob.distanceToSqr(herd.place()) < 100.0)) {
            next = herd.place();
        }
        if (next != null) {
            if (!mob.getNavigation().moveTo(next.x, next.y, next.z, herd.speed())) {
                // Trabado: unos pasos para cualquier lado, y de nuevo.
                Vec3 free = DefaultRandomPos.getPos(mob, 8, 5);
                if (free != null) {
                    mob.getNavigation().moveTo(free.x, free.y, free.z, herd.speed());
                }
            }
        }
    }
}
