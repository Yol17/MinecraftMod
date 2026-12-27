package io.github.yol17.finalera.light;

import io.github.yol17.finalera.registry.ModPois;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

/**
 * Si a un bloque le llega la luz de un farol de ámbar, puesto o en la mano de alguien. Otras luces no cuentan.
 * Es para bloques que reaccionan a esa luz, como el mineral que se pone azul: {@code AmberGlow.isLit(level, pos)}.
 * Los faroles puestos los lleva anotados el juego, así que no hay que recorrer los bloques de alrededor.
 */
public final class AmberGlow {
    public static boolean isLit(ServerLevel level, BlockPos pos) {
        return brightness(level, pos) > 0;
    }

    /** De 0 a 15, como la luz del juego: pierde uno por bloque. Lo que tapa la vista tapa la luz. */
    public static int brightness(ServerLevel level, BlockPos pos) {
        int best = 0;
        for (PoiRecord record : level.getPoiManager().getInRange(type -> type.is(ModPois.AMBER_LANTERN.getKey()), pos, HeldLight.LANTERN, PoiManager.Occupancy.ANY).toList()) {
            best = Math.max(best, reaching(level, record.getPos(), pos, best));
        }
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && HeldLight.holdsLantern(player)) {
                best = Math.max(best, reaching(level, BlockPos.containing(player.getEyePosition()), pos, best));
            }
        }
        return best;
    }

    private static int reaching(ServerLevel level, BlockPos source, BlockPos pos, int best) {
        int light = HeldLight.LANTERN - source.distManhattan(pos);
        return light > best && sees(level, source, pos) ? light : 0;
    }

    /** Un bloque macizo se ilumina por la cara que da al aire, no por el centro. */
    private static boolean sees(ServerLevel level, BlockPos source, BlockPos pos) {
        if (source.distManhattan(pos) <= 1) {
            return true;
        }
        if (!isWall(level, pos)) {
            return clear(level, source, pos);
        }
        for (Direction side : Direction.values()) {
            BlockPos face = pos.relative(side);
            if (!isWall(level, face) && clear(level, source, face)) {
                return true;
            }
        }
        return false;
    }

    private static boolean clear(ServerLevel level, BlockPos source, BlockPos target) {
        return BlockGetter.<Boolean, ServerLevel>traverseBlocks(Vec3.atCenterOf(source), Vec3.atCenterOf(target), level,
                (world, step) -> !step.equals(source) && !step.equals(target) && isWall(world, step) ? Boolean.FALSE : null, world -> Boolean.TRUE);
    }

    private static boolean isWall(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).isSolidRender(level, pos);
    }

    private AmberGlow() {
    }
}
