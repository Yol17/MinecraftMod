package io.github.yol17.finalera.network;

import io.github.yol17.finalera.FinalEra;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Del servidor al cliente: cómo se ve el mundo en este momento de un evento, y qué tapa al jugador del viento. Se repite mientras dure. */
public record EventPayload(int look, int cover, float windX, float windZ) implements CustomPacketPayload {
    public static final Type<EventPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "event"));
    public static final StreamCodec<ByteBuf, EventPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, EventPayload::look, ByteBufCodecs.VAR_INT, EventPayload::cover,
            ByteBufCodecs.FLOAT, EventPayload::windX, ByteBufCodecs.FLOAT, EventPayload::windZ, EventPayload::new);
    /** Lo pone el cliente al arrancar. */
    public static java.util.function.Consumer<EventPayload> listener = payload -> { };

    @Override
    public Type<EventPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (payload, context) -> listener.accept(payload));
    }
}
