package io.github.yol17.finalera.event;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.PathfinderMob;

/**
 * Tormenta gigante. Medio minuto de silencio con el cielo verde, y después lluvia cerrada, viento y rayos seguidos. Sigue al jugador: no se sale caminando.
 * Lo que empuja el viento y lo que se ve lo hace el cliente; ver client/EventSky.
 */
public final class GiantStorm extends WorldEvent {
    public static final int HUSH = 600;
    public static final int RAGE = 3600;
    private static final double FIELD = 54.0;

    private final Sky sky = new Sky();
    private Spared spared;
    private int nextBolt = 20;

    GiantStorm() {
        super(EventKind.STORM);
    }

    @Override
    protected boolean prepare(ServerLevel level, BlockPos origin) {
        wind = heading(level.random.nextDouble() * Math.PI * 2.0);
        return true;
    }

    @Override
    protected void step(ServerLevel level) {
        if (spared == null || age % 100 == 0) {
            spared = Spared.of(level);
        }
        if (age % 20 == 0) {
            // Va con el que tiene más cerca.
            level.players().stream().filter(player -> !player.isSpectator()).min(java.util.Comparator.comparingDouble(player -> flat(player.blockPosition())))
                    .ifPresent(player -> center = player.blockPosition());
        }
        if (age < HUSH) {
            return;
        }
        sky.tick(level);
        if (age >= HUSH + RAGE) {
            // No termina con un rayo en camino.
            if (sky.waiting() == 0) {
                finish();
            }
            return;
        }
        if (--nextBolt <= 0) {
            nextBolt = sky.bolt(level, center, 0.0, FIELD, spared) == null ? 4 : 22 + level.random.nextInt(34);
        }
        if (age % 45 == 0) {
            for (ServerPlayer player : around(level, FIELD)) {
                if (level.random.nextInt(3) > 0 && !spared.covers(player.blockPosition()) && EventGround.cover(level, player.blockPosition()) == EventGround.Cover.TREES) {
                    sky.branch(level, player.blockPosition());
                }
            }
        }
    }

    /** En el silencio los animales se quedan quietos. */
    @Override
    protected Herd herd(PathfinderMob mob) {
        return age < HUSH ? new Herd(mob.getEyePosition().add(mob.getLookAngle()), false, 1.0, true, any -> true) : null;
    }

    @Override
    protected void write(CompoundTag tag) {
        tag.putInt("Trees", sky.trees);
    }

    @Override
    protected void read(CompoundTag tag) {
        sky.trees = tag.getInt("Trees");
    }

    @Override
    public Look look() {
        return age < HUSH ? Look.HUSH : Look.RAGE;
    }
}
