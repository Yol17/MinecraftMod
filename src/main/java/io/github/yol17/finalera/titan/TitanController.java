package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.entity.GaitController;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;

/** Mueve a los titanes: cada ataque va pegado al reloj de la pelea, para que el aviso y el golpe se vean cuando son. */
public class TitanController extends GaitController<Titan> {
    public TitanController(Titan titan) {
        super(titan, "body", 4, state -> state.setAndContinue(titan.clip().animation()));
        setAnimationSpeedHandler(owner -> owner.clip().speed());
    }

    @Override
    protected double adjustTick(double tick) {
        boolean enters = shouldResetTick && animationState == State.RUNNING;
        super.adjustTick(tick);
        TitanClip clip = animatable.clip();
        if (clip.clock() >= 0.0 && animationState == State.RUNNING && clip.animation().equals(currentRawAnimation)) {
            // Al arrancar, o si el reloj volvió a empezar, se pone en hora; después corrige de a poco, sin tirones.
            phase = enters || Math.abs(clip.clock() - phase) > 4.0 ? clip.clock() : Mth.lerp(0.3, phase, clip.clock());
        }
        return phase;
    }

    @Override
    protected PlayState handleAnimationState(AnimationState<Titan> state) {
        blend = animatable.clip().blend();
        return super.handleAnimationState(state);
    }
}
