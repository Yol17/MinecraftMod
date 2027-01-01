package io.github.yol17.finalera.network;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.client.StormCloud;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Del servidor al cliente: dónde está la ruina, si ya se armó y si ese jugador todavía no cayó nunca. */
public record RuinPayload(BlockPos place, boolean built, boolean fresh) implements CustomPacketPayload {
    public static final Type<RuinPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "ruin"));
    public static final StreamCodec<ByteBuf, RuinPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, RuinPayload::place,
            ByteBufCodecs.BOOL, RuinPayload::built, ByteBufCodecs.BOOL, RuinPayload::fresh, RuinPayload::new);

    @Override
    public Type<RuinPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (payload, context) -> StormCloud.receive(payload));
    }
}
