package io.github.yol17.finalera.rift;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.yol17.finalera.block.FossilBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.world.Era;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;

/** El viaje entre épocas. Volver siempre es posible: por la grieta o con /finalera volver. */
public final class RiftTravel {
    private static final String ENTRY = "FinalEraEntry";
    private static final int SEARCH = 96;

    public static DimensionTransition through(ServerLevel from, Entity entity, BlockPos rift) {
        RiftLinks links = RiftLinks.get(from.getServer());
        Era here = Era.of(from.dimension());
        if (here != null) {
            BlockPos present = links.present(here, rift);
            return arrive(from.getServer().overworld(), present != null ? present : surface(from.getServer().overworld(), rift), entity);
        }
        Era era = eraOf(from, rift);
        ServerLevel past = from.getServer().getLevel(era.dimension);
        if (past == null) {
            return null;
        }
        BlockPos exit = links.past(era, rift);
        if (exit == null) {
            exit = landing(past, rift);
            links.link(era, rift, exit);
        }
        // Si alguien la tapó, la grieta de vuelta se rehace.
        if (!past.getBlockState(exit).is(ModBlocks.RIFT.get())) {
            past.setBlockAndUpdate(exit, ModBlocks.RIFT.get().defaultBlockState());
        }
        if (entity instanceof Player) {
            entity.getPersistentData().putLong(ENTRY, rift.asLong());
        }
        return arrive(past, exit, entity);
    }

    /** La época la define el esqueleto que está debajo de la grieta. */
    public static Era eraOf(ServerLevel level, BlockPos rift) {
        for (int depth = 1; depth <= 2; depth++) {
            if (level.getBlockState(rift.below(depth)).getBlock() instanceof FossilBlock fossil) {
                return Era.of(fossil.species());
            }
        }
        return Era.COLONIA;
    }

    private static DimensionTransition arrive(ServerLevel level, BlockPos near, Entity entity) {
        return new DimensionTransition(level, Vec3.atBottomCenterOf(safeSpot(level, near)), Vec3.ZERO, entity.getYRot(), entity.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET).then(traveler -> {
                    if (traveler instanceof Player player && Era.of(level.dimension()) != null) {
                        player.displayClientMessage(Era.of(level.dimension()).welcome(), true);
                    }
                }));
    }

    private static BlockPos surface(ServerLevel level, BlockPos pos) {
        level.getChunk(pos);
        return new BlockPos(pos.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()), pos.getZ());
    }

    /** Busca tierra firme cerca de las mismas coordenadas. */
    public static BlockPos landing(ServerLevel level, BlockPos origin) {
        for (int radius = 0; radius <= SEARCH; radius += 8) {
            for (int dx = -radius; dx <= radius; dx += 8) {
                for (int dz = -radius; dz <= radius; dz += 8) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == radius) {
                        BlockPos spot = surface(level, origin.offset(dx, 0, dz));
                        if (canStand(level, spot) && safeSpot(level, spot) != spot) {
                            return spot;
                        }
                    }
                }
            }
        }
        // En pleno mar: una plataforma, para no llegar nadando.
        BlockPos center = surface(level, origin);
        center = center.atY(Math.max(center.getY(), level.getSeaLevel() + 1));
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, -1, -3), center.offset(3, -1, 3))) {
            level.setBlockAndUpdate(pos, Blocks.MOSS_BLOCK.defaultBlockState());
        }
        return center;
    }

    private static boolean canStand(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)
                && !level.getBlockState(pos.below()).is(Blocks.MAGMA_BLOCK)
                && free(level, pos) && free(level, pos.above());
    }

    private static boolean free(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getCollisionShape(level, pos).isEmpty() && level.getFluidState(pos).isEmpty()
                && !level.getBlockState(pos).is(ModBlocks.RIFT.get());
    }

    /** Un lugar para pararse a pocos pasos, fuera de la grieta. Si no hay, devuelve el mismo punto. */
    public static BlockPos safeSpot(ServerLevel level, BlockPos near) {
        level.getChunk(near);
        for (int radius = 2; radius <= 6; radius++) {
            for (int dy = 1; dy >= -3; dy--) {
                for (int dx = -radius; dx <= radius; dx++) {
                    for (int dz = -radius; dz <= radius; dz++) {
                        BlockPos pos = near.offset(dx, dy, dz);
                        if (Math.max(Math.abs(dx), Math.abs(dz)) == radius && canStand(level, pos)) {
                            return pos;
                        }
                    }
                }
            }
        }
        return near;
    }

    // --- comandos y eventos ---

    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("finalera")
                .then(Commands.literal("volver").executes(RiftTravel::goBack))
                .then(eraCommands()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> eraCommands() {
        LiteralArgumentBuilder<CommandSourceStack> past = Commands.literal("pasado").requires(source -> source.hasPermission(2));
        for (Era era : Era.values()) {
            past.then(Commands.literal(era.id).executes(context -> goToPast(context, era)));
        }
        return past;
    }

    private static int goBack(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (Era.of(player.level().dimension()) == null) {
            context.getSource().sendFailure(Component.translatable("message.finalera.not_in_past"));
            return 0;
        }
        ServerLevel present = player.server.overworld();
        BlockPos entry = player.getPersistentData().contains(ENTRY) ? BlockPos.of(player.getPersistentData().getLong(ENTRY))
                : present.getSharedSpawnPos();
        player.stopRiding();
        player.changeDimension(arrive(present, entry, player));
        return 1;
    }

    private static int goToPast(CommandContext<CommandSourceStack> context, Era era) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel past = player.server.getLevel(era.dimension);
        if (past == null || player.level() == past) {
            return 0;
        }
        // Saltar de una época a otra no cambia el punto de regreso.
        if (Era.of(player.level().dimension()) == null) {
            player.getPersistentData().putLong(ENTRY, player.blockPosition().asLong());
        }
        player.stopRiding();
        player.changeDimension(arrive(past, landing(past, player.blockPosition()), player));
        return 1;
    }

    /** En el pasado se puede dormir, pero al morir siempre se vuelve al presente. */
    public static void onSetSpawn(PlayerSetSpawnEvent event) {
        if (Era.of(event.getSpawnLevel()) != null) {
            event.setCanceled(true);
        }
    }

    private RiftTravel() {
    }
}
