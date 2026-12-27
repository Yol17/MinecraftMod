package io.github.yol17.finalera.fire;

import io.github.yol17.finalera.world.Era;
import net.minecraft.world.level.Level;

/**
 * Cómo arde cada época. El fuego avanza por turnos: cada llama espera entre delay y delay + jitter ticks, y en su turno prueba con tries lugares
 * a reach bloques o menos.
 *
 * @param speed   de 0 a 1, con qué facilidad prende lo de al lado
 * @param rainOut con qué probabilidad la lluvia apaga una llama en cada turno, a cielo abierto; bajo techo, la cuarta parte
 * @param damp    cuánto queda de speed mientras llueve
 * @param limit   cuántos bloques puede quemar un incendio, y hasta qué distancia llega
 * @param natural lo mismo, si empezó con un rayo o con lava
 * @param rest    cuánto tiene que pasar entre dos incendios naturales, en ticks
 */
public record Climate(int delay, int jitter, int tries, int reach, float speed, float rainOut, float damp, int limit, int radius, int natural, int rest) {
    /** Selva empapada: avanza lento y la lluvia lo apaga. */
    private static final Climate JUNGLE = new Climate(40, 30, 2, 1, 0.4F, 0.5F, 0.3F, 200, 18, 90, 12000);
    /** Clima seco: corre, y la llovizna de las tormentas apenas lo frena. */
    private static final Climate DRY = new Climate(14, 10, 4, 2, 0.9F, 0.06F, 0.7F, 450, 30, 220, 6000);
    private static final Climate MILD = new Climate(28, 14, 3, 1, 0.6F, 0.25F, 0.4F, 260, 24, 130, 12000);

    public static Climate of(Level level) {
        Era era = Era.of(level.dimension());
        return era == Era.PANTANO ? JUNGLE : era == Era.QUEMADO ? DRY : MILD;
    }
}
