package io.github.yol17.finalera.gametest;

import com.mojang.datafixers.util.Pair;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Quién vive en cada bioma del Carbonífero: cada especie donde va, y en ningún otro lado. */
@GameTestHolder(FinalEra.MOD_ID)
@PrefixGameTestTemplate(false)
public class RepartoTests {
    /** Especie, frecuencia y cuántos juntos. La misma tabla que REPARTO en tools/generar_recursos.py, más los dos mares. */
    private static final Map<ResourceKey<Biome>, Set<String>> HOMES = Map.of(
            ModBiomes.COAL_SWAMP, Set.of("melanedaphodon 10 2-4", "anthracodromeus 9 1-2", "arthropleura 8 1-1", "amphibamus 4 1-2", "mazothairos 10 1-3", "eophrynus 9 1-2",
                    "tullimonstrum 4 1-3", "amphicentrum 4 2-4"),
            ModBiomes.CALAMITES_MARSH, Set.of("amphibamus 14 3-5", "phlegethontia 12 1-2", "hibbertopterus 10 1-2", "pholiderpeton 10 1-1", "mazothairos 6 1-2", "amphicentrum 5 2-4",
                    "tullimonstrum 4 1-3"),
            ModBiomes.COAL_LAGOON, Set.of("orthacanthus 10 1-1", "strepsodus 8 1-1", "tullimonstrum 10 2-5", "amphicentrum 9 3-6", "bandringa 8 1-3"),
            ModBiomes.PANGEA_RANGE, Set.of("carbonodraco 10 1-2", "acantherpestes 10 1-2", "arthrolycosa 10 1-2", "elonichthys 12 4-8", "rhabdoderma 5 1-1", "megalichthys 8 1-1"),
            ModBiomes.BURNT_UPLAND, Set.of("ianthasaurus 10 1-3", "ianthodon 8 1-2", "desmatodon 8 2-3", "ophiacodon 4 1-1", "meganeura 8 1-2", "stenodictya 4 1-2"),
            ModBiomes.LAST_REFUGE, Set.of("petrolacosaurus 12 2-3", "megarachne 10 1-2", "limnoscelis 7 1-1", "arthropleura 7 1-1", "ophiacodon 4 1-1", "stenodictya 14 1-3", "actiobates 8 1-2", "diplocaulus 10 1-2"),
            ModBiomes.PANGEA_RANGE_305, Set.of("desmatodon 8 1-2", "petrolacosaurus 8 1-2", "archaeothyris 8 1-1", "gnathorhiza 10 1-2"),
            ModBiomes.CRINOID_SEA, Set.of("iniopteryx 10 3-6", "goniatite 10 3-6", "trilobite 14 2-5", "dracopristis 10 1-1", "listracanthus 6 1-1", "edestus 3 1-1", "orthocone 9 1-2"),
            ModBiomes.TIDAL_SHORE, Set.of("hibbertopterus 8 1-1", "eophrynus 6 1-1", "amphicentrum 8 2-4"),
            ModBiomes.PANTHALASSA, Set.of("goniatite 14 4-8", "iniopteryx 6 2-4", "stethacanthus 10 1-2", "orthocone 6 1-2", "edestus 4 1-1", "listracanthus 3 1-1"));

    private static String name(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
    }

    @GameTest(template = "prueba_vacia", batch = "reparto")
    public static void cadaEspecieEnSuBioma(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        Set<String> carboniferous = new HashSet<>();
        HOMES.values().forEach(group -> group.forEach(line -> carboniferous.add(line.split(" ")[0])));
        for (Map.Entry<ResourceKey<Biome>, Biome> entry : biomes.entrySet()) {
            Set<String> found = new TreeSet<>();
            for (MobCategory category : MobCategory.values()) {
                for (MobSpawnSettings.SpawnerData data : entry.getValue().getMobSettings().getMobs(category).unwrap()) {
                    helper.assertTrue(!HOMES.containsKey(entry.getKey()) || data.type.getCategory() == category, data.type + " está anotado como " + category);
                    boolean ours = BuiltInRegistries.ENTITY_TYPE.getKey(data.type).getNamespace().equals(FinalEra.MOD_ID);
                    if (HOMES.containsKey(entry.getKey()) || ours && carboniferous.contains(name(data.type))) {
                        helper.assertTrue(found.add(name(data.type) + " " + data.getWeight().asInt() + " " + data.minCount + "-" + data.maxCount), "Repetido: " + data);
                    }
                }
            }
            // En los biomas de las otras épocas no tiene que haber ninguno.
            Set<String> wanted = new TreeSet<>(HOMES.getOrDefault(entry.getKey(), Set.of()));
            helper.assertTrue(found.equals(wanted), entry.getKey().location() + " tiene " + found + " y van " + wanted);
        }
        // Y cada parada usa los biomas que le tocan: la cordillera de una no aparece en la otra.
        for (Era era : List.of(Era.PANTANO, Era.QUEMADO)) {
            Set<ResourceKey<Biome>> used = PasadoTests.past(helper, era).getChunkSource().getGenerator().getBiomeSource().possibleBiomes().stream()
                    .map(biome -> biome.unwrapKey().orElseThrow()).collect(Collectors.toSet());
            helper.assertTrue(used.equals(Set.copyOf(era.biomes)), era + " usa " + used);
            helper.assertTrue(HOMES.keySet().containsAll(used), era + " tiene un bioma sin reparto: " + used);
        }
        helper.succeed();
    }

    private static void populated(GameTestHelper helper, Era era, ResourceKey<Biome> key, double least, double most) {
        ServerLevel past = PasadoTests.past(helper, era);
        MobSpawnSettings spawns = past.registryAccess().registryOrThrow(Registries.BIOME).getOrThrow(key).getMobSettings();
        Map<String, Integer> fits = new TreeMap<>();
        Map<String, Integer> born = new TreeMap<>();
        for (MobCategory category : MobCategory.values()) {
            spawns.getMobs(category).unwrap().forEach(data -> fits.put(name(data.type), 0));
        }
        // Los que aparecen junto con el terreno.
        List<Entity> newborn = new ArrayList<>();
        Consumer<EntityJoinLevelEvent> census = event -> {
            if (event.getLevel() == past && event.getEntity().getType().getCategory() == MobCategory.CREATURE) {
                newborn.add(event.getEntity());
            }
        };
        int columns = 0;
        int wet = 0;
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, EntityJoinLevelEvent.class, census);
        try {
            // Tres lugares lejos de donde miran las otras pruebas, para contar terreno recién hecho.
            for (int place = 1; place <= 3; place++) {
                Pair<BlockPos, Holder<Biome>> found = past.findClosestBiome3d(biome -> biome.is(key), new BlockPos(place * 5000, 80, 0), 6400, 64, 64);
                helper.assertTrue(found != null, "No aparece " + key.location());
                BlockPos center = found.getFirst();
                var relief = io.github.yol17.finalera.world.ReliefTerrain.of(past);
                if (relief != null && ModBiomes.isRange(found.getSecond())) {
                    // La cordillera de verdad, no la primera loma suelta.
                    for (int i = 0; i < 20000; i++) {
                        int x = place * 5000 + (int) (Math.cos(i * 2.4) * Math.sqrt(i) * 30.0);
                        int z = (int) (Math.sin(i * 2.4) * Math.sqrt(i) * 30.0);
                        if (relief.at(x, z).base > 104.0 && relief.at(x + 90, z).base > 92.0 && relief.at(x - 90, z).base > 92.0 && relief.at(x, z + 90).base > 92.0 && relief.at(x, z - 90).base > 92.0) {
                            center = new BlockPos(x, 80, z);
                            break;
                        }
                    }
                }
                // Hacia adentro, si se puede: en el borde se mezclan los del bioma de al lado.
                for (int[] step : new int[][] {{0, 160}, {0, -160}, {160, 0}, {-160, 0}, {0, 80}, {0, -80}, {80, 0}, {-80, 0}}) {
                    if (past.getBiome(center.offset(step[0], 0, step[1])).is(key) && past.getBiome(center.offset(step[0] * 3 / 2, 0, step[1] * 3 / 2)).is(key)) {
                        center = center.offset(step[0], 0, step[1]);
                        break;
                    }
                }
                int startX = (center.getX() >> 4) - 4 << 4;
                int startZ = (center.getZ() >> 4) - 4 << 4;
                for (int x = startX; x < startX + 128; x += 2) {
                    for (int z = startZ; z < startZ + 128; z += 2) {
                        past.getChunk(x >> 4, z >> 4);
                        BlockPos top = new BlockPos(x, past.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                        if (!past.getBiome(top).is(key)) {
                            continue;
                        }
                        columns++;
                        wet += past.getFluidState(top.below()).isEmpty() ? 0 : 1;
                        for (MobCategory category : MobCategory.values()) {
                            boolean swims = category == MobCategory.WATER_CREATURE || category == MobCategory.WATER_AMBIENT;
                            BlockPos spot = swims ? top.below() : top;
                            for (MobSpawnSettings.SpawnerData data : spawns.getMobs(category).unwrap()) {
                                if (SpawnPlacements.isSpawnPositionOk(data.type, past, spot) && SpawnPlacements.checkSpawnRules(data.type, past, MobSpawnType.NATURAL, spot, past.getRandom())) {
                                    fits.merge(name(data.type), 1, Integer::sum);
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            NeoForge.EVENT_BUS.unregister(census);
        }
        for (Entity animal : newborn) {
            if (past.getBiome(animal.blockPosition()).is(key)) {
                born.merge(name(animal.getType()), 1, Integer::sum);
            }
        }
        // Una columna de cada cuatro: 64 por chunk. Los de tierra se reparten en lo que está seco.
        double chunks = columns / 64.0;
        int animals = born.values().stream().mapToInt(Integer::intValue).sum();
        double density = animals * 6400.0 / Math.max(1, columns - wet);
        String report = era.millions + " " + key.location().getPath() + ": " + (int) chunks + " chunks, agua " + wet * 100 / Math.max(1, columns) + "%, lugares " + fits + " de " + columns
                + "; nacieron " + born + ", " + (int) density + " cada 100 chunks de tierra";
        System.out.println("BIOMA a reparto " + report);
        helper.assertTrue(chunks > 20, "Poco bioma para medir: " + report);
        fits.forEach((animal, places) -> helper.assertTrue(places > 0, "No tiene dónde aparecer: " + animal + "; " + report));
        helper.assertTrue(density >= least && density <= most, "Vacío o demasiado lleno: " + report);
    }

    /** Cada especie tiene lugar en cada uno de sus biomas, y ninguno queda vacío ni amontonado. */
    @GameTest(template = "prueba_vacia", batch = "reparto310", timeoutTicks = 12000)
    public static void todosTienenLugarEn310(GameTestHelper helper) {
        populated(helper, Era.PANTANO, ModBiomes.COAL_SWAMP, 15, 150);
        populated(helper, Era.PANTANO, ModBiomes.CALAMITES_MARSH, 15, 150);
        populated(helper, Era.PANTANO, ModBiomes.PANGEA_RANGE, 10, 150);
        // En la laguna son todos de agua: no nacen con el terreno, van llegando. En la orilla puede haber alguno del pantano.
        populated(helper, Era.PANTANO, ModBiomes.COAL_LAGOON, 0, 1000);
        helper.succeed();
    }

    @GameTest(template = "prueba_vacia", batch = "reparto305", timeoutTicks = 12000)
    public static void todosTienenLugarEn305(GameTestHelper helper) {
        populated(helper, Era.QUEMADO, ModBiomes.BURNT_UPLAND, 15, 150);
        populated(helper, Era.QUEMADO, ModBiomes.LAST_REFUGE, 15, 150);
        populated(helper, Era.QUEMADO, ModBiomes.PANGEA_RANGE_305, 10, 150);
        helper.succeed();
    }
}
