package io.github.yol17.finalera.entity;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Un dinosaurio que elige su animación según lo que está haciendo. El Carnotaurus tiene la suya aparte. */
public abstract class AnimatedDinosaur extends Dinosaur implements GeoEntity {
    private static final Map<String, RawAnimation> LOOPS = new HashMap<>();
    private static final RawAnimation SLEEP = RawAnimation.begin().thenPlay("lie").thenLoop("sleep");
    private static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private final Motion motion;
    private final double walkPace;
    private final double runPace;
    private final List<String> extras;
    private boolean running;

    /** walkPace y runPace: bloques por tick que avanza un adulto con cada animación a velocidad normal. Los calcula tools/cretacico.py. */
    protected AnimatedDinosaur(EntityType<? extends AnimatedDinosaur> type, Level level, double walkPace, double runPace, String... extras) {
        super(type, level);
        this.walkPace = walkPace;
        this.runPace = runPace;
        this.extras = Arrays.asList(extras);
        motion = new Motion(this, walkPace);
    }

    public Motion motion() {
        return motion;
    }

    private double bodyScale() {
        return getAgeScale() * getScale();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            motion.tick(false);
            running = motion.pace() > (running ? 0.8 : 1.0) * Math.sqrt(walkPace * runPace) * bodyScale();
        }
    }

    protected void act(String name) {
        if (!level().isClientSide) {
            triggerAnim("action", name);
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (extras.contains("attack")) {
            act("attack");
        }
        return super.doHurtTarget(target);
    }

    /** El cuello y la cola salen mucho de la caja de choque: sin esto desaparecería al mirarlo de costado. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(6.0 * species().modelScale * getAgeScale());
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }

    private static RawAnimation loop(String name) {
        return LOOPS.computeIfAbsent(name, key -> RawAnimation.begin().thenLoop(key));
    }

    private RawAnimation choose() {
        if (isDeadOrDying()) {
            return DEATH;
        }
        if (isSleeping()) {
            return SLEEP;
        }
        if (getAction() == Action.WARN && extras.contains("warn")) {
            return loop("warn");
        }
        if (getAction() == Action.GRAZE && extras.contains("graze")) {
            return loop("graze");
        }
        if (isInSittingPose()) {
            return loop("sit");
        }
        return loop(motion.pace() < 0.1 * walkPace * bodyScale() ? "idle" : running ? "run" : "walk");
    }

    /** Las patas van a la velocidad a la que se mueve de verdad, así no patinan. */
    private double speed() {
        RawAnimation now = choose();
        double natural = now == loop("walk") ? walkPace : now == loop("run") ? runPace : 0.0;
        return natural == 0.0 ? 1.0 : Mth.clamp(motion.pace() / (natural * bodyScale()), 0.35, 2.2);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new GaitController<>(this, "body", 6, state -> state.setAndContinue(choose())).setAnimationSpeedHandler(AnimatedDinosaur::speed));
        AnimationController<AnimatedDinosaur> action = new AnimationController<>(this, "action", 2, state -> PlayState.STOP);
        for (String name : new String[] {"attack", "alert"}) {
            action.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
        }
        controllers.add(action);
    }
}
