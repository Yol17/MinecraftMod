package io.github.yol17.finalera.gas;

import com.mojang.serialization.Codec;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModTags;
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
 * Recuerda qué rocas puso un jugador, para que ni las explosiones ni los derrumbes las toquen. Solo anota las que se podrían romper
 * ({@code #finalera:crumbles}): todo lo demás ya está a salvo.
 */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class PlayerBuilt {
    public static final Codec<LongOpenHashSet> CODEC = Codec.LONG.listOf().xmap(LongOpenHashSet::new, List::copyOf);

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (event.getEntity() instanceof Player && event.getLevel() instanceof ServerLevel level && remembers(event.getPlacedBlock())) {
            add(level, event.getPos());
        }
    }

    /** Lo que se confunde con algo natural: la roca, y los troncos y la tierra, que son lo que puede aplastar un árbol al caer. */
    private static boolean remembers(net.minecraft.world.level.block.state.BlockState state) {
        return state.is(ModTags.CRUMBLES) || state.is(ModTags.NATURAL_GROUND) || state.is(ModTags.PAST_GROUND) || state.is(net.minecraft.tags.BlockTags.LOGS) || state.is(net.minecraft.tags.BlockTags.LEAVES);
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
