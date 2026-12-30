package io.github.yol17.finalera.entity;

import com.mojang.datafixers.util.Pair;
import io.github.yol17.finalera.light.HeldLight;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.LevelAccessor;

/** Escorpión de las cuevas: caza a oscuras, trepa paredes, le escapa a la luz y levanta la cola antes de picar. */
public class Eoscorpius extends WildAnimal {
    /** Con más luz que esta se va. */
    private static final int BRIGHT = 9;
    /** Con más luz que esta no sale a cazar. */
    private static final int DIM = 7;

    /** Apoyado contra una pared: sube. */
    private boolean pushing;
    /** Cuánto falta para volver a agarrarse después de soltarse del techo. */
    private int drop;
    /** Quieto en la pared, a la espera. */
    private boolean perched;
    private boolean eager;

    public Eoscorpius(EntityType<? extends Eoscorpius> type, Level level) {
        super(type, level, Motion.land(0.15), "attack");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10.0).add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.ARMOR, 4.0).add(Attributes.FOLLOW_RANGE, 14.0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new DarknessGoal());
        goalSelector.addGoal(2, new StingGoal());
        goalSelector.addGoal(5, new WallGoal());
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.75));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 20, true, false, player -> scary(player) && !lit(player, DIM) && distanceToSqr(player) < 81.0));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, WildAnimal.class, 200, true, false,
                prey -> (prey instanceof Eophrynus || prey instanceof Arthrolycosa || prey instanceof Amphibamus) && !lit(prey, DIM)));
    }

    private static boolean lit(Entity entity, int limit) {
        return entity.level().getMaxLocalRawBrightness(entity.blockPosition()) > limit || carried(entity.level(), entity.blockPosition(), entity) > limit;
    }

    /** La luz que alguien trae en la mano: no está en el mundo, así que se calcula aparte. Con "seen", solo si de verdad le llega. */
    private static int carried(Level level, BlockPos pos, Entity seen) {
        int best = 0;
        for (Player player : level.players()) {
            int light = HeldLight.of(player) - player.blockPosition().distManhattan(pos);
            if (light > best && (seen == null || seen == player || player.hasLineOfSight(seen))) {
                best = light;
            }
        }
        return best;
    }

    private static int light(Level level, BlockPos pos) {
        return Math.max(level.getMaxLocalRawBrightness(pos), carried(level, pos, null));
    }

    /** Las ganas de treparse, para no esperar. */
    public void climbSoon() {
        eager = true;
    }

    /** Lo deja agarrado donde está, para las fotos. */
    public void hang() {
        perched = true;
        setClinging(true);
    }

    /** Quieto en una pared elegida. */
    public boolean isPerched() {
        return perched;
    }

    /** Con la cola levantada. */
    public boolean isWarning() {
        return isLow();
    }

    @Override
    public String pose() {
        return isLow() ? "warn" : null;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public boolean onClimbable() {
        return pushing && !perched || super.onClimbable();
    }

    /** Tiene ese lado pegado al cuerpo, a la altura a la que está, y es una pared: un escalón de un bloque no cuenta. */
    private boolean touches(Direction way) {
        BlockPos pos = blockPosition();
        double gap = way.getAxis() == Direction.Axis.X ? Math.abs(pos.getX() + 0.5 + way.getStepX() * 0.5 - getX()) : Math.abs(pos.getZ() + 0.5 + way.getStepZ() * 0.5 - getZ());
        return gap - getBbWidth() / 2.0 < 0.08 && face(pos, way) && (face(pos.above(), way) || face(pos.below(), way));
    }

    /** Aire con una cara lisa y sólida de ese lado. */
    private boolean face(BlockPos pos, Direction way) {
        BlockPos rock = pos.relative(way);
        return level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty() && level().getBlockState(rock).isFaceSturdy(level(), rock, way.getOpposite());
    }

    /** La pared que toca y tiene más adelante; null si no hay ninguna. */
    private Direction wall() {
        Direction best = null;
        float least = 60.0F;
        for (Direction way : Direction.Plane.HORIZONTAL) {
            float turn = Math.abs(Mth.wrapDegrees(way.toYRot() - getYRot()));
            if (turn < least && touches(way)) {
                least = turn;
                best = way;
            }
        }
        return best;
    }

    /** Lo que lo frena mide un bloque: pasa por arriba sin ponerse vertical. */
    private boolean step() {
        return level().noCollision(this, getBoundingBox().inflate(0.1, 0.0, 0.1).move(0.0, 1.0, 0.0));
    }

    private void face(Direction way) {
        setYRot(way.toYRot());
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            // Si no, el cuerpo se dibuja torcido hasta que alcanza a la cabeza.
            if (isClinging()) {
                yBodyRot = getYRot();
                yHeadRot = getYRot();
            }
        } else {
            // Rozar la pared no alcanza: tiene que estar yendo a algún lado. Y si llegó al techo se suelta, o se queda pegado ahí para siempre.
            if (!perched && verticalCollision && !verticalCollisionBelow && !onGround()) {
                drop = 30;
            }
            drop = Math.max(0, drop - 1);
            Direction way = wall();
            pushing = horizontalCollision && zza > 0.0F && drop == 0 && (way != null || step());
            // Nunca sin gravedad si no hay una pared pegada al cuerpo; si se separó, cae ya.
            perched &= way != null && !isInWater();
            setClinging(way != null && (perched || pushing && !onGround() && !isInWater()));
            if (isClinging()) {
                face(way);
            }
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        // A la luz no persigue, salvo que lo tenga encima.
        if (target != null && lit(target, BRIGHT) && distanceToSqr(target) > 6.0) {
            setTarget(null);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hurt = super.doHurtTarget(target);
        if (hurt && target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.POISON, 100), this);
        }
        return hurt;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return !effect.is(MobEffects.POISON) && super.canBeAffected(effect);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Como no se lastima al caer, se deja caer desde donde haga falta: si no, queda varado arriba de una columna. */
    @Override
    public int getMaxFallDistance() {
        return 16;
    }

    /** Cuanto más oscuro, mejor. */
    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 8.0F - level.getMaxLocalRawBrightness(pos);
    }

    /** Solo bajo techo y sin ninguna luz. El bioma o la cueva los elige quien arma el paisaje. */
    public static boolean canSpawnInCave(EntityType<? extends Eoscorpius> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return isCave(level, pos);
    }

    static boolean isCave(LevelAccessor level, BlockPos pos) {
        return !level.canSeeSky(pos) && level.getRawBrightness(pos, 0) == 0;
    }

    /** Si hay luz fuerte busca un rincón oscuro. */
    private class DarknessGoal extends Goal {
        private BlockPos shade;

        DarknessGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || random.nextInt(reducedTickDelay(10)) != 0 || !lit(Eoscorpius.this, BRIGHT)) {
                return false;
            }
            shade = null;
            int best = light(level(), blockPosition()) - 2;
            for (int i = 0; i < 40; i++) {
                BlockPos pos = blockPosition().offset(random.nextInt(25) - 12, random.nextInt(7) - 3, random.nextInt(25) - 12);
                int light = light(level(), pos);
                if (light <= best && level().isEmptyBlock(pos) && level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), Direction.UP)) {
                    best = light - 1;
                    shade = pos;
                }
            }
            return shade != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !navigation.isDone();
        }

        @Override
        public void start() {
            navigation.moveTo(shade.getX() + 0.5, shade.getY(), shade.getZ() + 0.5, 1.5);
        }
    }

    /** Se acerca, avisa con la cola en alto y recién ahí pica. El que retrocede a tiempo se salva. */
    private class StingGoal extends Goal {
        private int phase;
        private int left;
        private int rest;

        StingGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive() && tickCount >= rest;
        }

        @Override
        public boolean canContinueToUse() {
            return getTarget() != null && getTarget().isAlive() && tickCount >= rest;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            phase = 0;
            left = 0;
        }

        @Override
        public void stop() {
            setLow(false);
            navigation.stop();
        }

        private void warn(int ticks) {
            phase = 1;
            left = ticks;
            navigation.stop();
            setLow(true);
            playSound(SoundEvents.SPIDER_AMBIENT, 0.6F, 2.0F);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) {
                return;
            }
            double distance = distanceToSqr(target);
            getLookControl().setLookAt(target, 30.0F, 30.0F);
            left--;
            if (phase == 0) {
                if (left <= 0) {
                    left = 8;
                    navigation.moveTo(target, 1.3);
                }
                if (distance < 9.0 && hasLineOfSight(target)) {
                    warn(target instanceof Player ? 32 : 14);
                }
            } else if (phase == 1) {
                // Gira para no perderlo de vista.
                float yaw = (float) Math.toDegrees(Math.atan2(target.getZ() - getZ(), target.getX() - getX())) - 90.0F;
                setYRot(Mth.approachDegrees(getYRot(), yaw, 12.0F));
                yBodyRot = getYRot();
                if (distance > 25.0 && target instanceof Player) {
                    // Entendió el aviso.
                    rest = tickCount + 120;
                    setTarget(null);
                } else if (left <= 0) {
                    phase = 2;
                    left = 50;
                    setLow(false);
                }
            } else {
                if (left % 5 == 0) {
                    navigation.moveTo(target, 1.7);
                }
                if (isWithinMeleeAttackRange(target) && hasLineOfSight(target)) {
                    doHurtTarget(target);
                    warn(24);
                } else if (left <= 0) {
                    phase = 0;
                }
            }
        }
    }

    /** Sube por una pared y se queda ahí un rato, quieto, hasta que pasa algo. */
    private class WallGoal extends Goal {
        private static final int REACH = 6;

        private BlockPos base;
        private Direction side;
        private double height;
        private int ticks;
        private int stay;
        /** Cuánto hace que está agarrado sin poder subir. */
        private int stuck;
        private double last;
        /** Ya se agarró una vez: si se suelta, no vuelve a empezar. */
        private boolean held;

        WallGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean wall(BlockPos pos, Direction way) {
            return level().isEmptyBlock(pos) && level().getBlockState(pos.relative(way)).isFaceSturdy(level(), pos.relative(way), way.getOpposite());
        }

        /** Cuántos bloques seguidos de pared lisa hay desde el piso. */
        private int free(BlockPos pos, Direction way) {
            int free = 0;
            while (free < REACH && wall(pos.above(free), way)) {
                free++;
            }
            return free;
        }

        @Override
        public boolean canUse() {
            if (!onGround() || isInWater() || getTarget() != null || random.nextInt(reducedTickDelay(eager ? 10 : 300)) != 0) {
                return false;
            }
            // Mira todas las paredes de alrededor, no unas pocas al azar, y se queda con una a la que pueda llegar.
            List<Pair<BlockPos, Direction>> walls = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-REACH, -REACH, -REACH), blockPosition().offset(REACH, 1, REACH))) {
                if (!level().isEmptyBlock(pos) || !level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), Direction.UP) || light(level(), pos) > DIM) {
                    continue;
                }
                for (Direction way : Direction.Plane.HORIZONTAL) {
                    if (free(pos, way) >= 3) {
                        walls.add(Pair.of(pos.immutable(), way));
                    }
                }
            }
            for (int i = 0; i < 4 && !walls.isEmpty(); i++) {
                Pair<BlockPos, Direction> choice = walls.remove(random.nextInt(walls.size()));
                Path path = navigation.createPath(choice.getFirst(), 0);
                if (path != null && path.canReach() && !taken(choice.getFirst())) {
                    base = choice.getFirst();
                    side = choice.getSecond();
                    height = base.getY() + free(base, side) - 1.6;
                    return true;
                }
            }
            return false;
        }

        /** Dos en la misma columna se traban y ninguno sube. */
        private boolean taken(BlockPos pos) {
            return !level().getEntitiesOfClass(Eoscorpius.class, new net.minecraft.world.phys.AABB(pos).expandTowards(0.0, REACH, 0.0), other -> other != Eoscorpius.this).isEmpty();
        }

        @Override
        public boolean canContinueToUse() {
            if (stuck > 20 || ticks >= stay + 200 || getTarget() != null || hurtTime > 0 || lit(Eoscorpius.this, BRIGHT)) {
                return false;
            }
            return held ? perched && touches(side) && !(ticks >= stay && onGround()) : ticks < 300;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private double x() {
            return base.getX() + 0.5 + side.getStepX() * (0.48 - getBbWidth() / 2.0) - getX();
        }

        private double z() {
            return base.getZ() + 0.5 + side.getStepZ() * (0.48 - getBbWidth() / 2.0) - getZ();
        }

        private double gap() {
            return x() * x() + z() * z();
        }

        private void approach() {
            navigation.moveTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5, 0.75);
        }

        @Override
        public void start() {
            ticks = 0;
            stuck = 0;
            held = false;
            stay = 500 + random.nextInt(700);
            approach();
        }

        @Override
        public void tick() {
            ticks++;
            if (!perched) {
                if (held) {
                    return;
                }
                boolean level = getY() > base.getY() - 0.02 && getY() < base.getY() + 0.5;
                if (level && touches(side) && blockPosition().getX() == base.getX() && blockPosition().getZ() == base.getZ()) {
                    navigation.stop();
                    getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0);
                    held = true;
                    perched = true;
                    eager = false;
                    face(side);
                    setClinging(true);
                } else if (level && gap() < 0.8 || navigation.isDone() && gap() < 4.0) {
                    // El camino se da por terminado un paso antes: el último tramo va derecho, caminando hasta tocar la pared.
                    navigation.stop();
                    getMoveControl().setWantedPosition(getX() + x(), base.getY(), getZ() + z(), 0.75);
                } else if (navigation.isDone() && ticks % 20 == 0) {
                    approach();
                }
                return;
            }
            // Cuando se cansa baja caminando por la misma pared.
            boolean leaving = ticks >= stay;
            stuck = !leaving && getY() < height - 0.3 && getY() < last + 0.01 ? stuck + 1 : 0;
            last = getY();
            double up = Mth.clamp((leaving ? base.getY() - 0.1 : height) - getY(), -0.05, 0.05);
            setDeltaMovement(Mth.clamp(x() * 0.3, -0.1, 0.1), up, Mth.clamp(z() * 0.3, -0.1, 0.1));
            face(side);
        }

        @Override
        public void stop() {
            perched = false;
            setClinging(false);
            navigation.stop();
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.SILVERFISH_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SPIDER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 1.4F + (random.nextFloat() - 0.5F) * 0.2F;
    }

    @Override
    protected float getSoundVolume() {
        return 0.35F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }
}
