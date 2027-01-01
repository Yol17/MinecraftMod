package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.network.RuinPayload;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.world.Era;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * La ruina del presente: una sola por mundo, cerca de donde se empieza. Se arma cuando alguien se acerca, así también aparece en los mundos
 * que ya estaban empezados. Por la grieta de su boca se cae a la base, y todos los que entran comparten la misma.
 */
public class Ruin extends SavedData {
    private static final Factory<Ruin> FACTORY = new Factory<>(Ruin::new, Ruin::load);
    public static final int NEAR = 300;
    public static final int FAR = 600;
    /** A esta distancia se arma, y a esta otra se empieza a generar el pasado. */
    private static final double BUILD = 230.0;
    private static final double AWAKE = 72.0;
    private static final int PATIENCE = 400;

    /** Dónde va, decidido sin generar el terreno. */
    private BlockPos spot;
    /** Dónde quedó el núcleo, o nulo si todavía no se armó. */
    private BlockPos core;
    /** La base a la que lleva, o nulo si nadie cayó. */
    private UUID ship;
    private BlockPos arrival;
    private int waited;

    public static Ruin get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "finalera_ruin");
    }

    public BlockPos core() {
        return core;
    }

    /** Dónde está, o dónde va a estar. */
    public BlockPos place(MinecraftServer server) {
        if (spot == null) {
            spot = plan(server.overworld(), server.overworld().getSharedSpawnPos());
            setDirty();
        }
        return core != null ? core : spot;
    }

    /** Tierra firme y pareja, a unos minutos del comienzo. Si el comienzo es una isla, más lejos. */
    public static BlockPos plan(ServerLevel level, BlockPos start) {
        Random random = new Random(level.getSeed() ^ 0x5275696E61L);
        double first = random.nextDouble() * Math.PI * 2.0;
        BlockPos best = null;
        int least = Integer.MAX_VALUE;
        for (int distance : new int[] {NEAR + 40, 420, 500, 580, 750, 950, 1200, 1600, 2200}) {
            // Más allá solo se busca si cerca no hubo nada.
            if (distance > FAR && best != null) {
                break;
            }
            for (int i = 0; i < 16; i++) {
                double angle = first + i * Math.PI / 8.0;
                BlockPos pos = start.offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
                int rough = rough(level, pos);
                if (rough >= 0 && rough < least) {
                    least = rough;
                    best = pos.atY(height(level, pos, Heightmap.Types.OCEAN_FLOOR_WG));
                }
                if (least <= 4) {
                    return best;
                }
            }
        }
        return best != null ? best : start.offset(NEAR + 40, 0, 0);
    }

    private static int height(ServerLevel level, BlockPos pos, Heightmap.Types type) {
        ChunkGenerator generator = level.getChunkSource().getGenerator();
        RandomState noise = level.getChunkSource().randomState();
        return generator.getBaseHeight(pos.getX(), pos.getZ(), type, level, noise);
    }

    /** Cuánto sube y baja el terreno, y cuánto lo tapa el bosque; o menos uno si hay agua. */
    private static int rough(ServerLevel level, BlockPos center) {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        int covered = 0;
        for (int[] step : new int[][] {{0, 0}, {5, 0}, {-22, 0}, {-8, 14}, {-8, -14}}) {
            BlockPos pos = center.offset(step[0], 0, step[1]);
            int floor = height(level, pos, Heightmap.Types.OCEAN_FLOOR_WG);
            var biome = level.getNoiseBiome(pos.getX() >> 2, floor >> 2, pos.getZ() >> 2);
            if (floor != height(level, pos, Heightmap.Types.WORLD_SURFACE_WG) || biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER) || biome.is(BiomeTags.IS_BEACH)) {
                return -1;
            }
            // Entre árboles altos no se vería.
            covered += biome.is(BiomeTags.IS_JUNGLE) ? 4 : biome.is(BiomeTags.IS_FOREST) || biome.is(BiomeTags.IS_TAIGA) || biome.is(BiomeTags.HAS_SWAMP_HUT) ? 2 : 0;
            low = Math.min(low, floor);
            high = Math.max(high, floor);
        }
        return high - low + covered;
    }

    /** La arma ya mismo, generando lo que falte. Devuelve dónde quedó. */
    public BlockPos raise(ServerLevel present) {
        BlockPos place = place(present.getServer());
        if (core == null) {
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    present.getChunk((place.getX() >> 4) + x, (place.getZ() >> 4) + z);
                }
            }
            build(present);
        }
        return core;
    }

    private void build(ServerLevel present) {
        core = Landing.site(present, spot, null);
        Shell.settleRuin(present, core, Shell.shapeOf(present.getServer()));
        setDirty();
        present.getServer().getPlayerList().getPlayers().forEach(this::tell);
    }

    /** La base de ese jugador. La del primero que cae se arma en el momento; los demás se suman a esa. Nulo si no se pudo. */
    public UUID base(MinecraftServer server, UUID player) {
        Fleet fleet = Fleet.get(server);
        UUID own = fleet.shipOf(player);
        if (own == null || fleet.at(own) == null) {
            // En un mundo empezado antes de que hubiera ruina, la que ya tenían.
            own = ship != null && fleet.at(ship) != null ? ship : fleet.oldest();
            if (own == null) {
                own = fall(server);
            }
            if (own == null) {
                return null;
            }
            fleet.board(player, own);
        }
        if (ship == null) {
            ship = own;
            setDirty();
        }
        return Interior.ready(server, own) == null ? null : own;
    }

    private UUID fall(MinecraftServer server) {
        ServerLevel past = server.getLevel(Era.PANTANO.dimension);
        if (past == null) {
            return null;
        }
        UUID id = UUID.randomUUID();
        TimeMachineBlockEntity.settle(past, arrival(past), id, place(server));
        Interior.stock(Interior.level(server), Interior.center(Fleet.get(server).slot(id)));
        return id;
    }

    private BlockPos arrival(ServerLevel past) {
        if (arrival == null) {
            arrival = RiftTravel.home(past, spot, Era.PANTANO);
        }
        return arrival;
    }

    private boolean isFirst(MinecraftServer server) {
        return ship == null && Fleet.get(server).oldest() == null;
    }

    /** Tocó la grieta. Si el otro lado todavía se está generando, espera un poco. */
    public void enter(ServerPlayer player) {
        MinecraftServer server = player.server;
        if (Fleet.get(server).shipOf(player.getUUID()) == null && isFirst(server)) {
            ServerLevel past = server.getLevel(Era.PANTANO.dimension);
            if (past != null && !Landing.isLoaded(past, arrival(past)) && ++waited < PATIENCE) {
                if (waited % 20 == 1) {
                    Landing.load(past, arrival);
                    past.resetEmptyTime();
                }
                player.displayClientMessage(Component.translatable("message.finalera.rift_opening"), true);
                return;
            }
        }
        boolean fresh = Fleet.get(server).shipOf(player.getUUID()) == null;
        UUID id = base(server, player.getUUID());
        if (id == null) {
            return;
        }
        BlockPos center = Interior.center(Fleet.get(server).slot(id));
        if (fresh) {
            io.github.yol17.finalera.item.Rust.fall(player);
            // La caída (client/fall) tapa la llegada: mientras tanto nada lo lastima. Despierta mirando el núcleo.
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 4, false, false));
            Interior.cross(player, Interior.level(server), Vec3.atBottomCenterOf(center.offset(3, 0, 2)), 124.0F);
        } else {
            Interior.enter(player, id);
        }
        tell(player);
    }

    /** Le cuenta al cliente dónde dibujar la nube, y si al entrar va a caer o solo a cruzar. */
    private void tell(ServerPlayer player) {
        // Los jugadores de mentira, como los de otros mods, no escuchan.
        if (player.connection == null || !player.connection.hasChannel(RuinPayload.TYPE)) {
            return;
        }
        PacketDistributor.sendToPlayer(player, new RuinPayload(place(player.server), core != null, Fleet.get(player.server).shipOf(player.getUUID()) == null));
    }

    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            get(player.server).tell(player);
        }
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        ServerLevel present = server.overworld();
        if (server.getTickCount() % 20 != 7 || present.players().isEmpty()) {
            return;
        }
        Ruin ruin = get(server);
        BlockPos place = ruin.place(server);
        double nearest = present.players().stream().mapToDouble(player -> Math.hypot(player.getX() - place.getX(), player.getZ() - place.getZ())).min().orElse(Double.MAX_VALUE);
        if (ruin.core == null && nearest < BUILD) {
            Landing.load(present, place);
            if (Landing.isLoaded(present, place)) {
                ruin.build(present);
            }
        }
        // El pasado se va generando mientras se acercan, para que la caída no espere.
        if (nearest < AWAKE && ruin.isFirst(server)) {
            ServerLevel past = server.getLevel(Era.PANTANO.dimension);
            if (past != null) {
                Landing.load(past, ruin.arrival(past));
                past.resetEmptyTime();
            }
        } else {
            ruin.waited = 0;
        }
    }

    private static Ruin load(CompoundTag tag, HolderLookup.Provider registries) {
        Ruin ruin = new Ruin();
        ruin.spot = tag.contains("Spot") ? BlockPos.of(tag.getLong("Spot")) : null;
        ruin.core = tag.contains("Core") ? BlockPos.of(tag.getLong("Core")) : null;
        ruin.ship = tag.hasUUID("Ship") ? tag.getUUID("Ship") : null;
        return ruin;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        if (spot != null) {
            tag.putLong("Spot", spot.asLong());
        }
        if (core != null) {
            tag.putLong("Core", core.asLong());
        }
        if (ship != null) {
            tag.putUUID("Ship", ship);
        }
        return tag;
    }
}
