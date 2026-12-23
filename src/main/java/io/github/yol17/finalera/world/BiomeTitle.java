package io.github.yol17.finalera.world;

import io.github.yol17.finalera.FinalEra;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Al entrar a otro bioma del pasado, dice dónde estás y hace cuánto fue. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class BiomeTitle {
    private static final int EVERY = 60;
    private static final Map<ServerPlayer, ResourceKey<Biome>> LAST = new WeakHashMap<>();

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % EVERY != 0) {
            return;
        }
        if (Era.of(player.level().dimension()) == null) {
            LAST.remove(player);
            return;
        }
        player.level().getBiome(player.blockPosition()).unwrapKey().filter(ModBiomes.LAND::contains).ifPresent(biome -> {
            if (LAST.put(player, biome) != biome) {
                player.displayClientMessage(Component.translatable("message.finalera.biome." + biome.location().getPath()), true);
            }
        });
    }

    private BiomeTitle() {
    }
}
