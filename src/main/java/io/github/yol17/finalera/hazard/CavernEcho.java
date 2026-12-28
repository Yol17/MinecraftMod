package io.github.yol17.finalera.hazard;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModSounds;
import io.github.yol17.finalera.world.CaveSite;
import io.github.yol17.finalera.world.CaveSites;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.PaleoMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Cómo suenan las cavernas grandes: gotas con eco, ecos sueltos y, muy cada tanto, un derrumbe lejos. Lo oye solo el que está adentro. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class CavernEcho {
    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity().tickCount % 20 != 0 || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ServerLevel level = player.serverLevel();
        Era era = Era.of(level.dimension());
        if (era == null || !PaleoMap.covers(era)) {
            return;
        }
        CaveSite site = around(level, player.blockPosition().above());
        if (site == null) {
            return;
        }
        RandomSource random = player.getRandom();
        // En el lago gotea más; con el techo abierto, menos.
        if (random.nextFloat() < (site.kind == CaveSite.Kind.LAKE ? 0.5F : site.kind == CaveSite.Kind.SKYLIGHT ? 0.12F : 0.3F)) {
            play(player, ModSounds.CAVERN_DRIP, 5.0 + random.nextInt(12), 0.5F + random.nextFloat() * 0.4F, 0.85F + random.nextFloat() * 0.35F);
        }
        if (random.nextInt(28) == 0) {
            play(player, ModSounds.CAVERN_ECHO, 14.0, 0.7F, 0.85F + random.nextFloat() * 0.3F);
        }
        if (random.nextInt(110) == 0) {
            play(player, ModSounds.CAVERN_RUMBLE, 15.0, 0.9F, 0.85F + random.nextFloat() * 0.25F);
        }
    }

    /** La caverna que lo rodea, o nulo. */
    public static CaveSite around(ServerLevel level, BlockPos pos) {
        for (CaveSite site : CaveSites.touching(level, pos.getX() & ~15, pos.getZ() & ~15)) {
            if (site.kind.isCavern() && site.open(pos.getX(), pos.getY(), pos.getZ())) {
                return site;
            }
        }
        return null;
    }

    private static void play(ServerPlayer player, Holder<SoundEvent> sound, double far, float volume, float pitch) {
        double turn = player.getRandom().nextDouble() * Math.PI * 2.0;
        player.connection.send(new ClientboundSoundPacket(sound, SoundSource.AMBIENT, player.getX() + Math.cos(turn) * far, player.getEyeY() + 2.0, player.getZ() + Math.sin(turn) * far, volume * 1.6F, pitch, player.getRandom().nextLong()));
    }

    private CavernEcho() {
    }
}
