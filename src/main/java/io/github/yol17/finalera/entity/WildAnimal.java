package io.github.yol17.finalera.entity;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Base de los animales chicos de tierra del pasado que no se clonan. */
public abstract class WildAnimal extends Animal implements Wildlife {
    /** Agarrado a un tronco. */
    private static final EntityDataAccessor<Boolean> CLINGING = SynchedEntityData.defineId(WildAnimal.class, EntityDataSerializers.BOOLEAN);
    /** Escondido, enroscado o aplastado contra el suelo, según el animal. */
    private static final EntityDataAccessor<Boolean> LOW = SynchedEntityData.defineId(WildAnimal.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private final Motion motion;

    protected WildAnimal(EntityType<? extends WildAnimal> type, Level level, double stride, String... actions) {
        super(type, level);
        motion = new Motion(this, stride, actions);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLINGING, false);
        builder.define(LOW, false);
    }

    public boolean isClinging() {
        return entityData.get(CLINGING);
    }

    public void setClinging(boolean clinging) {
        entityData.set(CLINGING, clinging);
    }

    public boolean isLow() {
        return entityData.get(LOW);
    }

    public void setLow(boolean low) {
        entityData.set(LOW, low);
    }

    @Override
    public boolean isNoGravity() {
        return super.isNoGravity() || isClinging();
    }

    /** Un jugador que lo asustaría: agachado, o caminando con la capa de helecho, se puede acercar. */
    protected static boolean scary(LivingEntity entity) {
        return entity instanceof Player player && !player.getAbilities().instabuild && !player.isSpectator() && !player.isCrouching() && !io.github.yol17.finalera.item.FernCapeItem.hides(player);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason, SpawnGroupData group) {
        Build.pick(this, random, hugeOnes());
        return super.finalizeSpawn(level, difficulty, reason, group);
    }

    /** Uno de cada cuántos sale enorme; 0, ninguno. */
    protected int hugeOnes() {
        return 0;
    }

    /** Para las pruebas y las fotos. */
    public void makeHuge() {
        Build.huge(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            motion.tick(isClinging());
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        triggerAnim("action", "attack");
        return super.doHurtTarget(target);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    /** Los bichos y lo que vuela se renuevan solos; el resto queda en su lugar, como cualquier animal. */
    @Override
    public boolean removeWhenFarAway(double distance) {
        return !getType().getCategory().isPersistent() && !hasCustomName();
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return io.github.yol17.finalera.block.GroundLayerBlock.isPastGround(level.getBlockState(pos.below())) ? 10.0F : super.getWalkTargetValue(pos, level);
    }

    public static boolean canSpawn(EntityType<? extends WildAnimal> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return io.github.yol17.finalera.block.GroundLayerBlock.isPastGround(level.getBlockState(pos.below()));
    }

    /** Solo en las orillas. */
    public static boolean canSpawnAshore(EntityType<? extends WildAnimal> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return canSpawn(type, level, reason, pos, random) && water(level, pos, 7) != null;
    }

    /** El agua más cercana, a la misma altura o un poco más abajo. */
    static BlockPos water(LevelReader level, BlockPos pos, int reach) {
        return BlockPos.findClosestMatch(pos, reach, 2, near -> level.getFluidState(near).is(FluidTags.WATER)).map(BlockPos::immutable).orElse(null);
    }

    /** El cuerpo es más largo que la caja de choque: sin esto desaparecería al borde de la pantalla. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(2.2);
    }

    @Override
    public Motion motion() {
        return motion;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        motion.register(this, controllers, false, false);
    }

    /** Se queda quieto un rato mientras come. */
    protected class EatGoal extends Goal {
        private int left;

        protected EatGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return random.nextInt(reducedTickDelay(260)) == 0 && onGround() && getTarget() == null && !isInWater();
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && hurtTime == 0;
        }

        @Override
        public void start() {
            left = reducedTickDelay(96);
            navigation.stop();
            triggerAnim("action", "eat");
        }

        @Override
        public void tick() {
            if (--left == reducedTickDelay(48)) {
                triggerAnim("action", "eat");
            }
        }
    }

    /** Si se alejó de los suyos, vuelve. */
    protected class CompanyGoal extends Goal {
        private Mob friend;

        protected CompanyGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (random.nextInt(reducedTickDelay(80)) != 0) {
                return false;
            }
            friend = level().getNearestEntity(level().getEntitiesOfClass(WildAnimal.class, getBoundingBox().inflate(24.0, 6.0, 24.0), other -> other.getType() == getType() && other != WildAnimal.this),
                    net.minecraft.world.entity.ai.targeting.TargetingConditions.forNonCombat().ignoreLineOfSight(), WildAnimal.this, getX(), getY(), getZ());
            return friend != null && distanceToSqr(friend) > 64.0;
        }

        @Override
        public boolean canContinueToUse() {
            return !navigation.isDone() && friend.isAlive() && distanceToSqr(friend) > 16.0;
        }

        @Override
        public void start() {
            navigation.moveTo(friend, 1.1);
        }
    }

    /** Se tira al agua cuando alguien se acerca de golpe. */
    protected class DiveGoal extends Goal {
        private BlockPos water;

        protected DiveGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isInWater() || level().getNearestPlayer(getX(), getY(), getZ(), 6.0, WildAnimal::scaryEntity) == null) {
                return false;
            }
            water = water(level(), blockPosition(), 9);
            return water != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !navigation.isDone() && !isInWater();
        }

        @Override
        public void start() {
            navigation.moveTo(water.getX() + 0.5, water.getY(), water.getZ() + 0.5, 1.7);
        }
    }

    private static boolean scaryEntity(Entity entity) {
        return entity instanceof LivingEntity living && scary(living);
    }
}
