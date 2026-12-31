package io.github.yol17.finalera.network;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.menu.DepotMenu;
import io.github.yol17.finalera.ship.Craft;
import io.github.yol17.finalera.ship.Depot;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Lo que se dicen el depósito y su pantalla. */
public final class DepotPayloads {
    private static <T extends CustomPacketPayload> CustomPacketPayload.Type<T> type(String name) {
        return new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, name));
    }

    /** Una cosa guardada: su número, qué es y cuántas hay. */
    public record Line(int id, ItemStack kind, int count) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Line> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Line::id, ItemStack.STREAM_CODEC, Line::kind,
                ByteBufCodecs.VAR_INT, Line::count, Line::new);
    }

    /** Al cliente: todo lo que hay. */
    public record Contents(int menu, int stage, int used, int spaces, List<Line> lines, Component note) implements CustomPacketPayload {
        public static final Type<Contents> TYPE = DepotPayloads.type("depot");
        public static final StreamCodec<RegistryFriendlyByteBuf, Contents> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Contents::menu, ByteBufCodecs.VAR_INT, Contents::stage,
                ByteBufCodecs.VAR_INT, Contents::used, ByteBufCodecs.VAR_INT, Contents::spaces, Line.CODEC.apply(ByteBufCodecs.list()), Contents::lines,
                ComponentSerialization.STREAM_CODEC, Contents::note, Contents::new);

        @Override
        public Type<Contents> type() {
            return TYPE;
        }
    }

    public record Option(int index, ResourceLocation recipe) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Option> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Option::index, ResourceLocation.STREAM_CODEC, Option::recipe, Option::new);
    }

    /** Al cliente: lo que se puede fabricar ahora. */
    public record Crafts(int menu, List<Option> options) implements CustomPacketPayload {
        public static final Type<Crafts> TYPE = DepotPayloads.type("depot_crafts");
        public static final StreamCodec<RegistryFriendlyByteBuf, Crafts> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Crafts::menu, Option.CODEC.apply(ByteBufCodecs.list()), Crafts::options, Crafts::new);

        @Override
        public Type<Crafts> type() {
            return TYPE;
        }
    }

    /** Al cliente: cuántos materiales de la forja y la mesa de genes hay guardados. */
    public record Stock(Map<Integer, Integer> counts) implements CustomPacketPayload {
        public static final Type<Stock> TYPE = DepotPayloads.type("depot_stock");
        public static final StreamCodec<RegistryFriendlyByteBuf, Stock> CODEC = StreamCodec.composite(ByteBufCodecs.map(HashMap::new, ByteBufCodecs.VAR_INT, ByteBufCodecs.VAR_INT), Stock::counts, Stock::new);

        @Override
        public Type<Stock> type() {
            return TYPE;
        }
    }

    /** Al servidor: un toque en la pantalla. */
    public record Act(int menu, int action, int id, int amount) implements CustomPacketPayload {
        public static final Type<Act> TYPE = DepotPayloads.type("depot_act");
        public static final StreamCodec<RegistryFriendlyByteBuf, Act> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Act::menu, ByteBufCodecs.VAR_INT, Act::action, ByteBufCodecs.VAR_INT, Act::id,
                ByteBufCodecs.VAR_INT, Act::amount, Act::new);

        @Override
        public Type<Act> type() {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(Contents.TYPE, Contents.CODEC, (payload, context) -> {
            if (context.player().containerMenu instanceof DepotMenu menu && menu.containerId == payload.menu) {
                menu.receive(payload);
            }
        });
        registrar.playToClient(Crafts.TYPE, Crafts.CODEC, (payload, context) -> {
            if (context.player().containerMenu instanceof DepotMenu menu && menu.containerId == payload.menu) {
                menu.receive(payload);
            }
        });
        registrar.playToClient(Stock.TYPE, Stock.CODEC, (payload, context) -> Craft.receive(payload.counts));
        registrar.playToServer(Act.TYPE, Act.CODEC, (payload, context) -> {
            if (context.player().containerMenu instanceof DepotMenu menu && menu.containerId == payload.menu && !context.player().isSpectator()) {
                menu.act(payload.action, payload.id, payload.amount);
            }
        });
    }

    public static void send(ServerPlayer player, DepotMenu menu, Depot depot, Component note) {
        PacketDistributor.sendToPlayer(player, new Contents(menu.containerId, depot.level(), depot.used(), depot.spaces(),
                depot.entries().stream().map(entry -> new Line(entry.id, entry.kind(), entry.count())).toList(), note));
    }

    /** Los jugadores de mentira, como los de otros mods, no tienen a dónde mandarles. */
    public static boolean listens(ServerPlayer player) {
        return player.connection != null && player.connection.getConnection().channel() != null && player.connection.hasChannel(Contents.TYPE);
    }

    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        if (listens(player)) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    private DepotPayloads() {
    }
}
