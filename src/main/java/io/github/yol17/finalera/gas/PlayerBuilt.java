package io.github.yol17.finalera.gas;

import com.mojang.serialization.Codec;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModTags;
import io.github.yol17.finalera.world.Era;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Recuerda qué bloques puso un jugador, para que ni las explosiones, ni los derrumbes, ni los eventos del mundo los toquen. En el Carbonífero
 * anota todos; en los demás lados, solo los que se podrían romper ({@code #finalera:crumbles}).
 */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class PlayerBuilt {
    public static final Codec<LongOpenHashSet> CODEC = Codec.LONG.listOf().xmap(LongOpenHashSet::new, List::copyOf);

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player && event.getLevel() instanceof ServerLevel level && (hasEvents(level) || event.getPlacedBlock().is(ModTags.CRUMBLES))) {
            add(level, event.getPos());
            // Una puerta o una cama ponen más de un bloque.
            if (event instanceof BlockEvent.EntityMultiPlaceEvent many) {
                many.getReplacedBlockSnapshots().forEach(one -> add(level, one.getPos()));
            }
        }
    }

    /** Los eventos del mundo son solo del Carbonífero, y ahí importa todo lo que se construyó. */
    private static boolean hasEvents(ServerLevel level) {
        Era era = Era.of(level.dimension());
        return era == Era.PANTANO || era == Era.QUEMADO;
    }

    public static void add(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        LongOpenHashSet built = chunk.getData(ModAttachments.PLAYER_BUILT);
        built.add(pos.asLong());
        chunk.setData(ModAttachments.PLAYER_BUILT, built);
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelChunk chunk = level.getChunkAt(event.getPos());
            if (isBuilt(level, event.getPos())) {
                LongOpenHashSet built = chunk.getData(ModAttachments.PLAYER_BUILT);
                built.remove(event.getPos().asLong());
                chunk.setData(ModAttachments.PLAYER_BUILT, built);
            }
        }
    }

    public static boolean isBuilt(ServerLevel level, BlockPos pos) {
        LevelChunk chunk = level.getChunkAt(pos);
        return chunk.hasData(ModAttachments.PLAYER_BUILT) && chunk.getData(ModAttachments.PLAYER_BUILT).contains(pos.asLong());
    }

    private PlayerBuilt() {
    }
}
