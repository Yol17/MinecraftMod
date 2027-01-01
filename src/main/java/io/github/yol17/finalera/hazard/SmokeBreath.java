package io.github.yol17.finalera.hazard;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.item.MossMaskItem;
import io.github.yol17.finalera.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingBreatheEvent;

/** En el humo del carbón no se puede respirar: se gasta el aire como abajo del agua, y más rápido. Con la máscara de musgo, mucho más despacio. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class SmokeBreath {
    @SubscribeEvent
    public static void onBreathe(LivingBreatheEvent event) {
        if (event.getEntity() instanceof Player player && isInSmoke(player)) {
            event.setCanBreathe(false);
            boolean filtered = MossMaskItem.wears(player);
            event.setConsumeAirAmount(!filtered ? 2 : player.tickCount % MossMaskItem.FILTER == 0 ? 1 : 0);
            if (filtered && !player.level().isClientSide && player.tickCount % MossMaskItem.WEAR == 0) {
                player.getItemBySlot(EquipmentSlot.HEAD).hurtAndBreak(1, player, EquipmentSlot.HEAD);
            }
        }
    }

    public static boolean isInSmoke(Player player) {
        return !player.isCreative() && !player.isSpectator() && player.level().getBlockState(BlockPos.containing(player.getEyePosition())).is(ModBlocks.COAL_SMOKE.get());
    }

    private SmokeBreath() {
    }
}
