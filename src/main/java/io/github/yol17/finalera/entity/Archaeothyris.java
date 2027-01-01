package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModTags;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Cazador chico de la cordillera. Vive en troncos huecos: si corrés se mete adentro, y si te quedás quieto se asoma y sale. Clonado, caza plagas. */
public class Archaeothyris extends AnimatedDinosaur {
    private static final double SIGHT = 12.0;
    private static final int CALM = 60;

    /** El tronco en el que está metido, o nulo. */
    private BlockPos den;
    private Direction mouth = Direction.NORTH;
    /** De 0, en el fondo, a 1, con la cabeza afuera. */
    private float out;
    private int jumpy;
    /** Hace cuántos ticks que el jugador más cercano no se mueve. */
    private int still;
    private Vec3 mark = Vec3.ZERO;
    private boolean sleepy;

    public Archaeothyris(EntityType<? extends Archaeothyris> type, Level level) {
        super(type, level, 0.0636, 0.1272, "attack");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14.0).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.ATTACK_DAMAGE, 4.0).add(Attributes.FOLLOW_RANGE, 16.0).add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override
    public Species species() {
        return Species.ARCHAEOTHYRIS;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ModTags.ARCHAEOTHYRIS_FOOD;
    }

    @Override
    protected double fullHealth() {
        return 14.0;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new DenGoal());
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, (float) SIGHT, 1.1, 1.4, this::scares));
        goalSelector.addGoal(4, new LeapAtTargetGoal(this, 0.3F));
        goalSelector.addGoal(5, new MeleeAttackGoal(this, 1.3, true));
        goalSelector.addGoal(6, new BreedGoal(this, 1.0));
        goalSelector.addGoal(7, new FollowGoal(1.2, 6.0F, 2.5F));
        goalSelector.addGoal(8, new SleepGoal());
        goalSelector.addGoal(10, new WaterAvoidingRandomStrollGoal(this, 0.62));
        goalSelector.addGoal(11, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(12, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false, this::isPest));
    }

    /** Bichos: lepismas, endermites, arañas y los artrópodos chicos del Carbonífero. Un clon caza siempre; un salvaje, cuando tiene hambre. */
    public boolean isPest(LivingEntity target) {
        return !isBaby() && !isOrderedToSit() && (isClone() || getFood() < 60) && target.getType().is(EntityTypeTags.ARTHROPOD) && target.getBbWidth() < 1.5F && target.getBbHeight() < 1.0F && target.getMaxHealth() <= 20.0F
                && !(target instanceof Acantherpestes);
    }

    @Override
    public boolean killedEntity(net.minecraft.server.level.ServerLevel level, LivingEntity victim) {
        setFood(getFood() + 20);
        return super.killedEntity(level, victim);
    }

    private boolean wary(LivingEntity entity) {
        return entity instanceof Player player && !player.getAbilities().instabuild && !player.isSpectator() && !isOwnedBy(player) && getTrust() < TRUST_CALM;
    }

    /** Se asusta del que corre, o del que se le viene muy encima sin agacharse. */
    private boolean scares(LivingEntity entity) {
        return wary(entity) && (entity.isSprinting() && distanceToSqr(entity) < SIGHT * SIGHT || still < 5 && !entity.isCrouching() && !io.github.yol17.finalera.item.FernCapeItem.hides(entity) && distanceToSqr(entity) < 25.0);
    }

    private Player watcher() {
        return level().getNearestPlayer(getX(), getY(), getZ(), SIGHT + 4.0, entity -> entity instanceof LivingEntity living && wary(living));
    }

    /** Metido en un tronco. */
    public boolean isHidden() {
        return den != null;
    }

    /** Con la cabeza afuera del tronco. */
    public boolean isPeeking() {
        return den != null && out > 0.8F;
    }

    /** Para las pruebas y las fotos. */
    public void goToDen() {
        sleepy = true;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        jumpy--;
        if (tickCount % 5 == 0) {
            Player player = watcher();
            if (player == null) {
                still += 5;
            } else {
                still = player.position().distanceToSqr(mark) < 0.01 ? still + 5 : 0;
                mark = player.position();
            }
        }
    }

    /** Un tramo de tronco hueco con la punta libre: devuelve para qué lado se entra. */
    public static Direction opening(LevelReader level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!state.is(ModBlocks.HOLLOW_LOG.get()) || state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y) {
            return null;
        }
        for (Direction way : Direction.Plane.HORIZONTAL) {
            BlockPos front = pos.relative(way);
            // Tiene que haber otro tramo atrás: en uno solo no entra el cuerpo.
            BlockState back = level.getBlockState(pos.relative(way.getOpposite()));
            if (way.getAxis() == state.getValue(RotatedPillarBlock.AXIS) && level.getBlockState(front).getCollisionShape(level, front).isEmpty() && level.getFluidState(front).isEmpty()
                    && level.getBlockState(front.below()).isSolid() && back.is(ModBlocks.HOLLOW_LOG.get()) && back.getValue(RotatedPillarBlock.AXIS) == way.getAxis()) {
                return way;
            }
        }
        return null;
    }

    private boolean taken(BlockPos pos) {
        return !level().getEntitiesOfClass(Archaeothyris.class, new net.minecraft.world.phys.AABB(pos).inflate(0.4), other -> other != this).isEmpty();
    }

    private void place() {
        double from = Math.max(-0.35, -0.35 + out * 0.75);
        moveTo(den.getX() + 0.5 + mouth.getStepX() * from, den.getY() + 0.19, den.getZ() + 0.5 + mouth.getStepZ() * from, mouth.toYRot(), 0.0F);
        yBodyRot = getYRot();
        setDeltaMovement(Vec3.ZERO);
    }

    private void leave(boolean outside) {
        if (den != null) {
            if (outside) {
                moveTo(den.getX() + 0.5 + mouth.getStepX(), den.getY(), den.getZ() + 0.5 + mouth.getStepZ(), mouth.toYRot(), 0.0F);
            }
            den = null;
        }
        noPhysics = false;
        setNoGravity(false);
    }

    @Override
    public void aiStep() {
        // Si el juego se cerró con él adentro, al volver a cargar sale por la punta.
        if (!level().isClientSide && den == null && level().getBlockState(blockPosition()).is(ModBlocks.HOLLOW_LOG.get())) {
            Direction way = opening(level(), blockPosition());
            if (way != null) {
                den = blockPosition();
                mouth = way;
                leave(true);
            }
        }
        super.aiStep();
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        return isHidden() && source.is(DamageTypes.IN_WALL) || super.isInvulnerableTo(source);
    }

    @Override
    public boolean isPushable() {
        return !isHidden() && super.isPushable();
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        den = null;
    }

    /** Corre hasta un tronco hueco, se mete y no sale hasta que afuera está todo quieto. */
    private class DenGoal extends Goal {
        private BlockPos log;
        private Direction way;
        private int ticks;
        private int stay;

        DenGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            if (isOrderedToSit() || getTarget() != null || !onGround() || isBaby()) {
                return false;
            }
            Player player = watcher();
            boolean afraid = player != null && scares(player) && jumpy <= 0;
            boolean tired = sleepy || !isClone() && random.nextInt(reducedTickDelay(900)) == 0;
            if (!afraid && !tired) {
                return false;
            }
            log = BlockPos.findClosestMatch(blockPosition(), 12, 3, pos -> opening(level(), pos) != null && !taken(pos)).map(BlockPos::immutable).orElse(null);
            if (log == null) {
                jumpy = 20;
                return false;
            }
            way = opening(level(), log);
            stay = afraid ? 40 : 200 + random.nextInt(400);
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 300 && (den != null || opening(level(), log) != null) && !(den != null && !level().getBlockState(den).is(ModBlocks.HOLLOW_LOG.get()));
        }

        @Override
        public boolean isInterruptable() {
            return den == null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            out = 1.0F;
            sleepy = false;
        }

        @Override
        public void tick() {
            if (den == null) {
                enter();
                return;
            }
            // Adentro: baja al fondo, espera a que afuera no se mueva nadie, se asoma y recién después sale.
            ticks = 0;
            boolean quiet = still >= CALM;
            stay = quiet ? stay - 1 : Math.max(stay, 20);
            out = net.minecraft.util.Mth.approach(out, quiet && stay <= 50 ? 1.0F : 0.0F, quiet ? 0.05F : 0.2F);
            place();
            if (quiet && stay <= 0) {
                jumpy = 100;
                leave(true);
                ticks = 300;
            }
        }

        private void enter() {
            ticks++;
            double x = log.getX() + 0.5 + way.getStepX();
            double z = log.getZ() + 0.5 + way.getStepZ();
            if (distanceToSqr(x, log.getY(), z) < 0.5) {
                den = log;
                mouth = way;
                noPhysics = true;
                setNoGravity(true);
                navigation.stop();
                playSound(SoundEvents.WOOD_STEP, 0.4F, 1.4F);
                place();
            } else if (navigation.isDone() && distanceToSqr(x, log.getY(), z) < 5.0) {
                moveControl.setWantedPosition(x, log.getY(), z, 1.5);
            } else if (ticks % 10 == 1) {
                navigation.moveTo(navigation.createPath(log.relative(way), 0), 1.5);
            }
        }

        @Override
        public void stop() {
            leave(den != null && level().getBlockState(den).is(ModBlocks.HOLLOW_LOG.get()));
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CAT_HISS;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.4F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.35F;
    }
}
