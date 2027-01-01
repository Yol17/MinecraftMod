package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModSounds;
import io.github.yol17.finalera.registry.ModTags;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Depredador solitario. Embiste en línea recta y dobla mal: si choca de lleno contra algo, queda aturdido. */
public class Carnotaurus extends Dinosaur implements PlayerRideableJumping, GeoEntity {
    public static final int CHARGE_TICKS = 36;
    public static final int STUN_TICKS = 100;
    private static final int CHARGE_COOLDOWN = 140;
    private static final int RIDER_CHARGE_TICKS = 16;
    private static final int RIDER_COOLDOWN = 60;
    private static final double CHARGE_SPEED = 0.62;
    /** Cuánto se corre como mucho, en bloques, para no engancharse con un tronco. */
    private static final double MAX_DODGE = 0.95;

    /** Bloques por tick que avanza un adulto con cada animación a velocidad normal. Los calcula tools/cretacico.py. */
    public static final double WALK_PACE = 46.72 * Species.CARNOTAURUS.modelScale / 320.0;
    public static final double RUN_PACE = 143.88 * Species.CARNOTAURUS.modelScale / 320.0;
    public static final double CHARGE_PACE = 277.24 * Species.CARNOTAURUS.modelScale / 320.0;
    /** Ticks entre que empieza a morder y que cierra la boca. */
    private static final int BITE_DELAY = 6;
    private static final int ROAR_DELAY = 9;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation RUN = RawAnimation.begin().thenLoop("run");
    private static final RawAnimation CHARGE = RawAnimation.begin().thenLoop("charge");
    private static final RawAnimation WARN = RawAnimation.begin().thenPlay("roar").thenLoop("threat");
    private static final RawAnimation WINDUP = RawAnimation.begin().thenPlayAndHold("windup");
    private static final RawAnimation STUN = RawAnimation.begin().thenPlay("stun_hit").thenLoop("stun");
    private static final RawAnimation SLEEP = RawAnimation.begin().thenPlay("lie").thenLoop("sleep");
    private static final RawAnimation SIT = RawAnimation.begin().thenLoop("sit");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
    private static final RawAnimation BITE = RawAnimation.begin().thenPlay("bite");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    /** Solo en el cliente: velocidad real suavizada, si corre, y cuándo se lo dibujó por última vez. */
    private double pace;
    private boolean running;
    private int lastDrawn;
    private double unseenSteps;

    private int roarDelay;
    private int chargeTicks;
    private float chargeYaw;
    private int chargeCooldown;
    private int stunTicks;
    private int riderCharge;
    private int riddenTicks;

    public Carnotaurus(EntityType<? extends Carnotaurus> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.MOVEMENT_SPEED, 0.27)
                .add(Attributes.ATTACK_DAMAGE, 9.0).add(Attributes.ATTACK_KNOCKBACK, 0.8)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.7).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FOLLOW_RANGE, 32.0);
    }

    @Override
    public Species species() {
        return Species.CARNOTAURUS;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ModTags.CARNOTAURUS_FOOD;
    }

    @Override
    protected double fullHealth() {
        return 60.0;
    }

    @Override
    protected boolean isMountSpecies() {
        return true;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new ChargeGoal());
        goalSelector.addGoal(3, new BiteGoal());
        goalSelector.addGoal(4, new WarnGoal(14.0));
        goalSelector.addGoal(5, new BreedGoal(this, 1.0));
        goalSelector.addGoal(6, new FollowGoal(1.3, 11.0F, 5.0F));
        // Solitario: mantiene lejos a los otros de su especie.
        goalSelector.addGoal(7, new PersonalSpaceGoal(18.0, 1.1));
        goalSelector.addGoal(7, new SleepGoal());
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 12.0F));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, Animal.class, 20, true, false, this::isPrey));
    }

    /** Con hambre caza animales más chicos, aunque sea un clon bien criado: el instinto no se apaga. */
    private boolean isPrey(LivingEntity target) {
        return getFood() < 50 && !isBaby() && !isOrderedToSit() && !(target instanceof Carnotaurus)
                && target.getBbWidth() < 1.5F && !isFamily(target);
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim) {
        setFood(getFood() + 60);
        heal(8.0F);
        playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.6F);
        return super.killedEntity(level, victim);
    }

    /** El hocico llega más lejos que el cuerpo. */
    @Override
    protected AABB getAttackBoundingBox() {
        return super.getAttackBoundingBox().inflate(1.55, 0.0, 1.55);
    }

    /** La caja de choque es angosta para que pase entre los árboles; para apuntarle con el mouse es más ancha. */
    @Override
    public float getPickRadius() {
        return 0.35F * getAgeScale();
    }

    /** La cola y el hocico salen de la caja: que no desaparezca cuando solo se ve una punta. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(3.0 * getAgeScale());
    }

    /** El rugido suena cuando abre la boca, no cuando toma aire. */
    @Override
    protected void playWarningSound() {
        if (getAction() == Action.WARN) {
            roarDelay = ROAR_DELAY;
        } else {
            super.playWarningSound();
        }
    }

    /** Muerde con anticipación: el daño llega cuando cierra la boca, y se puede esquivar. */
    private class BiteGoal extends MeleeAttackGoal {
        private int strike;

        BiteGoal() {
            super(Carnotaurus.this, 1.3, true);
        }

        @Override
        public void start() {
            super.start();
            strike = 0;
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target) {
            if (strike > 0) {
                if (--strike == 0 && isWithinMeleeAttackRange(target) && hasLineOfSight(target)) {
                    doHurtTarget(target);
                }
            } else if (canPerformAttack(target)) {
                resetAttackCooldown();
                strike = BITE_DELAY;
                triggerAnim("bite", "bite");
            }
        }
    }

    // --- animación ---

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new GaitController<>(this, "body", 6, this::chooseAnimation).setAnimationSpeedHandler(Carnotaurus::animationSpeed)
                .setSoundKeyframeHandler(event -> animationSound(event.getKeyframeData().getSound())));
        controllers.add(new GaitController<>(this, "bite", 1, state -> PlayState.STOP).triggerableAnim("bite", BITE)
                .setSoundKeyframeHandler(event -> animationSound(event.getKeyframeData().getSound())));
    }

    private PlayState chooseAnimation(AnimationState<Carnotaurus> state) {
        lastDrawn = tickCount;
        return state.setAndContinue(switch (getAction()) {
            case SLEEP -> isDeadOrDying() ? DEATH : SLEEP;
            case WARN -> isDeadOrDying() ? DEATH : WARN;
            case WINDUP -> isDeadOrDying() ? DEATH : WINDUP;
            case STUN -> isDeadOrDying() ? DEATH : STUN;
            case CHARGE -> isDeadOrDying() ? DEATH : CHARGE;
            default -> isDeadOrDying() ? DEATH : isInSittingPose() ? SIT : pace < 0.015 * bodyScale() ? IDLE : running ? RUN : WALK;
        });
    }

    /** Para dibujarlo caminando en el lugar, a esa velocidad. */
    public void parade(double speed) {
        pace = speed;
        running = false;
    }

    private double bodyScale() {
        return getAgeScale() * getScale();
    }

    /** Las patas van a la velocidad a la que se mueve de verdad, así no patinan. */
    private double animationSpeed() {
        RawAnimation current = getAnimatableInstanceCache().getManagerForId(getId()).getAnimationControllers().get("body").getCurrentRawAnimation();
        double natural = current == WALK ? WALK_PACE : current == RUN ? RUN_PACE : current == CHARGE ? CHARGE_PACE : 0.0;
        return natural == 0.0 ? 1.0 : Mth.clamp(pace / (natural * bodyScale()), 0.35, 2.2);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) {
            return;
        }
        double moved = Math.hypot(getX() - xo, getZ() - zo);
        pace += (moved - pace) * 0.35;
        running = pace > (running ? 1.5 : 1.8) * WALK_PACE * bodyScale();
        // Si nadie lo está mirando no hay animación que marque las pisadas, pero se tienen que oír igual.
        if (tickCount - lastDrawn > 4 && onGround()) {
            unseenSteps += moved / ((running ? 1.9 : 1.2) * bodyScale());
            if (unseenSteps >= 1.0) {
                unseenSteps = 0.0;
                animationSound("step");
            }
        }
    }

    /** Las pisadas las marca la animación. */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }

    private void animationSound(String name) {
        float size = (float) bodyScale();
        float pitch = (1.35F - 0.45F * size) * (0.94F + random.nextFloat() * 0.12F);
        switch (name) {
            case "step" -> {
                localSound(getBlockStateOn().getSoundType().getStepSound(), 0.35F * size, 0.7F * pitch);
                localSound(SoundEvents.WARDEN_STEP, 0.55F * size * size, pitch);
            }
            case "scrape" -> localSound(getBlockStateOn().getSoundType().getBreakSound(), 0.7F * size, 0.8F * pitch);
            case "snort" -> localSound(ModSounds.CARNOTAURUS_SNORT.get(), 0.7F * size, getVoicePitch());
            case "snap" -> localSound(ModSounds.CARNOTAURUS_SNAP.get(), 0.8F * size, getVoicePitch());
            case "thud" -> localSound(SoundEvents.WARDEN_STEP, size, 0.8F * pitch);
            default -> {
            }
        }
    }

    private void localSound(SoundEvent sound, float volume, float pitch) {
        level().playLocalSound(getX(), getY(), getZ(), sound, getSoundSource(), volume, pitch, false);
    }

    // --- embestida ---

    public boolean isCharging() {
        return chargeTicks > 0;
    }

    public boolean isStunned() {
        return getAction() == Action.STUN;
    }

    /** Sale corriendo hacia ese ángulo y ya no puede corregir. */
    public void startCharge(float yaw) {
        chargeYaw = yaw;
        chargeTicks = CHARGE_TICKS;
        chargeCooldown = CHARGE_COOLDOWN;
        navigation.stop();
        setAction(Action.CHARGE);
        playSound(ModSounds.CARNOTAURUS_ROAR.get(), 1.8F, getVoicePitch() * 1.1F);
    }

    private void stun() {
        chargeTicks = 0;
        stunTicks = STUN_TICKS;
        setDeltaMovement(getDeltaMovement().multiply(0.0, 1.0, 0.0));
        navigation.stop();
        setTarget(null);
        setAction(Action.STUN);
        playSound(ModSounds.CARNOTAURUS_STUNNED.get(), 1.4F, getVoicePitch());
    }

    /** Aturdido no piensa ni se mueve. */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || isStunned();
    }

    @Override
    public void aiStep() {
        if (chargeCooldown > 0) {
            chargeCooldown--;
        }
        if (level() instanceof ServerLevel server) {
            if (roarDelay > 0 && --roarDelay == 0 && getAction() == Action.WARN) {
                playSound(ModSounds.CARNOTAURUS_ROAR.get(), 2.5F, getVoicePitch());
            }
            if (stunTicks > 0) {
                if (stunTicks % 10 == 0) {
                    Vec3 head = position().add(Vec3.directionFromRotation(0.0F, yBodyRot).scale(1.4));
                    server.sendParticles(ParticleTypes.CRIT, head.x, getY() + getBbHeight(), head.z, 6, 0.4, 0.2, 0.4, 0.05);
                }
                if (--stunTicks == 0) {
                    setAction(Action.NONE);
                }
            } else if (isStunned()) {
                setAction(Action.NONE);
            }
            if (chargeTicks > 0) {
                setYRot(chargeYaw);
                yBodyRot = yHeadRot = chargeYaw;
                clearPath(chargeYaw);
                Vec3 push = steer(chargeYaw, CHARGE_SPEED);
                setDeltaMovement(push.x, getDeltaMovement().y, push.z);
            }
        }
        Vec3 before = position();
        super.aiStep();
        if (!level().isClientSide && horizontalCollision && !isBaby()) {
            breakLeaves(getBoundingBox().inflate(0.3, 0.0, 0.3));
        }
        if (!level().isClientSide && chargeTicks > 0) {
            trample();
            // Un roce no lo frena: queda aturdido solo si el golpe lo paró de verdad.
            double advance = position().subtract(before).dot(Vec3.directionFromRotation(0.0F, chargeYaw));
            if (horizontalCollision && advance < CHARGE_SPEED * 0.4 && chargeTicks < CHARGE_TICKS - 1 && !hop()) {
                stun();
            } else if (--chargeTicks == 0) {
                setAction(Action.NONE);
            }
        }
    }

    /** Si lo que lo frenó es un escalón del terreno, lo salta en vez de estrellarse. */
    private boolean hop() {
        if (isBlocked(getBoundingBox().move(Vec3.directionFromRotation(0.0F, chargeYaw).scale(0.6)))) {
            return false;
        }
        setDeltaMovement(getDeltaMovement().x, 0.5, getDeltaMovement().z);
        return true;
    }

    /** Embistiendo atraviesa el follaje. */
    protected void clearPath(float yaw) {
        AABB body = getBoundingBox();
        breakLeaves(body.setMaxY(body.maxY + (isVehicle() ? 1.6 : 0.0)).expandTowards(Vec3.directionFromRotation(0.0F, yaw).scale(2.5)).inflate(0.2, 0.0, 0.2));
    }

    /** Solo hojas que crecieron solas: las que puso un jugador no las toca. */
    private void breakLeaves(AABB area) {
        if (!EventHooks.canEntityGrief(level(), this)) {
            return;
        }
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(area.minX, area.minY, area.minZ), BlockPos.containing(area.maxX, area.maxY, area.maxZ))) {
            if (isBrittle(level().getBlockState(pos))) {
                level().destroyBlock(pos, false, this);
            }
        }
    }

    private static boolean isBrittle(BlockState state) {
        return state.is(BlockTags.LEAVES) && !(state.hasProperty(LeavesBlock.PERSISTENT) && state.getValue(LeavesBlock.PERSISTENT));
    }

    /** Sigue derecho, pero si va a rozar un tronco se corre lo justo para pasar. De lleno no lo esquiva. */
    protected Vec3 steer(float yaw, double speed) {
        Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
        Vec3 side = Vec3.directionFromRotation(0.0F, yaw + 90.0F);
        for (double shift = 0.0; shift < MAX_DODGE; shift += 0.1) {
            for (int sign = 1; sign >= -1; sign -= 2) {
                if (isOpen(forward, side.scale(shift * sign))) {
                    return forward.scale(speed).add(side.scale(sign * Math.min(shift, 0.3)));
                }
            }
        }
        return forward.scale(speed);
    }

    private boolean isOpen(Vec3 forward, Vec3 shift) {
        for (double ahead = 0.7; ahead < 2.3; ahead += 0.5) {
            if (isBlocked(getBoundingBox().move(forward.scale(ahead)).move(shift))) {
                return false;
            }
        }
        return true;
    }

    /** Si hay algo que no pueda ni saltar (hasta dos bloques) ni romper. */
    private boolean isBlocked(AABB body) {
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(body.minX, body.minY + 2.1, body.minZ), BlockPos.containing(body.maxX, body.maxY, body.maxZ))) {
            BlockState state = level().getBlockState(pos);
            if (!isBrittle(state) && !state.getCollisionShape(level(), pos).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** No embiste si hay un tronco justo en el medio: primero se acerca y busca otro ángulo. */
    private boolean hasLaneTo(LivingEntity target) {
        Vec3 path = target.position().subtract(position());
        AABB core = getBoundingBox().inflate(-0.45, 0.0, -0.45);
        for (double ahead = 1.0; ahead < path.horizontalDistance() - 1.0; ahead++) {
            if (isBlocked(core.move(path.scale(ahead / path.horizontalDistance())))) {
                return false;
            }
        }
        return true;
    }

    /** Se lleva por delante lo que tenga adelante. */
    private void trample() {
        float damage = (float) getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.4F;
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(1.35, 0.0, 1.35))) {
            if (victim != this && !hasPassenger(victim) && !isFamily(victim) && victim.hurt(damageSources().mobAttack(this), damage)) {
                victim.knockback(1.6, getX() - victim.getX(), getZ() - victim.getZ());
                if (victim.isDeadOrDying()) {
                    setFood(getFood() + 60);
                }
            }
        }
    }

    private class ChargeGoal extends Goal {
        private static final int WINDUP = 18;
        private int windup;

        ChargeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (target == null || isBaby() || chargeCooldown > 0 || !onGround() || !hasLineOfSight(target)) {
                return false;
            }
            double distance = distanceToSqr(target);
            return distance > 42.0 && distance < 400.0 && Math.abs(target.getY() - getY()) < 2.5 && hasLaneTo(target);
        }

        @Override
        public boolean canContinueToUse() {
            return !isStunned() && (isCharging() || windup > 0 && getTarget() != null);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            windup = WINDUP;
            navigation.stop();
            setAction(Action.WINDUP);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (windup > 0 && target != null) {
                getLookControl().setLookAt(target, 40.0F, 30.0F);
                float yaw = (float) (Math.atan2(target.getZ() - getZ(), target.getX() - getX()) * 180.0 / Math.PI) - 90.0F;
                setYRot(yaw);
                yBodyRot = yaw;
                if (--windup == 0) {
                    startCharge(yaw);
                }
            }
        }

        @Override
        public void stop() {
            windup = 0;
            if (getAction() == Action.WINDUP) {
                setAction(Action.NONE);
            }
        }
    }

    // --- montura de guerra: saltar es embestir ---

    @Override
    public boolean canJump() {
        return isRideable() && chargeCooldown == 0;
    }

    @Override
    public void onPlayerJump(int power) {
        beginRiderCharge();
    }

    @Override
    public void handleStartJump(int power) {
        beginRiderCharge();
        setAction(Action.CHARGE);
        playSound(ModSounds.CARNOTAURUS_ROAR.get(), 1.6F, getVoicePitch() * 1.1F);
    }

    @Override
    public void handleStopJump() {
    }

    private void beginRiderCharge() {
        riderCharge = RIDER_CHARGE_TICKS;
        chargeCooldown = RIDER_COOLDOWN;
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        // Espera a que se vaya el cartel de Minecraft que explica cómo bajarse.
        if (!level().isClientSide && ++riddenTicks == 70) {
            player.displayClientMessage(Component.translatable("message.finalera.charge_hint", Component.keybind("key.jump")), true);
        }
        if (riderCharge > 0) {
            riderCharge--;
            if (isControlledByLocalInstance()) {
                Vec3 push = steer(getYRot(), 0.85);
                setDeltaMovement(push.x, getDeltaMovement().y, push.z);
            }
            if (!level().isClientSide) {
                clearPath(getYRot());
                trample();
                if (riderCharge == 0) {
                    setAction(Action.NONE);
                }
            }
        }
    }

    @Override
    protected void removePassenger(net.minecraft.world.entity.Entity passenger) {
        super.removePassenger(passenger);
        riderCharge = 0;
        riddenTicks = 0;
        if (!level().isClientSide && getAction() == Action.CHARGE && chargeTicks == 0) {
            setAction(Action.NONE);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isSleeping() || isStunned() ? null : isBaby() ? ModSounds.CARNOTAURUS_BABY.get() : ModSounds.CARNOTAURUS_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return isBaby() ? ModSounds.CARNOTAURUS_BABY.get() : ModSounds.CARNOTAURUS_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return isBaby() ? ModSounds.CARNOTAURUS_BABY.get() : ModSounds.CARNOTAURUS_DEATH.get();
    }

    @Override
    public float getVoicePitch() {
        // Las grabaciones ya tienen el tono de un adulto; mientras crece suena más agudo.
        return (isBaby() ? 1.0F : 1.3F - 0.3F * getGrowth()) * (0.95F + random.nextFloat() * 0.1F);
    }
}
