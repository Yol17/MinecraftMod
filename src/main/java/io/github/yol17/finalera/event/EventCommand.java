package io.github.yol17.finalera.event;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.yol17.finalera.FinalEra;
import java.util.stream.Collectors;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import io.github.yol17.finalera.world.Era;

/** /finalera evento: para largar cada uno donde se está parado, y para cortarlo. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class EventCommand {
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> events = Commands.literal("evento").requires(source -> source.hasPermission(2));
        for (EventKind kind : EventKind.values()) {
            events.then(Commands.literal(kind.id).executes(context -> start(context, kind)));
        }
        events.then(Commands.literal("cortar").executes(EventCommand::stop));
        event.getDispatcher().register(Commands.literal("finalera").then(events));
    }

    private static int start(CommandContext<CommandSourceStack> context, EventKind kind) {
        CommandSourceStack source = context.getSource();
        EventDirector director = EventDirector.get(source.getServer());
        if (!kind.eras.contains(Era.of(source.getLevel().dimension()))) {
            source.sendFailure(Component.translatable("message.finalera.event_wrong_era", kind.eras.stream().map(era -> String.valueOf(era.millions)).collect(Collectors.joining(", "))));
            return 0;
        }
        if (director.now() != null) {
            source.sendFailure(Component.translatable("message.finalera.event_busy"));
            return 0;
        }
        if (!director.start(source.getLevel(), kind, BlockPos.containing(source.getPosition()))) {
            source.sendFailure(Component.translatable("message.finalera.event_no_place"));
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("message.finalera.event_started", kind.id), false);
        return 1;
    }

    private static int stop(CommandContext<CommandSourceStack> context) {
        if (!EventDirector.get(context.getSource().getServer()).stop(context.getSource().getServer())) {
            context.getSource().sendFailure(Component.translatable("message.finalera.event_none"));
            return 0;
        }
        context.getSource().sendSuccess(() -> Component.translatable("message.finalera.event_stopped"), false);
        return 1;
    }

    private EventCommand() {
    }
}
