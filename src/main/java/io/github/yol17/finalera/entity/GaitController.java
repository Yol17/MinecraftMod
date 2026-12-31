package io.github.yol17.finalera.entity;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;

/**
 * Controlador para marchas cuya velocidad cambia todo el tiempo. El de GeckoLib multiplica el tiempo total por la
 * velocidad, y cada cambio hace saltar la pose; este va sumando de a poco. También corrige que los sonidos se
 * adelanten lo que dura la transición.
 */
public class GaitController<T extends GeoAnimatable> extends AnimationController<T> {
    /** Ticks que tarda en pasar de una animación a otra. */
    protected int blend;
    protected double phase;
    private double last;

    public GaitController(T animatable, String name, int blend, AnimationStateHandler<T> handler) {
        super(animatable, name, blend, handler);
        this.blend = blend;
    }

    @Override
    protected double adjustTick(double tick) {
        if (!shouldResetTick) {
            phase += Math.max(tick - last, 0.0) * (animationState == State.TRANSITIONING ? 1.0 : getAnimationSpeed());
            last = tick;
            return phase;
        }
        last = tick;
        shouldResetTick = false;
        double length = currentAnimation == null ? 0.0 : currentAnimation.animation().length();
        // Al cerrar una vuelta se conserva lo que sobró, para que no haya un tironcito.
        phase = animationState == State.RUNNING && length > 0.0 && phase >= length ? (phase - length) % length : 0.0;
        return phase;
    }

    @Override
    protected PlayState handleAnimationState(AnimationState<T> state) {
        PlayState result = super.handleAnimationState(state);
        transitionLength = animationState == State.RUNNING ? 0 : blend;
        return result;
    }
}
