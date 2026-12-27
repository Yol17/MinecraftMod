package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModTags;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Cazador chico con plumas. Persigue presas diminutas y, ya domesticado, le trae a su dueño lo que haya tirado cerca. */
public class Buitreraptor extends AnimatedDinosaur {
    public Buitreraptor(EntityType<? extends Buitreraptor> type, Level level) {
        super(type, level, 0.0811, 0.2979, "attack");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12.0).add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 3.0).add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    public Species species() {
        return Species.BUITRERAPTOR;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ModTags.BUITRERAPTOR_FOOD;
    }

    @Override
    protected double fullHealth() {
        return 12.0;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 8.0F, 1.2, 1.5, this::fears));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Carnotaurus.class, 14.0F, 1.3, 1.6, hunter -> !isFamily(hunter)));
        goalSelector.addGoal(3, new LeapAtTargetGoal(this, 0.35F));
        goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new FetchGoal());
        goalSelector.addGoal(7, new FollowGoal(1.2, 6.0F, 2.5F));
        goalSelector.addGoal(8, new PersonalSpaceGoal(2.0, 1.0));
        goalSelector.addGoal(8, new SleepGoal());
        goalSelector.addGoal(9, new HerdGoal(12.0));
        goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Animal.class, 20, true, false, this::isPrey));
    }

    private boolean fears(LivingEntity entity) {
        return entity instanceof Player player && !player.isCreative() && !player.isSpectator() && !isOwnedBy(player)
                && getTrust() < TRUST_CALM && getTarget() != player && distanceToSqr(player) < (player.isCrouching() ? 4.0 : 36.0);
    }

    private boolean isPrey(LivingEntity target) {
        return getFood() < 50 && !isBaby() && !isOrderedToSit() && target.getBbWidth() < 0.5F && !(target instanceof Buitreraptor) && !isFamily(target);
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        setFood(getFood() + 50);
        return super.killedEntity(level, victim);
    }

    /** Lo que lleva en la boca. */
    public ItemStack carried() {
        return getItemBySlot(EquipmentSlot.MAINHAND);
    }

    private void carry(ItemStack stack) {
        setItemSlot(EquipmentSlot.MAINHAND, stack);
        setGuaranteedDrop(EquipmentSlot.MAINHAND);
    }

    /** Busca objetos tirados y se los lleva a su dueño. */
    private class FetchGoal extends Goal {
        private static final double RANGE = 12.0;
        private ItemEntity goal;

        FetchGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean valid(ItemEntity item, LivingEntity owner) {
            return item.isAlive() && !item.hasPickUpDelay() && item.distanceToSqr(owner) > 9.0;
        }

        @Override
        public boolean canUse() {
            LivingEntity owner = getOwner();
            if (!isClone() || isBaby() || isOrderedToSit() || getTrust() < TRUST_FOLLOW || owner == null || distanceToSqr(owner) > 24.0 * 24.0) {
                return false;
            }
            if (!carried().isEmpty()) {
                return true;
            }
            if (random.nextInt(reducedTickDelay(20)) != 0) {
                return false;
            }
            goal = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(RANGE, 4.0, RANGE), item -> valid(item, owner)).stream()
                    .min(Comparator.comparingDouble(Buitreraptor.this::distanceToSqr)).orElse(null);
            return goal != null;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity owner = getOwner();
            return owner != null && !isOrderedToSit() && (!carried().isEmpty() || goal != null && valid(goal, owner));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity owner = getOwner();
            if (owner == null) {
                return;
            }
            if (carried().isEmpty()) {
                getLookControl().setLookAt(goal);
                if (distanceToSqr(goal) < 2.6) {
                    carry(goal.getItem().copy());
                    goal.discard();
                    playSound(SoundEvents.ITEM_PICKUP, 0.4F, 1.2F);
                } else if (tickCount % 10 == 0 || navigation.isDone()) {
                    navigation.moveTo(goal, 1.3);
                }
                return;
            }
            getLookControl().setLookAt(owner);
            if (distanceToSqr(owner) < 7.0) {
                ItemStack stack = carried().copy();
                setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                playSound(SoundEvents.ITEM_PICKUP, 0.4F, 0.9F);
                if (!(owner instanceof Player player) || !player.getInventory().add(stack)) {
                    spawnAtLocation(stack);
                }
            } else if (tickCount % 10 == 0 || navigation.isDone()) {
                navigation.moveTo(owner, 1.3);
            }
        }

        @Override
        public void stop() {
            goal = null;
            navigation.stop();
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isSleeping() ? null : SoundEvents.CHICKEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }

    @Override
    protected void playWarningSound() {
        act("alert");
        playSound(SoundEvents.PARROT_HURT, 1.0F, 0.6F);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.6F;
    }
}
