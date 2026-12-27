package io.github.yol17.finalera.world;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.VivianiteBlock;
import io.github.yol17.finalera.light.AmberGlow;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Cuánta luz le llega a un lugar, para lo que reacciona a ella: la de los bloques, la del cielo y la del farol de ámbar en la mano.
 */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class CaveLight {
    /** Desde acá la vivianita empieza a oxidarse. */
    public static final int ENOUGH = 7;
    private static final int REACH = 8;

    public static int at(ServerLevel level, BlockPos pos) {
        int still = level.getMaxLocalRawBrightness(pos);
        return still >= ENOUGH ? still : Math.max(still, AmberGlow.brightness(level, pos));
    }

    /** Una vez por segundo, alrededor de cada jugador. Las secciones sin vivianita se saltean sin recorrerlas. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().tickCount % 20 == 0 && event.getEntity().level() instanceof ServerLevel level) {
            expose(level, event.getEntity().blockPosition());
        }
    }

    public static void expose(ServerLevel level, BlockPos center) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int sx = center.getX() - REACH >> 4; sx <= center.getX() + REACH >> 4; sx++) {
            for (int sz = center.getZ() - REACH >> 4; sz <= center.getZ() + REACH >> 4; sz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(sx, sz);
                if (chunk == null) {
                    continue;
                }
                for (int sy = center.getY() - REACH >> 4; sy <= center.getY() + REACH >> 4; sy++) {
                    int index = level.getSectionIndexFromSectionY(sy);
                    if (index < 0 || index >= chunk.getSectionsCount()) {
                        continue;
                    }
                    LevelChunkSection section = chunk.getSection(index);
                    if (section.hasOnlyAir() || !section.maybeHas(CaveLight::fresh)) {
                        continue;
                    }
                    for (int i = 0; i < 4096; i++) {
                        BlockState state = section.getBlockState(i & 15, i >> 8, i >> 4 & 15);
                        if (fresh(state)) {
                            pos.set(SectionPos.sectionToBlockCoord(sx, i & 15), SectionPos.sectionToBlockCoord(sy, i >> 8), SectionPos.sectionToBlockCoord(sz, i >> 4 & 15));
                            if (pos.closerThan(center, REACH) && at(level, pos) >= ENOUGH) {
                                VivianiteBlock.darken(level, pos.immutable(), state);
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean fresh(BlockState state) {
        return state.getBlock() instanceof VivianiteBlock && state.getValue(VivianiteBlock.TONE) < VivianiteBlock.DEEPEST;
    }

    private CaveLight() {
    }
}
