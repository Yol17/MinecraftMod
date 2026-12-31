package io.github.yol17.finalera.titan;

import java.util.HashMap;
import java.util.Map;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * Qué animación va en este momento. "clock" es en qué tick de la animación tiene que estar, así el golpe se ve cuando el juego lo hace; negativo si va
 * a su aire. "speed" es a qué velocidad corre entonces, y "blend" los ticks que tarda en llegar desde la anterior.
 */
public record TitanClip(RawAnimation animation, double clock, double speed, int blend) {
    private static final Map<String, RawAnimation> LOOPS = new HashMap<>();
    private static final Map<String, RawAnimation> ONCE = new HashMap<>();

    public static TitanClip loop(String name, double speed, int blend) {
        return new TitanClip(LOOPS.computeIfAbsent(name, key -> RawAnimation.begin().thenLoop(key)), -1.0, speed, blend);
    }

    public static TitanClip loop(String name) {
        return loop(name, 1.0, 4);
    }

    /** Se queda en el último cuadro. */
    public static TitanClip once(String name, double clock, int blend) {
        return new TitanClip(ONCE.computeIfAbsent(name, key -> RawAnimation.begin().thenPlayAndHold(key)), clock, 1.0, blend);
    }

    /** Se repite, pero cada vuelta empieza cuando lo dice el reloj. */
    public static TitanClip beat(String name, double clock, int blend) {
        return new TitanClip(LOOPS.computeIfAbsent(name, key -> RawAnimation.begin().thenLoop(key)), clock, 1.0, blend);
    }

    /** El golpe de la animación cae en "drawn" y el del juego en "real": hasta ahí se estira, y después sigue a su velocidad. */
    public static double hit(double time, double real, double drawn) {
        return time < real ? time * drawn / real : drawn + time - real;
    }
}
