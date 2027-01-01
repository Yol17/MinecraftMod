package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.registry.ModTags;
import java.util.EnumSet;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Un cazador salvaje huele la carnada, deja lo que está haciendo, va y se queda comiendo. Si lo lastiman, la suelta. Después no le interesa por un rato. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public class BaitGoal extends Goal {
    public static final double SMELL = 24.0;
    /** Lo que tarda en comerla, en ticks: el momento para acercarse. */
    public static final int MEAL = 140;
    private static final int REST = 1200;
    private static final int PATIENCE = 400;
    private final PathfinderMob hunter;
    private ItemEntity bait;
    private long next;
    private int walking;
    private int chewing;

    public BaitGoal(PathfinderMob hunter) {
        this.hunter = hunter;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof PathfinderMob mob && mob.getType().is(ModTags.TAKES_BAIT)) {
            mob.goalSelector.addGoal(0, new BaitGoal(mob));
        }
    }

    /** Está comiendo. */
    public boolean isEating() {
        return chewing > 0;
    }

    @Override
    public boolean canUse() {
        if (hunter.level().getGameTime() < next || hunter.getRandom().nextInt(reducedTickDelay(10)) != 0 || hunter.hurtTime > 0 || hunter.isVehicle()
                || hunter instanceof Dinosaur dinosaur && (dinosaur.isClone() || dinosaur.isBaby() || dinosaur.isSleeping())) {
            return false;
        }
        bait = null;
        for (ItemEntity item : hunter.level().getEntitiesOfClass(ItemEntity.class, hunter.getBoundingBox().inflate(SMELL, 8.0, SMELL),
                item -> item.getItem().is(ModItems.BAIT.get()) && reaches(item))) {
            if (bait == null || hunter.distanceToSqr(item) < hunter.distanceToSqr(bait)) {
                bait = item;
            }
        }
        return bait != null;
    }

    /** En el agua, los que están en el agua; en tierra, los que caminan, y el Pholiderpeton cuando salió. */
    private boolean reaches(ItemEntity item) {
        if (item.isInWater()) {
            return hunter.isInWater();
        }
        return item.onGround() && !hunter.isInWater() && (!(hunter instanceof WaterFauna) || hunter instanceof Pholiderpeton);
    }

    @Override
    public boolean canContinueToUse() {
        return bait != null && bait.isAlive() && hunter.hurtTime == 0 && walking < PATIENCE && chewing < MEAL;
    }

    @Override
    public void start() {
        walking = 0;
        chewing = 0;
        hunter.setTarget(null);
    }

    @Override
    public void stop() {
        next = hunter.level().getGameTime() + REST;
        chewing = 0;
        bait = null;
        hunter.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        hunter.setTarget(null);
        hunter.getLookControl().setLookAt(bait);
        double reach = hunter.getBbWidth() * 0.5 + 1.6;
        if (chewing == 0 && hunter.distanceToSqr(bait) > reach * reach) {
            if (walking++ % 10 == 0) {
                hunter.getNavigation().moveTo(bait, 1.35);
            }
            return;
        }
        hunter.getNavigation().stop();
        // Mientras la come, el que se acerca no se la lleva sin querer.
        bait.setPickUpDelay(40);
        if (hunter instanceof WildAnimal animal && chewing % 48 == 0) {
            animal.triggerAnim("action", "eat");
        }
        if (chewing++ % 12 == 5 && hunter.level() instanceof ServerLevel level) {
            hunter.playSound(SoundEvents.GENERIC_EAT, 0.7F, 0.7F);
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, bait.getItem()), bait.getX(), bait.getY() + 0.2, bait.getZ(), 4, 0.1, 0.1, 0.1, 0.04);
        }
        if (chewing >= MEAL) {
            hunter.heal(4.0F);
            bait.getItem().shrink(1);
            if (bait.getItem().isEmpty()) {
                bait.discard();
            }
        }
    }
}
