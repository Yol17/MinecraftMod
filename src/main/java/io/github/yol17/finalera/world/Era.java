package io.github.yol17.finalera.world;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Species;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/** Las paradas que ya se pueden visitar, de la más antigua a la más nueva; el plan entero está en {@link Period}. Cada una es su propia dimensión, sobre el mismo relieve. */
public enum Era {
    PANTANO(310, "carboniferous_310", List.of(ModBiomes.COAL_SWAMP, ModBiomes.COAL_LAGOON)),
    QUEMADO(305, "carboniferous_305", List.of(ModBiomes.BURNT_UPLAND, ModBiomes.PRIMEVAL_SEA)),
    CENIZA(230, "triassic_230", List.of(ModBiomes.ASH_VALLEY, ModBiomes.PRIMEVAL_SEA)),
    SALINA(205, "triassic_205", List.of(ModBiomes.GYPSUM_FLATS, ModBiomes.PRIMEVAL_SEA)),
    POLAR(190, "jurassic_190", List.of(ModBiomes.POLAR_FOREST, ModBiomes.PRIMEVAL_SEA)),
    SABANA(150, "jurassic_150", List.of(ModBiomes.FERN_SAVANNA, ModBiomes.PRIMEVAL_SEA)),
    LLANURA(125, "cretaceous_125", List.of(ModBiomes.RED_PLAIN, ModBiomes.ANCIENT_SEA)),
    BOSQUE(100, "cretaceous_100", List.of(ModBiomes.WET_FOREST, ModBiomes.ANCIENT_SEA)),
    DESIERTO(95, "cretaceous_95", List.of(ModBiomes.KOKORKOM, ModBiomes.ANCIENT_SEA)),
    // Conserva el nombre de la primera dimensión, para no perder mundos ya empezados.
    COSTA(70, "past", List.of(ModBiomes.KAWAS_COAST, ModBiomes.KAWAS_FOREST, ModBiomes.KAWAS_SEA));

    /** Hace cuántos millones de años fue. También la nombra en los comandos y en los archivos guardados. */
    public final int millions;
    public final ResourceKey<Level> dimension;
    /** El primero es el que la define. */
    public final List<ResourceKey<Biome>> biomes;

    Era(int millions, String dimension, List<ResourceKey<Biome>> biomes) {
        this.millions = millions;
        this.dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, dimension));
        this.biomes = biomes;
    }

    /** La época de una dimensión, o nulo si es del presente. */
    public static Era of(ResourceKey<Level> dimension) {
        for (Era era : values()) {
            if (era.dimension == dimension) {
                return era;
            }
        }
        return null;
    }

    /** La de hace tantos millones de años, o nulo si todavía no existe. */
    public static Era at(int millions) {
        for (Era era : values()) {
            if (era.millions == millions) {
                return era;
            }
        }
        return null;
    }

    /** La época en la que vivió ese animal. */
    public static Era of(Species species) {
        return with(ModBiomes.home(species));
    }

    public static Era with(ResourceKey<Biome> biome) {
        for (Era era : values()) {
            if (era.biomes.contains(biome)) {
                return era;
            }
        }
        throw new IllegalArgumentException("Ninguna época tiene " + biome.location());
    }

    /** Hasta dónde llega la burbuja de la máquina, desde el centro: un paso más por cada parada del plan. */
    public int bubble() {
        return 4 + java.util.Arrays.stream(Period.values()).flatMap(period -> period.stops.stream()).toList().indexOf(millions);
    }

    public Component title() {
        return Component.translatable("era.finalera." + millions);
    }

    public Component description() {
        return Component.translatable("era.finalera." + millions + ".text");
    }

    public Component welcome() {
        return Component.translatable("message.finalera.welcome." + millions);
    }
}
