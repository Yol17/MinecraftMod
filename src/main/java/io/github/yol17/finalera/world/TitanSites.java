package io.github.yol17.finalera.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.network.ArenaMoodPayload;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanKind;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Dónde va el campo de batalla de cada titán: uno por mundo. Se elige una sola vez, cuando alguien llega a la época, cerca de ahí pero no pegado,
 * y siempre en una zona sin generar: por eso también aparecen en los mundos ya empezados.
 */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class TitanSites extends SavedData {
    /** Lo más cerca que puede quedar de donde se llega. */
    public static final int NEAREST = 460;
    private static final int FARTHEST = 7000;
    /** Todo lo que toca un campo, con sus surcos, entra en este radio. */
    public static final int REACH = 136;
    private static final Factory<TitanSites> FACTORY = new Factory<>(TitanSites::new, TitanSites::load);
    /** Para preguntar desde los hilos que generan el terreno. */
    private static final Map<ServerLevel, TitanSites> LIVE = java.util.Collections.synchronizedMap(new WeakHashMap<>());

    /** Un lugar elegido. "center" es el lugar vacío justo arriba del piso; "way", hacia dónde queda la llegada. */
    public record Spot(TitanKind titan, BlockPos center, double way, long seed) {
        static final Codec<Spot> CODEC = RecordCodecBuilder.create(all -> all.group(TitanKind.CODEC.fieldOf("titan").forGetter(Spot::titan),
                BlockPos.CODEC.fieldOf("center").forGetter(Spot::center), Codec.DOUBLE.fieldOf("way").forGetter(Spot::way), Codec.LONG.fieldOf("seed").forGetter(Spot::seed)).apply(all, Spot::new));
    }

    private volatile List<Crater> craters = List.of();
    private int tried;
    /** Por qué se descartó cada candidato: bioma, relieve, cuevas, camino, ya generado. */
    private final int[] rejected = new int[5];

    public static TitanSites get(ServerLevel level) {
        TitanSites sites = level.getDataStorage().computeIfAbsent(FACTORY, "finalera_titan_sites");
        LIVE.put(level, sites);
        return sites;
    }

    /** El cráter de ese mundo, o nulo si todavía no se eligió. Sirve desde cualquier hilo. */
    public static Crater crater(ServerLevel level) {
        TitanSites sites = LIVE.get(level);
        List<Crater> all = sites == null ? List.of() : sites.craters;
        return all.isEmpty() ? null : all.getFirst();
    }

    /** Donde no crece ningún árbol ni se abre ninguna laguna. */
    static boolean isCleared(ServerLevel level, BlockPos pos) {
        Crater crater = crater(level);
        return crater != null && crater.isCleared(pos.getX(), pos.getZ());
    }

    /** Lo busca hasta encontrarlo. Para el comando y las pruebas: en el juego se busca de a poco. */
    public Crater find(ServerLevel level, BlockPos from) {
        while (craters.isEmpty() && advance(level, from, 64)) {
        }
        return craters.isEmpty() ? null : craters.getFirst();
    }

    public String report() {
        return tried + " lugares, descartados " + Arrays.toString(rejected);
    }

    /** Prueba algunos lugares más, de cerca a lejos. Devuelve si vale la pena seguir. */
    private boolean advance(ServerLevel level, BlockPos from, int amount) {
        double turn = Math.floorMod(level.getSeed(), 6283L) / 1000.0;
        // Mirar el bioma no cuesta nada; medir el relieve, sí: eso es lo que se cuenta.
        int cheap = rejected[0];
        for (int i = 0; i - (rejected[0] - cheap) < amount && i < amount * 40 && craters.isEmpty(); i++) {
            double far = Math.sqrt((double) NEAREST * NEAREST + tried * 1800.0) + 12.0;
            if (far > FARTHEST) {
                return false;
            }
            double angle = turn + tried * 2.399963;
            tried++;
            Spot spot = judge(level, from, from.getX() + (int) (Math.cos(angle) * far), from.getZ() + (int) (Math.sin(angle) * far));
            if (spot != null) {
                craters = List.of(new Crater(spot));
                setDirty();
                FinalEra.LOGGER.info("Cráter de turba en {}: {}", spot.center.toShortString(), report());
            }
        }
        return craters.isEmpty();
    }

    private static int height(ServerLevel level, double x, double z) {
        return level.getChunkSource().getGenerator().getBaseHeight(Mth.floor(x), Mth.floor(z), Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState());
    }

    /** Para las pruebas: lo más bajo y lo más alto de un lugar de la selva, o nulo si no es selva. */
    public static int[] relief(ServerLevel level, int x, int z) {
        int least = 999;
        int most = 0;
        for (int i = 0; i < 9; i++) {
            double angle = i * Math.PI / 4.0;
            double ring = i == 8 ? 0.0 : i % 2 == 0 ? 64.0 : 40.0;
            if (!level.getUncachedNoiseBiome(x + (int) (Math.cos(angle) * ring) >> 2, 17, z + (int) (Math.sin(angle) * ring) >> 2).is(ModBiomes.COAL_SWAMP)) {
                return null;
            }
        }
        for (int i = 0; i < 9; i++) {
            double angle = i * Math.PI / 4.0;
            double ring = i == 8 ? 0.0 : i % 2 == 0 ? 64.0 : 40.0;
            int here = height(level, x + Math.cos(angle) * ring, z + Math.sin(angle) * ring);
            least = Math.min(least, here);
            most = Math.max(most, here);
        }
        return new int[] {least, most};
    }

    private Spot judge(ServerLevel level, BlockPos from, int x, int z) {
        for (int ring = 0; ring <= 72; ring += 36) {
            for (int i = 0; i < (ring == 0 ? 1 : 8); i++) {
                double angle = i * Math.PI / 4.0;
                if (!level.getUncachedNoiseBiome(x + (int) (Math.cos(angle) * ring) >> 2, 17, z + (int) (Math.sin(angle) * ring) >> 2).is(ModBiomes.COAL_SWAMP)) {
                    rejected[0]++;
                    return null;
                }
            }
        }
        int measured = tried - rejected[0];
        int least = 999;
        int most = 0;
        int sum = 0;
        int count = 0;
        for (int ring = 0; ring <= 64; ring += 16) {
            for (int i = 0; i < (ring == 0 ? 1 : 8); i++) {
                double angle = i * Math.PI / 4.0 + ring * 0.02;
                int here = height(level, x + Math.cos(angle) * ring, z + Math.sin(angle) * ring);
                least = Math.min(least, here);
                most = Math.max(most, here);
                sum += here;
                count++;
                // Cuanto más lejos hay que ir a buscar, menos exigente. Los bajos inundados se rellenan.
                if (least < (measured < 150 ? 58 : 55) || most > 90 || most - least > (measured < 150 ? 12 : measured < 450 ? 16 : 21)) {
                    rejected[1]++;
                    return null;
                }
            }
        }
        int floor = Math.max(66, Math.round(sum / (float) count)) + Crater.RAISED - Crater.DEEP;
        double way = Math.atan2(from.getZ() - z, from.getX() - x);
        Spot spot = new Spot(TitanKind.ARTHROPLEURA, new BlockPos(x, floor, z), way, Mth.getSeed(x, floor, z) ^ level.getSeed());
        Crater crater = new Crater(spot);
        for (CaveSite.Kind kind : CaveSite.Kind.values()) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    CaveSite site = CaveSites.nearest(level, kind, new BlockPos(x + dx * REACH, 0, z + dz * REACH), 0);
                    if (site != null && site.top() > floor - 14 && crater.meets(site)) {
                        rejected[2]++;
                        return null;
                    }
                }
            }
        }
        // Que se llegue caminando desde donde aparece la máquina, sin cruzar un mar.
        double far = Math.hypot(from.getX() - x, from.getZ() - z);
        int sea = 0;
        for (double step = 64.0; step < far; step += 32.0) {
            sea = height(level, x + Math.cos(way) * step, z + Math.sin(way) * step) < 54 ? sea + 1 : 0;
            if (sea > 2) {
                rejected[3]++;
                return null;
            }
        }
        if (isTouched(level, x, z)) {
            rejected[4]++;
            return null;
        }
        return spot;
    }

    /** Si algún chunk del lugar ya tiene plantas, o se está haciendo. */
    private static boolean isTouched(ServerLevel level, int x, int z) {
        for (int chunkX = x - REACH >> 4; chunkX <= x + REACH >> 4; chunkX++) {
            for (int chunkZ = z - REACH >> 4; chunkZ <= z + REACH >> 4; chunkZ++) {
                if (level.getChunkSource().chunkMap.getVisibleChunkIfPresent(ChunkPos.asLong(chunkX, chunkZ)) != null) {
                    return true;
                }
                CompoundTag saved = level.getChunkSource().chunkMap.read(new ChunkPos(chunkX, chunkZ)).join().orElse(null);
                if (saved != null && ChunkStatus.byName(saved.getString("Status")).isOrAfter(ChunkStatus.FEATURES)) {
                    return true;
                }
            }
        }
        return false;
    }

    @SubscribeEvent
    public static void onLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension() == Era.PANTANO.dimension) {
            get(level);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Era.PANTANO.dimension || level.players().isEmpty()) {
            return;
        }
        TitanSites sites = get(level);
        if (sites.craters.isEmpty()) {
            sites.advance(level, level.players().getFirst().blockPosition(), 1);
            return;
        }
        Crater crater = sites.craters.getFirst();
        if (level.getGameTime() % 40 == 0 && !isBeaten(level, crater)) {
            for (ServerPlayer player : level.players()) {
                if (Math.hypot(player.getX() - crater.center.getX(), player.getZ() - crater.center.getZ()) < ArenaMoodPayload.RANGE && player.connection.hasChannel(ArenaMoodPayload.TYPE)) {
                    PacketDistributor.sendToPlayer(player, new ArenaMoodPayload(crater.center, crater.smokes()));
                }
            }
        }
    }

    private static boolean isBeaten(ServerLevel level, Crater crater) {
        TitanArenas.Site site = TitanArenas.get(level).find(TitanKind.ARTHROPLEURA, crater.center);
        return site != null && site.isBeaten();
    }

    /** Cerca del titán casi no hay animales, y en su campo, ninguno. */
    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.SpawnPlacementCheck event) {
        ServerLevel level = event.getLevel().getLevel();
        Crater crater = level.dimension() == Era.PANTANO.dimension ? crater(level) : null;
        if (crater == null) {
            return;
        }
        double far = Math.hypot(event.getPos().getX() - crater.center.getX(), event.getPos().getZ() - crater.center.getZ());
        if (far < 64.0 || far < 130.0 && event.getRandom().nextInt(5) != 0) {
            event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
        }
    }

    private static TitanSites load(CompoundTag tag, HolderLookup.Provider registries) {
        TitanSites sites = new TitanSites();
        Spot.CODEC.listOf().parse(NbtOps.INSTANCE, tag.get("Spots")).resultOrPartial(FinalEra.LOGGER::error)
                .ifPresent(spots -> sites.craters = spots.stream().filter(spot -> spot.titan == TitanKind.ARTHROPLEURA).limit(1).map(Crater::new).toList());
        return sites;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        Stream<Spot> spots = craters.stream().map(crater -> crater.spot);
        Spot.CODEC.listOf().encodeStart(NbtOps.INSTANCE, spots.toList()).resultOrPartial(FinalEra.LOGGER::error).ifPresent(list -> tag.put("Spots", list));
        return tag;
    }
}
