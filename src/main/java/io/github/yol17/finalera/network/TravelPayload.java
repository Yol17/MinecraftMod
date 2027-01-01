package io.github.yol17.finalera.network;

import io.github.yol17.finalera.block.entity.DepotMouthBlockEntity;
import io.github.yol17.finalera.ship.Upgrade;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.world.Era;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Del cliente al servidor: "llevame a esta parada", o a casa, o "cargá lo que tengo", sea en la máquina o en la consola de una sala. El servidor vuelve a comprobar todo. */
public record TravelPayload(BlockPos machine, int era) implements CustomPacketPayload {
    public static final int HOME = -1;
    public static final int LOAD = -2;
    public static final Type<TravelPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "travel"));
    public static final StreamCodec<ByteBuf, TravelPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, TravelPayload::machine,
            ByteBufCodecs.VAR_INT, TravelPayload::era, TravelPayload::new);

    @Override
    public Type<TravelPayload> type() {
        return TYPE;
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(TYPE, CODEC, TravelPayload::handle);
    }

    private static void handle(TravelPayload payload, IPayloadContext context) {
        Player player = context.player();
        // El depósito se mejora desde cualquiera de sus bocas; lo demás, de cerca.
        if (payload.era == LOAD && player.level().getBlockEntity(payload.machine) instanceof Upgrade upgrade && (player.canInteractWithBlock(payload.machine, 4.0)
                || upgrade instanceof DepotMouthBlockEntity && player.level().dimension() == Interior.LEVEL && Interior.slot(player.blockPosition()) == Interior.slot(payload.machine))) {
            upgrade.load(player);
            return;
        }
        if (payload.era >= LOAD && payload.era < Era.values().length && (player.canInteractWithBlock(payload.machine, 4.0) || Interior.isAtHelm(player, payload.machine))
                && player.level().getBlockEntity(payload.machine) instanceof TimeMachineBlockEntity machine) {
            if (payload.era == LOAD) {
                machine.load(player);
            } else {
                machine.start(player, payload.era == HOME ? null : Era.values()[payload.era]);
            }
        }
    }
}
