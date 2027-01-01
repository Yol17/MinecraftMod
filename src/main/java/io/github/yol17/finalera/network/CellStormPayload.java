package io.github.yol17.finalera.network;

import io.github.yol17.finalera.FinalEra;
import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Del servidor al cliente: dónde está el cerro de los rayos que tiene cerca, y si está despierto. Sin lugar, no hay ninguno. */
public record CellStormPayload(boolean here, BlockPos place, boolean awake) implements CustomPacketPayload {
    public static final Type<CellStormPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "cell_storm"));
    public static final StreamCodec<ByteBuf, CellStormPayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, CellStormPayload::here, BlockPos.STREAM_CODEC, CellStormPayload::place,
            ByteBufCodecs.BOOL, CellStormPayload::awake, CellStormPayload::new);
    /** La pone el cliente. */
    public static Consumer<CellStormPayload> listener = payload -> { };

    @Override
    public Type<CellStormPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (payload, context) -> listener.accept(payload));
    }
}
