package io.github.yol17.finalera.hazard;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.CrackedRockBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Quién hace caer la roca floja: el que camina arriba o abajo, y el que pica al lado. Agachado no se la despierta. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class RoofWatch {
    private static final int HIGHEST = 10;

    /** Mira nueve columnas cortas, cuatro veces por segundo: no recorre el chunk. */
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.tickCount % 5 == 0 && player.level() instanceof ServerLevel level && !player.isSpectator() && !player.isSteppingCarefully()) {
            if (player.onGround()) {
                CrackedRockBlock.shake(level, player.getOnPos());
            }
            above(level, player.blockPosition().above(), 0.25F);
        }
    }

    public static void above(ServerLevel level, BlockPos head, float chance) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 1; dy <= HIGHEST; dy++) {
                    BlockState state = level.getBlockState(pos.setWithOffset(head, dx, dy, dz));
                    if (state.is(ModBlocks.CRACKED_ROCK.get()) && level.random.nextFloat() < chance) {
                        CrackedRockBlock.shake(level, pos.immutable());
                    }
                    if (state.blocksMotion()) {
                        break;
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getLevel() instanceof ServerLevel level && !event.getPlayer().isSteppingCarefully()) {
            for (BlockPos near : BlockPos.betweenClosed(event.getPos().offset(-1, -1, -1), event.getPos().offset(1, 1, 1))) {
                if (!near.equals(event.getPos()) && level.getBlockState(near).is(ModBlocks.CRACKED_ROCK.get())) {
                    CrackedRockBlock.shake(level, near.immutable());
                }
            }
        }
    }

    private RoofWatch() {
    }
}
