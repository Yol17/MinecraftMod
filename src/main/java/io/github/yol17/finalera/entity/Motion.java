package io.github.yol17.finalera.entity;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.WaterAnimal;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

/** Lleva la cuenta, en el cliente, de cómo se mueve un animal: a qué velocidad, si trepa y cómo viene doblando el cuerpo. */
public final class Motion {
    private static final Map<String, RawAnimation> LOOPS = new HashMap<>();
    /** Cuántos ticks tarda cada tramo del cuerpo en seguir al anterior. */
    private static final int LAG = 2;

    private final Mob mob;
    private final double stride;
    private final double runStride;
    private final String[] actions;
    private final float[] turns = new float[24];
    private double pace;
    private boolean running;
    private float climb;
    private float climbBefore;
    private boolean started;

    /** stride: bloques por tick que avanza con la animación a velocidad normal. */
    public Motion(Mob mob, double stride, String... actions) {
        this(mob, stride, stride * 2.0, actions);
    }

    /** runStride: lo mismo, pero corriendo. */
    public Motion(Mob mob, double stride, double runStride, String... actions) {
        this.mob = mob;
        this.stride = stride;
        this.runStride = runStride;
        this.actions = actions;
    }

    /** Lo que avanza por tick un animal de tierra con esa velocidad de marcha. */
    public static double land(double speed) {
        return 2.2 * speed * speed;
    }

    public void tick(boolean climbing) {
        double moved = Math.sqrt(mob.distanceToSqr(mob.xo, mob.yo, mob.zo));
        pace += (moved - pace) * 0.3;
        // En la orilla estos bichos pesados no llegan al doble del paso: se los ve correr antes.
        boolean heavy = mob instanceof Wildlife wild && wild.walksAshore() && !mob.isInWater();
        running = pace > stride() * (heavy ? running ? 1.15 : 1.4 : running ? 1.5 : 1.9);
        climbBefore = climb;
        climb = Mth.approach(climb, climbing ? 1.0F : 0.0F, 0.15F);
        if (!started) {
            started = true;
            java.util.Arrays.fill(turns, mob.yBodyRot);
        }
        System.arraycopy(turns, 0, turns, 1, turns.length - 1);
        turns[0] = mob.yBodyRot;
    }

    /** Uno más grande da pasos más largos. */
    private double stride() {
        return stride * mob.getScale();
    }

    /** Bloques por tick, suavizado. */
    public double pace() {
        return pace;
    }

    public float climb(float partialTick) {
        return Mth.lerp(partialTick, climbBefore, climb);
    }

    /** Cuánto se dobla el tramo número "link" (desde 1) respecto del que tiene adelante, en grados. */
    public float bend(int link, float partialTick) {
        float ahead = turn((link - 1) * LAG, partialTick);
        return Mth.clamp(Mth.wrapDegrees(turn(link * LAG, partialTick) - ahead), -28.0F, 28.0F);
    }

    private float turn(int age, float partialTick) {
        int at = Math.min(age, turns.length - 2);
        return Mth.rotLerp(partialTick, turns[at + 1], turns[at]);
    }

    private static RawAnimation loop(String name) {
        return LOOPS.computeIfAbsent(name, key -> key.equals("curl") ? RawAnimation.begin().thenPlayAndHold(key) : RawAnimation.begin().thenLoop(key));
    }

    /** Un animal de agua que anda caminando por la orilla. */
    private static <T extends Mob & Wildlife> boolean ashore(T animal) {
        return animal.walksAshore() && !animal.isInWater();
    }

    /** "swims" y "flies" dicen con qué se mueve cuando no camina. */
    public <T extends Mob & Wildlife> void register(T animal, AnimatableManager.ControllerRegistrar controllers, boolean swims, boolean flies) {
        controllers.add(new GaitController<>(animal, "body", 4, state -> {
            String pose = animal.pose();
            boolean moving = pace > stride() * 0.12;
            if (pose == null || animal.isDeadOrDying()) {
                boolean fish = animal instanceof WaterAnimal && !ashore(animal);
                pose = animal.isDeadOrDying() ? "idle" : flies && !animal.onGround() ? "fly" : ashore(animal) ? running ? "run" : moving ? "walk" : "idle"
                        // El que corre con patas, en el agua apura el nado.
                        : animal.walksAshore() ? moving ? "swim" : "idle"
                        // Un pez fuera del agua coletea aunque no avance.
                        : fish && !animal.isInWater() ? "run" : running ? flies ? "fly" : "run"
                        : swims && animal.isInWater() ? moving ? "swim" : "idle" : moving ? flies ? "fly" : fish ? "swim" : "walk" : "idle";
            }
            return state.setAndContinue(loop(pose));
        }).setAnimationSpeedHandler(owner -> owner.pose() != null || flies || pace < stride() * 0.12 ? 1.0 : Mth.clamp(pace / stride() / (running && (ashore(owner) || !owner.walksAshore()) ? runStride / stride : 1.0), 0.5, 2.2)));
        AnimationController<T> action = new AnimationController<>(animal, "action", 2, state -> PlayState.STOP);
        for (String name : actions) {
            action.triggerableAnim(name, RawAnimation.begin().thenPlay(name));
        }
        controllers.add(action);
    }
}
