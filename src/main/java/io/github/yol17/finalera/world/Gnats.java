package io.github.yol17.finalera.world;

import io.github.yol17.finalera.registry.ModParticles;
import io.github.yol17.finalera.world.relief.Relief;
import io.github.yol17.finalera.world.relief.Spot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Las nubes de insectos sobre el agua, al atardecer. Cada una tiene su lugar fijo; se miran unos pocos lugares alrededor del jugador, dos veces por segundo. */
public final class Gnats {
    private static final int CELL = 18;

    public static boolean isDusk(long time) {
        long hour = Math.floorMod(time, 24000L);
        return hour > 11200L && hour < 13900L;
    }

    /** Dónde queda la nube de ese casillero, o nulo. */
    public static BlockPos cloud(ServerLevel level, Relief relief, int i, int j) {
        long mix = (relief.seed() ^ i * 341873128712L ^ j * 132897987541L) * 0xBF58476D1CE4E5B9L;
        mix ^= mix >>> 31;
        if (Math.floorMod(mix, 10L) >= 4L) {
            return null;
        }
        int x = i * CELL + (int) Math.floorMod(mix >>> 8, (long) CELL);
        int z = j * CELL + (int) Math.floorMod(mix >>> 20, (long) CELL);
        Spot spot = relief.at(x, z);
        if (spot.water == 0 || spot.coast < -12.0 || spot.base > 110.0) {
            return null;
        }
        for (TitanField field : TitanSites.fields(level)) {
            if (field.far(x, z) < field.end() + 6.0) {
                return null;
            }
        }
        return new BlockPos(x, spot.water, z);
    }

    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0 || !isDusk(player.level().getDayTime()) || player.level().isRaining()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Era era = Era.of(level.dimension());
        Relief relief = era == null || !PaleoMap.covers(era) ? null : ReliefTerrain.of(level);
        if (relief == null) {
            return;
        }
        int pi = Math.floorDiv(player.getBlockX(), CELL);
        int pj = Math.floorDiv(player.getBlockZ(), CELL);
        for (int i = pi - 1; i <= pi + 1; i++) {
            for (int j = pj - 1; j <= pj + 1; j++) {
                BlockPos pos = cloud(level, relief, i, j);
                if (pos != null && Math.abs(pos.getY() - player.getY()) < 20.0 && level.isLoaded(pos) && level.getBlockState(pos.below()).is(Blocks.WATER) && level.isEmptyBlock(pos.above())) {
                    level.sendParticles(player, ModParticles.GNAT.get(), false, pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5, 9, 0.75, 0.55, 0.75, 0.0);
                }
            }
        }
    }

    private Gnats() {
    }
}
