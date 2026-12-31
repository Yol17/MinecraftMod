package io.github.yol17.finalera.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.network.ArenaMoodPayload;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.world.relief.Relief;
import java.util.Arrays;
import java.util.Comparator;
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
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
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
    /** Entre un campo y otro. */
    private static final int APART = 380;
    /** Los campos que ya están hechos, en el orden en que se buscan. */
    public static final List<TitanKind> READY = List.of(TitanKind.ARTHROPLEURA, TitanKind.PHOLIDERPETON, TitanKind.MEGANEURA);
    private static final Factory<TitanSites> FACTORY = new Factory<>(TitanSites::new, TitanSites::load);
    /** Para preguntar desde los hilos que generan el terreno. */
    private static final Map<ServerLevel, TitanSites> LIVE = java.util.Collections.synchronizedMap(new WeakHashMap<>());

    /** Un lugar elegido. "center" es el lugar vacío justo arriba del piso; "way", hacia dónde queda la llegada, y "length", a cuánto. */
    public record Spot(TitanKind titan, BlockPos center, double way, long seed, double length) {
        static final Codec<Spot> CODEC = RecordCodecBuilder.create(all -> all.group(TitanKind.CODEC.fieldOf("titan").forGetter(Spot::titan),
                BlockPos.CODEC.fieldOf("center").forGetter(Spot::center), Codec.DOUBLE.fieldOf("way").forGetter(Spot::way), Codec.LONG.fieldOf("seed").forGetter(Spot::seed),
                Codec.DOUBLE.optionalFieldOf("length", 0.0).forGetter(Spot::length)).apply(all, Spot::new));
    }

    /** Cada cuántos tics, más o menos, cae un rayo en el árbol. Las fotos lo apuran. */
    public static int strikes = 170;

    private volatile List<TitanField> fields = List.of();
    private final int[] tried = new int[TitanKind.values().length];
    /** Cuántos relieves se dan por ya medidos: con muchos, acepta los difíciles. Para las pruebas. */
    private final int before;
    /** Por qué se descartó cada candidato: bioma, relieve, cuevas, camino, ya generado. */
    private final int[][] rejected = new int[TitanKind.values().length][5];

    public TitanSites() {
        this(0);
    }

    public TitanSites(int before) {
        this.before = before;
    }

    /** Para las pruebas: que el mundo genere con estos lugares. */
    public void use(ServerLevel level) {
        LIVE.put(level, this);
    }

    public static TitanSites get(ServerLevel level) {
        TitanSites sites = level.getDataStorage().computeIfAbsent(FACTORY, "finalera_titan_sites");
        LIVE.put(level, sites);
        return sites;
    }

    /** Los campos ya elegidos de ese mundo. Sirve desde cualquier hilo. */
    public static List<TitanField> fields(ServerLevel level) {
        TitanSites sites = LIVE.get(level);
        return sites == null ? List.of() : sites.fields;
    }

    /** Donde no crece ningún árbol ni se abre ninguna laguna. */
    static boolean isCleared(ServerLevel level, BlockPos pos) {
        for (TitanField field : fields(level)) {
            if (field.isCleared(pos.getX(), pos.getZ())) {
                return true;
            }
        }
        return false;
    }

    private TitanField field(TitanKind titan) {
        return fields.stream().filter(field -> field.titan() == titan).findFirst().orElse(null);
    }

    /** Lo busca hasta encontrarlo. Para el comando y las pruebas: en el juego se busca de a poco. */
    public TitanField find(ServerLevel level, BlockPos from, TitanKind titan) {
        while (field(titan) == null && advance(level, from, titan, 64)) {
        }
        return field(titan);
    }

    public String report(TitanKind titan) {
        return tried[titan.ordinal()] + " lugares, descartados " + Arrays.toString(rejected[titan.ordinal()]);
    }

    /** Prueba algunos lugares más, de cerca a lejos. Devuelve si vale la pena seguir. */
    private boolean advance(ServerLevel level, BlockPos from, TitanKind titan, int amount) {
        double turn = Math.floorMod(level.getSeed(), 6283L) / 1000.0;
        int[] no = rejected[titan.ordinal()];
        // Mirar el bioma no cuesta nada; medir el relieve, sí: eso es lo que se cuenta.
        int cheap = no[0];
        for (int i = 0; i - (no[0] - cheap) < amount && i < amount * 40; i++) {
            int step = tried[titan.ordinal()];
            double far = Math.sqrt((double) NEAREST * NEAREST + step * 1800.0) + 12.0;
            if (far > FARTHEST) {
                return false;
            }
            double angle = turn + step * 2.399963;
            tried[titan.ordinal()]++;
            Spot spot = judge(level, from, titan, from.getX() + (int) (Math.cos(angle) * far), from.getZ() + (int) (Math.sin(angle) * far));
            if (spot != null) {
                fields = Stream.concat(fields.stream(), Stream.of(TitanField.of(spot))).toList();
                setDirty();
                FinalEra.LOGGER.info("Campo de {} en {}: {}", titan.getSerializedName(), spot.center.toShortString(), report(titan));
                return false;
            }
        }
        return true;
    }

    private static int height(ServerLevel level, double x, double z) {
        Relief relief = ReliefTerrain.of(level);
        if (relief != null) {
            return relief.at(Mth.floor(x), Mth.floor(z)).feet();
        }
        return level.getChunkSource().getGenerator().getBaseHeight(Mth.floor(x), Mth.floor(z), Heightmap.Types.OCEAN_FLOOR_WG, level, level.getChunkSource().randomState());
    }

    /** El bioma donde vive cada uno. */
    public static ResourceKey<Biome> biome(TitanKind titan) {
        return switch (titan) {
            case ARTHROPLEURA -> ModBiomes.COAL_SWAMP;
            case PHOLIDERPETON -> ModBiomes.CALAMITES_MARSH;
            case MEGANEURA -> ModBiomes.BURNT_UPLAND;
        };
    }

    /** En el relieve nuevo el pantano y el cañaveral se mezclan en manchas: alrededor puede haber del otro. */
    private static boolean blends(ServerLevel level, TitanKind titan, int x, int z) {
        var around = level.getUncachedNoiseBiome(x >> 2, 17, z >> 2);
        return titan != TitanKind.MEGANEURA && ReliefTerrain.of(level) != null && (around.is(ModBiomes.COAL_SWAMP) || around.is(ModBiomes.CALAMITES_MARSH));
    }

    private Spot judge(ServerLevel level, BlockPos from, TitanKind titan, int x, int z) {
        int[] no = rejected[titan.ordinal()];
        boolean marsh = titan == TitanKind.PHOLIDERPETON;
        for (TitanField other : fields) {
            if (other.far(x, z) < APART) {
                no[0]++;
                return null;
            }
        }
        for (int ring = 0; ring <= 2; ring++) {
            for (int i = 0; i < (ring == 0 ? 1 : 8); i++) {
                double angle = i * Math.PI / 4.0;
                double far = ring * (marsh ? 24 : 36);
                if (!level.getUncachedNoiseBiome(x + (int) (Math.cos(angle) * far) >> 2, 17, z + (int) (Math.sin(angle) * far) >> 2).is(biome(titan)) && !(ring == 2 && blends(level, titan, x + (int) (Math.cos(angle) * far), z + (int) (Math.sin(angle) * far)))) {
                    no[0]++;
                    return null;
                }
            }
        }
        int measured = before + tried[titan.ordinal()] - no[0];
        int least = 999;
        int most = 0;
        int sum = 0;
        int count = 0;
        for (int ring = 0; ring <= (marsh ? 48 : 64); ring += 16) {
            for (int i = 0; i < (ring == 0 ? 1 : 8); i++) {
                double angle = i * Math.PI / 4.0 + ring * 0.02;
                int here = height(level, x + Math.cos(angle) * ring, z + Math.sin(angle) * ring);
                least = Math.min(least, here);
                most = Math.max(most, here);
                sum += here;
                count++;
                // Cuanto más lejos hay que ir a buscar, menos exigente. Los bajos inundados se rellenan. Más de 70, el cañaveral ya no se inunda.
                if (marsh ? least < (measured < 150 ? 58 : 54) || most > (measured < 150 ? 70 : 73)
                        : least < (measured < 150 ? 58 : 55) || most > (titan == TitanKind.MEGANEURA ? 120 : 90) || most - least > (measured < 150 ? 12 : measured < 450 ? 16 : 21)) {
                    no[1]++;
                    return null;
                }
            }
        }
        int floor = marsh ? MudLagoon.LEVEL : titan == TitanKind.MEGANEURA ? Math.max(65, Math.round(sum / (float) count)) : Math.max(66, Math.round(sum / (float) count)) + Crater.RAISED - Crater.DEEP;
        double way = Math.atan2(from.getZ() - z, from.getX() - x);
        double far = Math.hypot(from.getX() - x, from.getZ() - z);
        Spot spot = new Spot(titan, new BlockPos(x, floor, z), way, Mth.getSeed(x, floor, z) ^ level.getSeed(), far);
        TitanField field = TitanField.of(spot);
        for (CaveSite.Kind kind : CaveSite.Kind.values()) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    CaveSite site = CaveSites.nearest(level, kind, new BlockPos(x + dx * field.reach(), 0, z + dz * field.reach()), 0);
                    if (site != null && site.top() > floor - field.depth() && field.meets(site)) {
                        no[2]++;
                        return null;
                    }
                }
            }
        }
        // Que se llegue caminando desde donde aparece la máquina, sin cruzar un mar.
        int sea = 0;
        for (double step = 64.0; step < far; step += 32.0) {
            sea = height(level, x + Math.cos(way) * step, z + Math.sin(way) * step) < 54 ? sea + 1 : 0;
            if (sea > 2) {
                no[3]++;
                return null;
            }
        }
        if (isCrossed(level, field)) {
            no[3]++;
            return null;
        }
        // Y que los caminos no terminen adentro del agua.
        for (int trail = 0; trail < 3; trail++) {
            for (double along = 74.0; along < field.trail - 6.0; along += 9.0) {
                BlockPos here = field.onTrail(trail, along);
                int ground = height(level, here.getX(), here.getZ());
                if (ground < (marsh ? 54 : 56) || marsh && ground > 73) {
                    no[3]++;
                    return null;
                }
            }
        }
        if (titan == TitanKind.MEGANEURA && isSteep(level, field)) {
            no[3]++;
            return null;
        }
        if (isTouched(level, x, z, field.reach())) {
            no[4]++;
            return null;
        }
        return spot;
    }

    /** La meseta tiene barrancos: que ninguno corte los caminos. */
    private static boolean isSteep(ServerLevel level, TitanField field) {
        for (int trail = 0; trail < 3; trail++) {
            int last = Integer.MIN_VALUE;
            for (double along = field.end(); along < field.trail; along += 2.0) {
                BlockPos here = field.onTrail(trail, along);
                int ground = height(level, here.getX(), here.getZ());
                if (last != Integer.MIN_VALUE && Math.abs(ground - last) > 2) {
                    return true;
                }
                last = ground;
            }
        }
        return false;
    }

    /** Si un río pasa por el campo o corta un camino: el campo taparía el agua. */
    private static boolean isCrossed(ServerLevel level, TitanField field) {
        Relief relief = ReliefTerrain.of(level);
        if (relief == null) {
            return false;
        }
        for (int dx = -(int) field.end(); dx <= field.end(); dx += 5) {
            for (int dz = -(int) field.end(); dz <= field.end(); dz += 5) {
                io.github.yol17.finalera.world.relief.Spot spot = relief.at(field.center.getX() + dx, field.center.getZ() + dz);
                // Una laguna quieta se puede tapar; un río, no.
                if (Math.hypot(dx, dz) < field.end() && spot.river < 0.5 && !spot.still) {
                    return true;
                }
            }
        }
        for (int trail = 0; trail < 3; trail++) {
            for (double along = field.end(); along < field.trail; along += 3.0) {
                BlockPos here = field.onTrail(trail, along);
                // Un arroyo playo se cruza caminando; un río, no.
                io.github.yol17.finalera.world.relief.Spot spot = relief.at(here.getX(), here.getZ());
                if (spot.water - spot.feet() > 2 || spot.river < 2.0 && spot.wide > 7.0) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Si algún chunk del lugar ya tiene plantas, o se está haciendo. */
    private static boolean isTouched(ServerLevel level, int x, int z, int reach) {
        for (int chunkX = x - reach >> 4; chunkX <= x + reach >> 4; chunkX++) {
            for (int chunkZ = z - reach >> 4; chunkZ <= z + reach >> 4; chunkZ++) {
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

    private static boolean hasFields(ServerLevel level) {
        return READY.stream().anyMatch(titan -> titan.era.dimension == level.dimension());
    }

    @SubscribeEvent
    public static void onLoad(LevelEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && hasFields(level)) {
            get(level);
        }
    }

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !hasFields(level) || level.players().isEmpty()) {
            return;
        }
        TitanSites sites = get(level);
        for (TitanKind titan : READY) {
            if (titan.era.dimension == level.dimension() && sites.field(titan) == null && sites.advance(level, level.players().getFirst().blockPosition(), titan, 1)) {
                break;
            }
        }
        for (TitanField field : sites.fields) {
            if (field instanceof StormTree tree && level.random.nextInt(strikes) == 0) {
                strike(level, tree);
            }
        }
        if (level.getGameTime() % 40 != 0) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            // Solo el más cercano: dos ambientes a la vez se pisarían.
            TitanField near = sites.fields.stream().filter(field -> !isBeaten(level, field)).min(Comparator.comparingDouble(field -> field.far(player.getX(), player.getZ()))).orElse(null);
            if (near != null && near.far(player.getX(), player.getZ()) < ArenaMoodPayload.RANGE && player.connection.hasChannel(ArenaMoodPayload.TYPE)) {
                PacketDistributor.sendToPlayer(player, new ArenaMoodPayload(near.titan().ordinal(), near.center, near.smokes()));
            }
        }
    }

    /** La tormenta fija: cada tanto cae un rayo en una punta. Es solo para ver; los de la pelea los maneja el titán. */
    private static void strike(ServerLevel level, StormTree tree) {
        TitanArenas.Site site = TitanArenas.get(level).find(tree.titan(), tree.center);
        if (site != null && (site.isBeaten() || site.guard() != null && level.getEntity(site.guard()) instanceof Titan titan && !titan.isAsleep())) {
            return;
        }
        BlockPos tip = tree.tips().get(level.random.nextInt(tree.tips().size()));
        if (level.players().stream().noneMatch(player -> tree.far(player.getX(), player.getZ()) < 240.0) || !level.isPositionEntityTicking(tip)) {
            return;
        }
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        bolt.moveTo(Vec3.atBottomCenterOf(tip));
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
    }

    private static boolean isBeaten(ServerLevel level, TitanField field) {
        TitanArenas.Site site = TitanArenas.get(level).find(field.titan(), field.center);
        return site != null && site.isBeaten();
    }

    /** Cerca del titán casi no hay animales, y en su campo, ninguno. */
    @SubscribeEvent
    public static void onSpawn(MobSpawnEvent.SpawnPlacementCheck event) {
        for (TitanField field : fields(event.getLevel().getLevel())) {
            double far = field.far(event.getPos().getX(), event.getPos().getZ());
            if (far < 64.0 || far < 130.0 && event.getRandom().nextInt(5) != 0) {
                event.setResult(MobSpawnEvent.SpawnPlacementCheck.Result.FAIL);
            }
        }
    }

    private static TitanSites load(CompoundTag tag, HolderLookup.Provider registries) {
        TitanSites sites = new TitanSites();
        Spot.CODEC.listOf().parse(NbtOps.INSTANCE, tag.get("Spots")).resultOrPartial(FinalEra.LOGGER::error)
                .ifPresent(spots -> sites.fields = spots.stream().filter(spot -> READY.contains(spot.titan)).map(TitanField::of).toList());
        return sites;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        Stream<Spot> spots = fields.stream().map(field -> field.spot);
        Spot.CODEC.listOf().encodeStart(NbtOps.INSTANCE, spots.toList()).resultOrPartial(FinalEra.LOGGER::error).ifPresent(list -> tag.put("Spots", list));
        return tag;
    }
}
