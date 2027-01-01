package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Fauna chica que compartía el lugar con los dinosaurios: un mamífero escurridizo y dos tortugas. */
public class AncientAnimal extends Animal implements Wildlife {
    private static final EntityDataAccessor<Boolean> HIDING = SynchedEntityData.defineId(AncientAnimal.class, EntityDataSerializers.BOOLEAN);
    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private final Motion motion;
    private int hideTicks;

    public AncientAnimal(EntityType<? extends AncientAnimal> type, Level level) {
        super(type, level);
        motion = type == ModEntities.VINCELESTES.get() ? new Motion(this, 0.0349, 0.1594)
                : type == ModEntities.PATAGONIAEMYS.get() ? new Motion(this, 0.0266, 0.0532)
                : type == ModEntities.YAMINUECHELYS.get() ? new Motion(this, 0.0266, 0.0532) : new Motion(this, 0.03);
    }

    @Override
    public Motion motion() {
        return motion;
    }

    @Override
    public String pose() {
        return isHiding() ? "hide" : null;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        motion.register(this, controllers, getType() == ModEntities.YAMINUECHELYS.get(), false);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            motion.tick(false);
        }
    }

    public static AttributeSupplier.Builder mammal() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 6.0).add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    public static AttributeSupplier.Builder turtle() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.11)
                .add(Attributes.ARMOR, 8.0).add(Attributes.KNOCKBACK_RESISTANCE, 0.8);
    }

    public boolean isTurtle() {
        return getType() != ModEntities.VINCELESTES.get();
    }

    public boolean isHiding() {
        return entityData.get(HIDING);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HIDING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        // El mamífero pasea despacio y corre solo cuando se asusta.
        for (boolean turtle : new boolean[] {true, false}) {
            goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, turtle ? 1.0 : 0.42) {
                @Override
                public boolean canUse() {
                    return isTurtle() == turtle && super.canUse();
                }
            });
        }
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        // El tipo todavía no se conoce al construir, así que cada conducta se fija al usarse.
        goalSelector.addGoal(1, new PanicGoal(this, 1.4) {
            @Override
            public boolean canUse() {
                return !isTurtle() && super.canUse();
            }
        });
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, LivingEntity.class, 7.0F, 1.0, 1.4,
                other -> !isTurtle() && (other instanceof Player player && !player.isCrouching() && !io.github.yol17.finalera.item.FernCapeItem.hides(player) || other instanceof Dinosaur)));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isTurtle() && !level().isClientSide && source.getEntity() != null) {
            float reduced = isHiding() ? amount * 0.2F : amount;
            hideTicks = 80;
            entityData.set(HIDING, true);
            navigation.stop();
            return super.hurt(source, reduced);
        }
        return super.hurt(source, amount);
    }

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isHiding();
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && isHiding() && --hideTicks <= 0) {
            entityData.set(HIDING, false);
        }
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return io.github.yol17.finalera.block.GroundLayerBlock.isPastGround(level.getBlockState(pos.below())) ? 10.0F : super.getWalkTargetValue(pos, level);
    }

    public static boolean canSpawn(EntityType<AncientAnimal> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (!io.github.yol17.finalera.block.GroundLayerBlock.isPastGround(level.getBlockState(pos.below()))) {
            return false;
        }
        if (type != ModEntities.YAMINUECHELYS.get()) {
            return true;
        }
        // La tortuga de agua solo aparece en las orillas.
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-5, -2, -5), pos.offset(5, 0, 5))) {
            if (level.getFluidState(near).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Hide", hideTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        hideTicks = tag.getInt("Hide");
        entityData.set(HIDING, hideTicks > 0);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isTurtle() ? null : SoundEvents.RABBIT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isTurtle() ? SoundEvents.TURTLE_HURT : SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isTurtle() ? SoundEvents.TURTLE_DEATH : SoundEvents.RABBIT_DEATH;
    }
}
