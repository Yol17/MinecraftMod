package io.github.yol17.finalera.titan;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModItems;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** /finalera titan: para probar cada pelea en un campo llano, colgado en el cielo. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class TitanCommand {
    private static final String BACK = "FinalEraTitanBack";

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> titans = Commands.literal("titan").requires(source -> source.hasPermission(2));
        for (TitanKind kind : TitanKind.values()) {
            titans.then(Commands.literal(kind.getSerializedName()).executes(context -> start(context, kind)));
        }
        titans.then(Commands.literal("equipo").executes(TitanCommand::equip));
        titans.then(Commands.literal("fase").then(Commands.argument("numero", IntegerArgumentType.integer(1, 3)).executes(TitanCommand::skip)));
        titans.then(Commands.literal("borrar").executes(TitanCommand::clear));
        event.getDispatcher().register(Commands.literal("finalera").then(titans));
    }

    private static int start(CommandContext<CommandSourceStack> context, TitanKind kind) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        if (TitanWatch.typeOf(kind) == null) {
            context.getSource().sendFailure(Component.translatable("message.finalera.titan_not_yet"));
            return 0;
        }
        TitanArenas arenas = TitanArenas.get(level);
        boolean again = false;
        for (TitanArenas.Site site : arenas.all()) {
            if (site.isTest()) {
                TitanGround.clear(level, site);
                again = true;
            }
        }
        if (!again) {
            player.getPersistentData().putLong(BACK, player.blockPosition().asLong());
        }
        BlockPos center = null;
        for (int y = level.getMaxBuildHeight() - 14 - TitanGround.tall(kind); y > level.getMinBuildHeight() + 40 && center == null; y -= 20) {
            BlockPos spot = player.blockPosition().atY(y);
            center = TitanGround.isFree(level, kind, spot) ? spot : null;
        }
        if (center == null) {
            context.getSource().sendFailure(Component.translatable("message.finalera.titan_no_room"));
            return 0;
        }
        TitanWatch.spawn(level, TitanGround.build(level, kind, center));
        player.stopRiding();
        player.teleportTo(level, center.getX() + 0.5, center.getY(), center.getZ() - 28.5, 0.0F, 0.0F);
        player.setGameMode(GameType.SURVIVAL);
        context.getSource().sendSuccess(() -> Component.translatable("message.finalera.titan_ready"), false);
        return 1;
    }

    /** Lo común de la época, los frascos y el ámbar. */
    private static int equip(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        player.setItemSlot(EquipmentSlot.HEAD, ModItems.CHITIN_HELMET.toStack());
        player.setItemSlot(EquipmentSlot.CHEST, ModItems.CHITIN_CHESTPLATE.toStack());
        player.setItemSlot(EquipmentSlot.LEGS, ModItems.CHITIN_LEGGINGS.toStack());
        player.setItemSlot(EquipmentSlot.FEET, ModItems.CHITIN_BOOTS.toStack());
        for (ItemStack stack : List.of(ModItems.CHITIN_SPEAR.toStack(), ModItems.GAS_BOTTLE.toStack(12), ModItems.HOOK.toStack(), ModItems.AMBER.toStack(3), new ItemStack(Items.COOKED_BEEF, 32), new ItemStack(Items.BEEF, 16))) {
            player.getInventory().placeItemBackInInventory(stack);
        }
        return 1;
    }

    private static int skip(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        for (Titan titan : player.serverLevel().getEntitiesOfClass(Titan.class, player.getBoundingBox().inflate(96.0))) {
            if (titan.isAlive()) {
                titan.skipTo(IntegerArgumentType.getInteger(context, "numero"));
                return 1;
            }
        }
        context.getSource().sendFailure(Component.translatable("message.finalera.titan_none"));
        return 0;
    }

    private static int clear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel level = player.serverLevel();
        int cleared = 0;
        for (TitanArenas.Site site : TitanArenas.get(level).all()) {
            if (site.isTest()) {
                if (site.arena().contains(player.getX(), player.getZ(), 8.0) && player.getY() > site.arena().center().getY() - 4 && player.getPersistentData().contains(BACK)) {
                    BlockPos back = BlockPos.of(player.getPersistentData().getLong(BACK));
                    player.teleportTo(level, back.getX() + 0.5, back.getY(), back.getZ() + 0.5, player.getYRot(), 0.0F);
                }
                TitanGround.clear(level, site);
                cleared++;
            }
        }
        if (cleared == 0) {
            context.getSource().sendFailure(Component.translatable("message.finalera.titan_none"));
        }
        return cleared;
    }

    private TitanCommand() {
    }
}
