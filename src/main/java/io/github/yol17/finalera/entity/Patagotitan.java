package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Titanosaurio: enorme y tranquilo. Ignora casi todo, se abre paso entre las hojas y pisa a quien lo ataca. */
public class Patagotitan extends AnimatedDinosaur {
    public Patagotitan(EntityType<? extends Patagotitan> type, Level level) {
        super(type, level, 0.0456, 0.1065, "graze", "attack");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 240.0).add(Attributes.MOVEMENT_SPEED, 0.18)
                .add(Attributes.ATTACK_DAMAGE, 16.0).add(Attributes.ATTACK_KNOCKBACK, 2.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.STEP_HEIGHT, 2.1).add(Attributes.FOLLOW_RANGE, 20.0);
    }

    @Override
    public Species species() {
        return Species.PATAGOTITAN;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ModTags.PATAGOTITAN_FOOD;
    }

    @Override
    protected double fullHealth() {
        return 240.0;
    }

    @Override
    protected boolean isMountSpecies() {
        return true;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new FollowGoal(1.2, 16.0F, 9.0F));
        goalSelector.addGoal(6, new PersonalSpaceGoal(13.0, 1.0));
        goalSelector.addGoal(6, new SleepGoal());
        goalSelector.addGoal(7, new GrazeGoal(ModTags.GRAZEABLE));
        goalSelector.addGoal(8, new HerdGoal(26.0));
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 14.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && horizontalCollision && tickCount % 5 == 0 && level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            clearLeaves();
        }
    }

    /** Un animal así no se frena por una rama. */
    public void clearLeaves() {
        AABB reach = getBoundingBox().inflate(0.6, 0.2, 0.6);
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(reach.minX, reach.minY, reach.minZ), BlockPos.containing(reach.maxX, reach.maxY, reach.maxZ))) {
            if (level().getBlockState(pos).is(BlockTags.LEAVES)) {
                level().destroyBlock(pos, false, this);
            }
        }
    }

    @Override
    protected AABB getAttackBoundingBox() {
        return super.getAttackBoundingBox().inflate(1.5, 0.0, 1.5);
    }

    /** El cuello y la cola salen mucho de la caja de choque: sin esto desaparecería al mirarlo de costado. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(10.0 * getAgeScale());
    }

    /** Baja al jinete hasta el suelo, en vez de soltarlo desde el lomo. */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        double gap = getBbWidth() / 2.0 + 0.8;
        for (int i = 0; i < 8; i++) {
            Vec3 side = Vec3.directionFromRotation(0.0F, getYRot() + 90.0F + i * 45.0F).scale(gap * 1.4);
            for (double dy = 0.0; dy <= 2.0; dy += 1.0) {
                Vec3 spot = position().add(side.x, dy, side.z);
                if (level().noCollision(passenger, passenger.getDimensions(passenger.getPose()).makeBoundingBox(spot))) {
                    return spot;
                }
            }
        }
        return super.getDismountLocationForPassenger(passenger);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // Un golpe sordo y tierra que cruje: el paso del devastador trae ruido de cadenas.
        playSound(SoundEvents.WARDEN_STEP, isBaby() ? 0.3F : 1.4F, isBaby() ? 1.1F : 0.6F);
        playSound(SoundEvents.ROOTED_DIRT_STEP, isBaby() ? 0.2F : 0.8F, 0.5F);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isSleeping() ? null : SoundEvents.CAMEL_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CAMEL_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CAMEL_DEATH;
    }

    @Override
    protected void playWarningSound() {
        playSound(SoundEvents.CAMEL_DASH, 3.0F, 0.5F);
    }

    @Override
    protected float getSoundVolume() {
        return isBaby() ? 1.0F : 2.5F;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (isBaby() ? 0.8F : 0.5F);
    }
}
