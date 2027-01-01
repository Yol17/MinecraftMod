package io.github.yol17.finalera.event;

import java.util.function.Predicate;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/**
 * Lo que un evento le pide a un animal mientras dura.
 *
 * @param place   el lugar al que va, o del que escapa
 * @param away    si escapa de ahí
 * @param speed   cuánto más rápido que caminando
 * @param calm    si mientras tanto no ataca a nadie
 * @param arrived cuándo ya está donde quería
 */
public record Herd(Vec3 place, boolean away, double speed, boolean calm, Predicate<Mob> arrived) {
}
