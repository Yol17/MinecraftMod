package io.github.yol17.finalera.network;

import io.github.yol17.finalera.FinalEra;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Del servidor al cliente: con qué número se hizo el relieve de la época. Con eso el cliente sabe dónde está la cordillera, aunque no la haya cargado. */
public record ReliefPayload(boolean dry, long seed, boolean first) implements CustomPacketPayload {
    public static final Type<ReliefPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "relief"));
    public static final StreamCodec<ByteBuf, ReliefPayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, ReliefPayload::dry, ByteBufCodecs.VAR_LONG, ReliefPayload::seed, ByteBufCodecs.BOOL, ReliefPayload::first, ReliefPayload::new);
    /** Lo pone el cliente al arrancar. */
    public static java.util.function.Consumer<ReliefPayload> listener = payload -> { };

    @Override
    public Type<ReliefPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, CODEC, (payload, context) -> listener.accept(payload));
    }
}
