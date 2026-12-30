package io.github.yol17.finalera.network;

import io.github.yol17.finalera.FinalEra;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Del servidor al cliente: "hay un titán cerca". Se repite mientras siga cerca; con eso el cliente oscurece el aire, calla a los animales y hace el humo. */
public record ArenaMoodPayload(int titan, BlockPos center, List<BlockPos> smokes) implements CustomPacketPayload {
    /** Desde dónde se avisa: el humo se ve antes de que cambie el aire. */
    public static final int RANGE = 260;
    public static final Type<ArenaMoodPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "arena_mood"));
    public static final StreamCodec<ByteBuf, ArenaMoodPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ArenaMoodPayload::titan, BlockPos.STREAM_CODEC, ArenaMoodPayload::center,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list(16)), ArenaMoodPayload::smokes, ArenaMoodPayload::new);
    /** Lo pone el cliente al arrancar. */
    public static java.util.function.Consumer<ArenaMoodPayload> listener = payload -> { };

    @Override
    public Type<ArenaMoodPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (payload, context) -> listener.accept(payload));
    }
}
