package io.github.yol17.finalera.network;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.StationBlock;
import io.github.yol17.finalera.ship.Craft;
import io.github.yol17.finalera.ship.Interior;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Del cliente al servidor: "hacé esta receta en esta forja". */
public record CraftPayload(BlockPos station, int craft) implements CustomPacketPayload {
    public static final Type<CraftPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "craft"));
    public static final StreamCodec<ByteBuf, CraftPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, CraftPayload::station,
            ByteBufCodecs.VAR_INT, CraftPayload::craft, CraftPayload::new);

    @Override
    public Type<CraftPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, CraftPayload::handle);
    }

    private static void handle(CraftPayload payload, IPayloadContext context) {
        Player player = context.player();
        if (payload.craft < 0 || payload.craft >= Craft.all().size() || !player.canInteractWithBlock(payload.station, 4.0)
                || !(player.level().getBlockState(payload.station).getBlock() instanceof StationBlock station)) {
            return;
        }
        Craft craft = Craft.all().get(payload.craft);
        if (craft.room() == station.room && Interior.stage(player.level(), payload.station, station.room) >= craft.stage() && craft.perform(player)) {
            player.level().playSound(null, payload.station, craft.trait() != null ? SoundEvents.BREWING_STAND_BREW : SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 1.0F, 0.9F);
        }
        Craft.tell(player);
    }
}
