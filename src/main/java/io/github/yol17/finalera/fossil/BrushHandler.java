package io.github.yol17.finalera.fossil;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;

/** Conecta el pincel de Minecraft con los bloques por capas. */
public final class BrushHandler {
    private static final int TICKS_PER_LAYER = 10;

    public static void onUseTick(LivingEntityUseItemEvent.Tick event) {
        if (!(event.getEntity() instanceof Player player) || !(player.level() instanceof ServerLevel level)
                || !(event.getItem().getItem() instanceof BrushItem) || event.getDuration() % TICKS_PER_LAYER != 5) {
            return;
        }
        HitResult hit = player.pick(player.blockInteractionRange(), 0.0F, false);
        if (hit.getType() == HitResult.Type.BLOCK && brush(level, ((BlockHitResult) hit).getBlockPos())) {
            event.getItem().hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
        }
    }

    public static boolean brush(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof LayeredDig dig && dig.brushLayer(state, level, pos);
    }

    private BrushHandler() {
    }
}
