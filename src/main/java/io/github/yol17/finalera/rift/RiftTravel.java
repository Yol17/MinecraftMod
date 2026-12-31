package io.github.yol17.finalera.rift;

import java.util.UUID;
import io.github.yol17.finalera.ship.Interior;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.ship.Fleet;
import io.github.yol17.finalera.ship.Ruin;
import io.github.yol17.finalera.world.Era;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerSetSpawnEvent;

/** Ayudas para moverse entre épocas sin la máquina: grietas de partidas viejas, comandos y dónde se revive. */
public final class RiftTravel {
    private static final String ENTRY = "FinalEraEntry";
    private static final int SEARCH = 96;
    private static final int HOME_SEARCH = 3072;
    private static final int HOME_STEP = 48;

    /** La grieta que queda en el pasado trae de vuelta. La que abre un esqueleto en el presente no se sostiene sola. */
    public static DimensionTransition through(ServerLevel from, Entity entity, BlockPos rift) {
        Era here = Era.of(from.dimension());
        if (here == null) {
            if (entity instanceof Player player) {
                BlockPos ruin = Ruin.get(from.getServer()).place(from.getServer());
                int way = Math.floorMod(Math.round((float) Math.atan2(rift.getX() - ruin.getX(), ruin.getZ() - rift.getZ()) / ((float) Math.PI / 4.0F)), 8);
                player.displayClientMessage(Component.translatable("message.finalera.rift_unstable", Component.translatable("direction.finalera." + way)), true);
            }
            return null;
        }
        BlockPos present = RiftLinks.get(from.getServer()).present(here, rift);
        return arrive(from.getServer().overworld(), present != null ? present : surface(from.getServer().overworld(), rift), entity);
    }

    /** El punto más cercano, en tierra firme, de ese bioma. */
    public static BlockPos home(ServerLevel past, BlockPos rift, Era era) {
        ResourceKey<Biome> home = era.biomes.getFirst();
        for (int radius = 0; radius <= HOME_SEARCH; radius += HOME_STEP) {
            for (int dx = -radius; dx <= radius; dx += HOME_STEP) {
                for (int dz = -radius; dz <= radius; dz += dx == -radius || dx == radius || radius == 0 ? HOME_STEP : radius * 2) {
                    BlockPos spot = rift.offset(dx, 0, dz).atY(80);
                    if (inside(past, spot, home) && fits(era, baseHeight(past, spot) - past.getSeaLevel())) {
                        return spot;
                    }
                }
            }
        }
        return rift;
    }

    /** Como el relieve no coincide con el del presente, donde había tierra puede haber mar. */
    private static BlockPos ashore(ServerLevel past, BlockPos pos, Era era) {
        return baseHeight(past, pos) < past.getSeaLevel() - 1 ? home(past, pos, era) : pos;
    }

    /** Fuera del agua. Al pantano, además, se cae en la parte baja, que es la inundada. */
    private static boolean fits(Era era, int height) {
        return height > 1 && (era != Era.PANTANO || height < 6);
    }

    /** Tierra firme del bioma que define la época, sin generar nada todavía. */
    public static boolean isDry(ServerLevel past, BlockPos pos, Era era) {
        BlockPos spot = pos.atY(80);
        return inside(past, spot, era.biomes.getFirst()) && baseHeight(past, spot) - past.getSeaLevel() > 1;
    }

    /** Con el bioma también alrededor, para no aparecer justo en el borde. */
    private static boolean inside(ServerLevel level, BlockPos pos, ResourceKey<Biome> biome) {
        for (int[] step : new int[][] {{0, 0}, {40, 0}, {-40, 0}, {0, 40}, {0, -40}}) {
            if (!level.getNoiseBiome(pos.getX() + step[0] >> 2, pos.getY() >> 2, pos.getZ() + step[1] >> 2).is(biome)) {
                return false;
            }
        }
        return true;
    }

    private static int baseHeight(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getGenerator().getBaseHeight(pos.getX(), pos.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, level,
                level.getChunkSource().randomState());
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
        for (int radius = 1; radius <= 6; radius++) {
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
                .then(Commands.literal("maquina").executes(RiftTravel::goToShip))
                .then(Commands.literal("volver").executes(RiftTravel::goBack))
                .then(Commands.literal("ruina").requires(source -> source.hasPermission(2)).executes(RiftTravel::goToRuin))
                .then(Commands.literal("grietas").requires(source -> source.hasPermission(2)).executes(context -> {
                    // Sin número, dice cuántas hay de verdad y saca la trampa.
                    io.github.yol17.finalera.ship.CoreRifts.preview(-1);
                    int caught = io.github.yol17.finalera.titan.TitanRifts.get(context.getSource().getServer()).count(Era.PANTANO);
                    context.getSource().sendSuccess(() -> Component.translatable("message.finalera.core_rifts", caught), false);
                    return caught;
                }).then(Commands.argument("encendidas", com.mojang.brigadier.arguments.IntegerArgumentType.integer(-1, 3)).executes(context -> {
                    io.github.yol17.finalera.ship.CoreRifts.preview(com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(context, "encendidas"));
                    return 1;
                })))
                .then(caveCommands())
                .then(arenaCommands())
                .then(eraCommands()));
    }

    /** Lleva a la boca de la cueva más cercana. Para mirarlas sin salir a buscarlas. */
    private static LiteralArgumentBuilder<CommandSourceStack> caveCommands() {
        LiteralArgumentBuilder<CommandSourceStack> caves = Commands.literal("cueva").requires(source -> source.hasPermission(2));
        java.util.Map.of("lago", io.github.yol17.finalera.world.CaveSite.Kind.LAKE, "columnas", io.github.yol17.finalera.world.CaveSite.Kind.COLUMNS, "techo", io.github.yol17.finalera.world.CaveSite.Kind.SKYLIGHT,
                        "mar", io.github.yol17.finalera.world.CaveSite.Kind.PETRIFIED, "raices", io.github.yol17.finalera.world.CaveSite.Kind.ROOTS, "gas", io.github.yol17.finalera.world.CaveSite.Kind.GAS, "caliza", io.github.yol17.finalera.world.CaveSite.Kind.LIMESTONE,
                        "mina", io.github.yol17.finalera.world.CaveSite.Kind.MINE, "brasas", io.github.yol17.finalera.world.CaveSite.Kind.EMBERS)
                .forEach((name, kind) -> caves.then(Commands.literal(name).executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    var site = io.github.yol17.finalera.world.CaveSites.nearest(player.serverLevel(), kind, player.blockPosition(), 4500);
                    if (site == null) {
                        context.getSource().sendFailure(Component.translatable("message.finalera.no_cave"));
                        return 0;
                    }
                    if (kind.isCavern() && kind != io.github.yol17.finalera.world.CaveSite.Kind.SKYLIGHT) {
                        // Adentro mismo, parado en el piso o en la isla del medio.
                        var island = kind == io.github.yol17.finalera.world.CaveSite.Kind.LAKE ? site.nodes.get(0) : site.heart;
                        int y = site.heart.getY();
                        while (y > site.heart.getY() - 18 && site.open(island.getX(), y - 1, island.getZ())) {
                            y--;
                        }
                        player.teleportTo(player.serverLevel(), island.getX() + 0.5, y, island.getZ() + 0.5, 0.0F, 0.0F);
                        return 1;
                    }
                    boolean shore = kind == io.github.yol17.finalera.world.CaveSite.Kind.LIMESTONE;
                    player.teleportTo(player.serverLevel(), site.mouth.getX() + 0.5, site.mouth.getY() + (shore ? 1.0 : 9.0), site.mouth.getZ() + (shore ? -14.0 : 0.5), 0.0F, shore ? 0.0F : 60.0F);
                    return 1;
                })));
        return caves;
    }

    /** Lleva a la entrada del campo de batalla de un titán, mirando para adentro. */
    private static LiteralArgumentBuilder<CommandSourceStack> arenaCommands() {
        LiteralArgumentBuilder<CommandSourceStack> fields = Commands.literal("campo").requires(source -> source.hasPermission(2));
        java.util.Map.of("turba", io.github.yol17.finalera.titan.TitanKind.ARTHROPLEURA, "laguna", io.github.yol17.finalera.titan.TitanKind.PHOLIDERPETON, "arbol", io.github.yol17.finalera.titan.TitanKind.MEGANEURA).forEach((name, titan) -> fields.then(Commands.literal(name).executes(context -> {
            ServerPlayer player = context.getSource().getPlayerOrException();
            ServerLevel past = player.server.getLevel(titan.era.dimension);
            BlockPos from = player.level() == past ? player.blockPosition() : home(past, player.blockPosition(), titan.era);
            var field = io.github.yol17.finalera.world.TitanSites.get(past).find(past, from, titan);
            if (field == null) {
                context.getSource().sendFailure(Component.translatable("message.finalera.no_arena"));
                return 0;
            }
            BlockPos gate = field.onTrail(0, 58.0);
            past.getChunk(gate);
            int y = past.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, gate.getX(), gate.getZ());
            player.teleportTo(past, gate.getX() + 0.5, y, gate.getZ() + 0.5, (float) Math.toDegrees(Math.atan2(gate.getX() - field.center.getX(), field.center.getZ() - gate.getZ())), 8.0F);
            return 1;
        })));
        return fields;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> eraCommands() {
        LiteralArgumentBuilder<CommandSourceStack> past = Commands.literal("pasado").requires(source -> source.hasPermission(2));
        for (Era era : Era.values()) {
            past.then(Commands.literal(String.valueOf(era.millions)).executes(context -> goToPast(context, era)));
        }
        return past;
    }

    /** Para probarla sin salir a buscarla. */
    private static int goToRuin(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel present = player.server.overworld();
        Vec3 spot = Vec3.atBottomCenterOf(Ruin.get(player.server).raise(present).offset(16, 0, 0));
        BlockPos ground = io.github.yol17.finalera.ship.Landing.ground(present, (int) Math.floor(spot.x), (int) Math.floor(spot.z));
        player.stopRiding();
        player.teleportTo(present, spot.x, ground.getY() + 1.0, spot.z, 90.0F, 0.0F);
        return 1;
    }

    /** Para el que quedó en otra época cuando la máquina se fue. */
    private static int goToShip(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Fleet fleet = Fleet.get(player.server);
        GlobalPos ship = fleet.of(player.getUUID());
        UUID id = fleet.shipOf(player.getUUID());
        // Está ahí nomás: que camine.
        boolean here = ship != null && ship.dimension() == player.level().dimension() && !player.hasPermissions(2);
        if (ship == null || here || Interior.ready(player.server, id) == null) {
            context.getSource().sendFailure(Component.translatable(here ? "message.finalera.ship_here" : "message.finalera.no_ship", here ? ship.pos().toShortString() : ""));
            return 0;
        }
        Interior.enter(player, id);
        return 1;
    }

    /** Al que ya viajó solo lo devuelve la máquina, salvo que pueda usar trucos. */
    private static int goBack(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (Era.of(player.level().dimension()) == null) {
            context.getSource().sendFailure(Component.translatable("message.finalera.not_in_past"));
            return 0;
        }
        if (Fleet.get(player.server).of(player.getUUID()) != null && !player.hasPermissions(2)) {
            context.getSource().sendFailure(Component.translatable("message.finalera.only_forward"));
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
        player.changeDimension(arrive(past, landing(past, ashore(past, player.blockPosition(), era)), player));
        return 1;
    }

    /** En el pasado se puede dormir, pero las camas no guardan: se revive en la máquina, esté donde esté. */
    public static void onSetSpawn(PlayerSetSpawnEvent event) {
        if (Era.of(event.getSpawnLevel()) != null) {
            event.setCanceled(true);
        }
    }

    public static void onRespawn(PlayerRespawnPositionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isFromEndFight()) {
            return;
        }
        Fleet fleet = Fleet.get(player.server);
        GlobalPos ship = fleet.of(player.getUUID());
        // Con la cama de adentro ya se revive donde corresponde.
        if (ship != null && Era.of(ship.dimension()) != null && event.getDimensionTransition().newLevel().dimension() != Interior.LEVEL
                && Interior.ready(player.server, fleet.shipOf(player.getUUID())) != null) {
            BlockPos center = Interior.center(fleet.slot(fleet.shipOf(player.getUUID())));
            // El que dormía en la cama que estaba en el lobby revive donde quedó ahora.
            Vec3 spot = player.getRespawnDimension() == Interior.LEVEL ? io.github.yol17.finalera.ship.Cabin.rest(center) : Interior.threshold(center);
            event.setDimensionTransition(new DimensionTransition(Interior.level(player.server), spot, Vec3.ZERO, 90.0F, 0.0F, DimensionTransition.DO_NOTHING));
        }
    }

    private RiftTravel() {
    }
}
