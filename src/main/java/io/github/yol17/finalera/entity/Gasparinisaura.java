package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModTags;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Herbívoro chico y nervioso: huye, avisa si hay peligro y encuentra semillas. */
public class Gasparinisaura extends AnimatedDinosaur {
    public Gasparinisaura(EntityType<? extends Gasparinisaura> type, Level level) {
        super(type, level, 0.0621, 0.2484, "graze");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 16.0).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    public Species species() {
        return Species.GASPARINISAURA;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ModTags.GASPARINISAURA_FOOD;
    }

    @Override
    protected double fullHealth() {
        return 16.0;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.7));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 9.0F, 1.2, 1.6, this::fears));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Monster.class, 8.0F, 1.2, 1.6));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Wolf.class, 10.0F, 1.2, 1.6));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Carnotaurus.class, 14.0F, 1.3, 1.7, hunter -> !isFamily(hunter)));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new FollowGoal(1.2, 6.0F, 2.5F));
        goalSelector.addGoal(6, new PersonalSpaceGoal(2.2, 1.0));
        goalSelector.addGoal(6, new SleepGoal());
        goalSelector.addGoal(7, new GrazeGoal(ModTags.GRAZEABLE));
        goalSelector.addGoal(8, new HerdGoal(9.0));
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.6));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    /** Agacharse permite acercarse; correr lo espanta desde lejos. */
    private boolean fears(LivingEntity entity) {
        if (!(entity instanceof Player player) || player.isCreative() || player.isSpectator()
                || isOwnedBy(player) || getTrust() >= TRUST_CALM) {
            return false;
        }
        double alarm = player.isSprinting() ? 9.0 : player.isCrouching() ? 2.0 : 5.0;
        return distanceToSqr(player) < alarm * alarm;
    }

    @Override
    protected void onGrazed() {
        if (isClone() && !isBaby() && random.nextInt(3) == 0) {
            spawnAtLocation(Items.WHEAT_SEEDS);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isClone() && getTrust() >= TRUST_FOLLOW && !isSleeping() && tickCount % 60 == 0) {
            warnOfDanger();
        }
    }

    /** Avisa si hay un monstruo cerca. */
    private void warnOfDanger() {
        List<Monster> threats = level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(14.0), Mob::isAlive);
        if (!threats.isEmpty()) {
            getLookControl().setLookAt(threats.getFirst());
            act("alert");
            playSound(SoundEvents.PARROT_HURT, 1.4F, 0.7F);
            ((ServerLevel) level()).sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.3, getZ(), 1, 0, 0, 0, 1);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isSleeping() ? null : SoundEvents.PARROT_AMBIENT;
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
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.65F;
    }
}
