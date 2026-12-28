package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.AmphibiousPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Anfibio de cuatro metros con forma de anguila. Espera junto a la orilla con los ojos afuera, salta sobre lo que se
 * acerca y lo arrastra a lo hondo. Pegarle hace que suelte. Tiene pulmones: sube a respirar, y de a ratos sale a la
 * orilla a descansar.
 */
public class Pholiderpeton extends WaterFauna implements AirBreather {
    /** Tres minutos abajo del agua. */
    private static final int LUNGS = 3600;
    private static final EntityDataAccessor<Boolean> LURKING = SynchedEntityData.defineId(Pholiderpeton.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> HOLDING = SynchedEntityData.defineId(Pholiderpeton.class, EntityDataSerializers.BOOLEAN);
    /** Cuánto daño hay que hacerle para que suelte. */
    private static final float LET_GO = 4.0F;

    private LivingEntity held;
    private float beaten;
    private int rest;
    private final PathNavigation water;
    private final ShoreNavigation land;
    /** Mientras sale, descansa en tierra y vuelve. */
    private boolean hauling;
    private int nextOuting;
    /** Las veces seguidas que buscó por dónde salir y no encontró. */
    private int failures;
    private AshoreGoal ashore;
    public StringBuilder searches = new StringBuilder();
    public String trace() {
        if (ashore == null || ashore.bed == null) return "";
        var p = land.getPath();
        return String.format(" cama(%.1f,%.1f,%.1f) llego=%s camino=%s choca=%s quiere=%s", ashore.bed.getX() + 0.5 - getX(), ashore.bed.getY() - getY(), ashore.bed.getZ() + 0.5 - getZ(), ashore.arrived, p == null ? "-" : p.getNextNodeIndex() + "de" + p.getNodeCount() + (land.isDone() ? "fin" : ""), horizontalCollision, String.format("%.1f,%.1f,%.1f", moveControl.getWantedX() - getX(), moveControl.getWantedY() - getY(), moveControl.getWantedZ() - getZ()));
    }

    public Pholiderpeton(EntityType<? extends Pholiderpeton> type, Level level) {
        super(type, level, 0.8);
        water = navigation;
        land = new ShoreNavigation(this, level);
        land.setMaxVisitedNodesMultiplier(4.0F);
        moveControl = new ShoreControl(this);
        setPathfindingMalus(PathType.WALKABLE, 0.0F);
        setPathfindingMalus(PathType.WATER_BORDER, 0.0F);
        nextOuting = 400 + random.nextInt(1200);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40.0).add(Attributes.MOVEMENT_SPEED, 0.8).add(Attributes.ATTACK_DAMAGE, 4.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.FOLLOW_RANGE, 16.0).add(Attributes.STEP_HEIGHT, 1.1);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(LURKING, false);
        builder.define(HOLDING, false);
    }

    public boolean isHolding() {
        return entityData.get(HOLDING);
    }

    public boolean isLurking() {
        return entityData.get(LURKING);
    }

    @Override
    public String pose() {
        return isHolding() ? "grab" : isInWater() && isLurking() ? "lurk" : null;
    }

    @Override
    public boolean walksAshore() {
        return true;
    }

    @Override
    public int getMaxAirSupply() {
        return LUNGS;
    }

    @Override
    protected int increaseAirSupply(int air) {
        return LUNGS;
    }

    @Override
    public boolean needsAir() {
        return getAirSupply() < LUNGS / 3 && held == null;
    }

    @Override
    public void breathed() {
        setAirSupply(LUNGS);
    }

    /** Las ganas de salir, para no esperar. */
    public void restless() {
        nextOuting = tickCount;
    }

    /** Sin ganas de salir, para probar otra cosa. */
    public void settled() {
        nextOuting = Integer.MAX_VALUE;
    }

    /** Con ganas de salir no se instala a acechar: desde ahí no encuentra el camino. */
    private boolean wantsOut() {
        return tickCount + 60 >= nextOuting;
    }

    /** Si está afuera descansando. */
    public boolean isAshore() {
        return hauling && !isInWater() && onGround();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new DragGoal());
        goalSelector.addGoal(1, new LungeGoal());
        goalSelector.addGoal(1, new BreatheGoal<>(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.7, true));
        goalSelector.addGoal(3, ashore = new AshoreGoal());
        goalSelector.addGoal(4, new LurkGoal());
        goalSelector.addGoal(6, new RandomSwimmingGoal(this, 1.0, 40));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 5, false, false, this::reachable));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 500, false, false,
                prey -> (prey instanceof Orthacanthus || prey instanceof Amphibamus || prey instanceof Melanedaphodon) && reachable(prey)));
    }

    /** Lo que está en el agua, o en la orilla a tiro de un salto. */
    private boolean reachable(LivingEntity prey) {
        double distance = distanceToSqr(prey);
        return rest <= 0 && (wet(prey) ? distance < 100.0 : distance < 36.0 && WildAnimal.water(level(), prey.blockPosition(), 2) != null);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        rest--;
        navigation = hauling || !isInWater() ? land : water;
        if (isLurking()) {
            // Acecha con las narinas afuera.
            setAirSupply(LUNGS);
        }
        LivingEntity target = getTarget();
        if (target != null && held == null && !wet(target) && distanceToSqr(target) > 64.0) {
            setTarget(null);
        }
    }

    @Override
    protected AABB getAttackBoundingBox() {
        return super.getAttackBoundingBox().inflate(0.4, 0.6, 0.4);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && held == null && target instanceof LivingEntity living && living.isAlive() && living.getBbWidth() < 1.1F) {
            held = living;
            beaten = 0.0F;
            entityData.set(HOLDING, true);
            playSound(SoundEvents.FROG_TONGUE, 1.4F, 0.4F);
        }
        return hit;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt) {
            beaten += amount;
        }
        return hurt;
    }

    private void release() {
        held = null;
        rest = 200;
        entityData.set(HOLDING, false);
        setTarget(null);
        setLastHurtByMob(null);
    }

    @Override
    public void remove(RemovalReason reason) {
        held = null;
        super.remove(reason);
    }

    /** Respira aire: fuera del agua no se ahoga. */
    @Override
    protected void handleAirSupply(int airSupply) {
    }

    /** No coletea como un pez: vuelve al agua caminando, y si no encuentra por dónde, a los empujones. */
    @Override
    protected void stranded() {
        // Con una presa en la boca no pasea: se tira al agua a los empujones.
        if (held == null && (hauling || getTarget() != null)) {
            return;
        }
        // Ya en el borde se larga: el camino no sabe bajar el último escalón.
        if (held == null && WildAnimal.water(level(), blockPosition(), 2) == null && navigation == land && (!land.isDone() || tickCount % 20 == 0)) {
            if (land.isDone()) {
                BlockPos near = WildAnimal.water(level(), blockPosition(), 12);
                if (near != null) {
                    land.moveTo(near.getX() + 0.5, near.getY(), near.getZ() + 0.5, 1.2);
                }
            }
            if (!land.isDone() && !land.isStuck()) {
                return;
            }
        }
        if (tickCount % 10 != 0 && getDeltaMovement().horizontalDistanceSqr() > 0.001) {
            return;
        }
        BlockPos water = WildAnimal.water(level(), blockPosition(), 9);
        if (water != null) {
            Vec3 way = Vec3.atBottomCenterOf(water).subtract(position()).multiply(1.0, 0.0, 1.0).normalize();
            setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F);
            yBodyRot = getYRot();
            setDeltaMovement(way.x * 0.22, horizontalCollision ? 0.42 : getDeltaMovement().y, way.z * 0.22);
        }
    }

    @Override
    public boolean flopsAshore() {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.FROG_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.FROG_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.4F + random.nextFloat() * 0.1F;
    }

    @Override
    public float getPickRadius() {
        return 0.6F;
    }

    /** El alcance común corta los caminos a los 16 bloques: desde lo hondo no llega a la orilla. */
    private static class ShoreNavigation extends AmphibiousPathNavigation {
        ShoreNavigation(Mob mob, Level level) {
            super(mob, level);
        }

        Path far(BlockPos pos) {
            return createPath(java.util.Set.of(pos), 8, false, 0, 40.0F);
        }
    }

    /** Sale a la orilla, se echa un rato y vuelve. */
    private class AshoreGoal extends Goal {
        private BlockPos bed;
        private int left;
        private int ticks;
        private boolean arrived;

        AshoreGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (tickCount < nextOuting || !isInWater() || getTarget() != null || held != null) {
                return false;
            }
            nextOuting = tickCount + 60;
            for (int i = 0, paths = 0; i < 60 && paths < 8; i++) {
                BlockPos pos = blockPosition().offset(random.nextInt(31) - 15, 6, random.nextInt(31) - 15);
                for (int down = 0; down < 14 && level().isEmptyBlock(pos); down++) {
                    pos = pos.below();
                }
                // Suelo firme, con aire para el lomo y el agua a unos pasos: ni tan cerca que quede en el borde ni tan lejos.
                if (!level().getBlockState(pos).isFaceSturdy(level(), pos, Direction.UP) || !level().isEmptyBlock(pos.above()) || !level().isEmptyBlock(pos.above(2))
                        || WildAnimal.water(level(), pos, 1) != null || WildAnimal.water(level(), pos, 5) == null) {
                    continue;
                }
                paths++;
                Path path = land.far(pos.above());
                searches.append(String.format(" {%d %s->%s %s}", tickCount, blockPosition().toShortString(), pos.above().toShortString(), path == null ? "null" : path.canReach() + "/" + path.getNodeCount()));
                if (path != null && path.canReach()) {
                    bed = pos.above();
                    failures = 0;
                    return true;
                }
            }
            if (++failures >= 10) {
                // Acá no hay orilla: lo deja para otro día.
                failures = 0;
                nextOuting = tickCount + 2400;
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && getTarget() == null && hurtTime == 0 && (arrived ? !isInWater() : ticks < 900);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        /** Hasta el lugar justo: con el margen de siempre se quedaba clavado en el borde, a un paso de echarse. */
        private void walk() {
            land.moveTo(land.far(bed), 1.0);
        }

        @Override
        public void start() {
            hauling = true;
            arrived = false;
            ticks = 0;
            left = 700 + random.nextInt(900);
            navigation = land;
            walk();
        }

        @Override
        public void tick() {
            ticks++;
            if (arrived) {
                if (--left % 200 == 100) {
                    triggerAnim("action", "breathe");
                }
                return;
            }
            if (!isInWater() && onGround() && distanceToSqr(Vec3.atBottomCenterOf(bed)) < 4.0) {
                arrived = true;
                land.stop();
            } else if (land.isDone() && ticks % 20 == 0) {
                walk();
            }
        }

        @Override
        public void stop() {
            hauling = false;
            land.stop();
            nextOuting = tickCount + (arrived ? 2400 + random.nextInt(3600) : 400);
        }
    }

    /** En el agua nada; en tierra camina despacio, con la panza a ras del suelo. */
    private static class ShoreControl extends SwimControl {
        private static final float STEP = 0.14F;

        ShoreControl(Mob mob) {
            super(mob);
        }

        @Override
        public void tick() {
            if (mob.isInWater()) {
                super.tick();
                // Contra la orilla se impulsa para subir.
                if (operation == Operation.MOVE_TO && mob.horizontalCollision && !mob.getNavigation().isDone() && wantedY > mob.getY() - 0.3) {
                    mob.setDeltaMovement(mob.getDeltaMovement().x, 0.32, mob.getDeltaMovement().z);
                }
                return;
            }
            mob.setYya(0.0F);
            if (operation != Operation.MOVE_TO || mob.getNavigation().isDone()) {
                mob.setSpeed(0.0F);
                return;
            }
            double x = wantedX - mob.getX();
            double z = wantedZ - mob.getZ();
            if (x * x + z * z < 0.01) {
                mob.setSpeed(0.0F);
                return;
            }
            float course = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F;
            mob.setYRot(rotlerp(mob.getYRot(), course, 7.0F));
            mob.yBodyRot = mob.getYRot();
            mob.setSpeed(STEP * (float) Math.min(speedModifier, 1.8));
        }
    }

    /** Se instala en la orilla, con los ojos apenas afuera. */
    private class LurkGoal extends Goal {
        private BlockPos spot;
        private Direction shore;
        private int left;
        private int tries;

        LurkGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || !isInWater() || wantsOut() || random.nextInt(reducedTickDelay(60)) != 0) {
                return false;
            }
            for (int i = 0; i < 40; i++) {
                BlockPos pos = blockPosition().offset(random.nextInt(25) - 12, 6, random.nextInt(25) - 12);
                for (int down = 0; down < 12 && level().isEmptyBlock(pos); down++) {
                    pos = pos.below();
                }
                if (!level().getFluidState(pos).is(FluidTags.WATER) || !level().isEmptyBlock(pos.above()) || !level().getFluidState(pos.below()).is(FluidTags.WATER)) {
                    continue;
                }
                for (Direction way : Direction.Plane.HORIZONTAL) {
                    BlockPos land = pos.relative(way);
                    if (level().getBlockState(land).isFaceSturdy(level(), land, Direction.UP) && level().isEmptyBlock(land.above())) {
                        spot = pos;
                        shore = way;
                        return true;
                    }
                }
            }
            return false;
        }

        @Override
        public boolean canContinueToUse() {
            return left > 0 && tries < 8 && getTarget() == null && hurtTime == 0 && isInWater();
        }

        @Override
        public void start() {
            left = reducedTickDelay(900 + random.nextInt(900));
            tries = 0;
            navigation.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.0);
        }

        @Override
        public void tick() {
            left--;
            if (!navigation.isDone()) {
                return;
            }
            if (distanceToSqr(Vec3.atBottomCenterOf(spot)) > 6.0) {
                tries++;
                navigation.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.0);
                return;
            }
            entityData.set(LURKING, true);
            setYRot(Mth.approachDegrees(getYRot(), shore.toYRot(), 8.0F));
            yBodyRot = getYRot();
            yHeadRot = getYRot();
            // Los ojos y las narinas quedan afuera.
            double lift = spot.getY() + 0.52 - getY();
            setDeltaMovement(getDeltaMovement().scale(0.5).add(0.0, Mth.clamp(lift * 0.1, -0.04, 0.04), 0.0));
        }

        @Override
        public void stop() {
            entityData.set(LURKING, false);
            navigation.stop();
        }
    }

    /** El salto desde el agua. */
    private class LungeGoal extends Goal {
        private int ticks;
        private int again;
        private Vec3 course = Vec3.ZERO;

        LungeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            return tickCount > again && held == null && target != null && isInWater() && distanceToSqr(target) < 36.0 && (!wet(target) || hasLineOfSight(target));
        }

        @Override
        public boolean canContinueToUse() {
            return ticks < 22 && held == null && getTarget() != null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            navigation.stop();
            Vec3 way = getTarget().position().subtract(position());
            Vec3 flat = way.multiply(1.0, 0.0, 1.0).normalize();
            course = flat;
            setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F);
            yBodyRot = getYRot();
            setDeltaMovement(flat.x * 0.65, Mth.clamp(0.24 + way.y * 0.16, -0.2, 0.7), flat.z * 0.65);
            hasImpulse = true;
            triggerAnim("action", "attack");
            playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 1.0F, 0.7F);
        }

        @Override
        public void tick() {
            ticks++;
            // El envión sigue mientras sube: así pasa por encima del borde de la orilla en vez de chocar contra él.
            if (ticks < 14) {
                setDeltaMovement(course.x * 0.5, getDeltaMovement().y, course.z * 0.5);
            }
            LivingEntity target = getTarget();
            if (target != null && getBoundingBox().inflate(0.8, 0.5, 0.8).intersects(target.getBoundingBox())) {
                doHurtTarget(target);
            }
        }

        @Override
        public void stop() {
            again = tickCount + 40;
        }
    }

    /** Se lleva la presa a lo hondo. */
    private class DragGoal extends Goal {
        private int ticks;
        private BlockPos deep;

        DragGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return held != null;
        }

        @Override
        public boolean canContinueToUse() {
            return held != null && held.isAlive() && held.level() == level() && ticks < 90 && beaten < LET_GO && distanceToSqr(held) < 30.0;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            ticks = 0;
            deep = null;
            for (int i = 0; i < 60; i++) {
                BlockPos pos = blockPosition().offset(random.nextInt(19) - 9, 1, random.nextInt(19) - 9);
                for (int down = 0; down < 10 && !level().getFluidState(pos.below()).isEmpty(); down++) {
                    pos = pos.below();
                }
                if (level().getFluidState(pos).is(FluidTags.WATER) && (deep == null || pos.getY() < deep.getY())) {
                    deep = pos;
                }
            }
        }

        @Override
        public void tick() {
            if (held == null) {
                return;
            }
            // Recién cuando está en el agua puede enfilar para lo hondo.
            if (deep != null && isInWater() && ticks % 10 == 0 && navigation == water && water.isDone()) {
                water.moveTo(deep.getX() + 0.5, deep.getY() + 0.5, deep.getZ() + 0.5, 1.3);
            }
            ticks++;
            Vec3 mouth = position().add(Vec3.directionFromRotation(0.0F, getYRot()).scale(1.2));
            Vec3 pull = mouth.subtract(held.position()).scale(0.3);
            held.setDeltaMovement(pull.length() > 0.5 ? pull.normalize().scale(0.5) : pull);
            held.hurtMarked = true;
            held.fallDistance = 0.0F;
            if (ticks % 20 == 0) {
                held.hurt(damageSources().mobAttack(Pholiderpeton.this), 2.0F);
                playSound(SoundEvents.PLAYER_SPLASH, 0.8F, 0.6F);
            }
        }

        @Override
        public void stop() {
            release();
        }
    }
}
