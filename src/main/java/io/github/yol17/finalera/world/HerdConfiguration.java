package io.github.yol17.finalera.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.yol17.finalera.entity.Species;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * @param territory lado del territorio, en chunks: hay un solo grupo por territorio, sea de la especie que sea
 * @param chance    probabilidad de que un territorio esté ocupado
 */
public record HerdConfiguration(ResourceKey<Biome> biome, List<Group> groups, int territory, float chance) implements FeatureConfiguration {
    /** @param spacing distancia entre animales al aparecer */
    public record Group(Species species, int weight, int min, int max, int spacing, float nestChance) {
        public static final Codec<Group> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Species.CODEC.fieldOf("species").forGetter(Group::species),
                Codec.INT.fieldOf("weight").forGetter(Group::weight),
                Codec.INT.fieldOf("min").forGetter(Group::min),
                Codec.INT.fieldOf("max").forGetter(Group::max),
                Codec.INT.fieldOf("spacing").forGetter(Group::spacing),
                Codec.FLOAT.fieldOf("nest_chance").forGetter(Group::nestChance)).apply(instance, Group::new));
    }

    public static final Codec<HerdConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceKey.codec(Registries.BIOME).fieldOf("biome").forGetter(HerdConfiguration::biome),
            Group.CODEC.listOf().fieldOf("groups").forGetter(HerdConfiguration::groups),
            Codec.INT.fieldOf("territory").forGetter(HerdConfiguration::territory),
            Codec.FLOAT.fieldOf("chance").forGetter(HerdConfiguration::chance)).apply(instance, HerdConfiguration::new));

    public Group pick(int roll) {
        int left = Math.floorMod(roll, groups.stream().mapToInt(Group::weight).sum());
        for (Group group : groups) {
            left -= group.weight();
            if (left < 0) {
                return group;
            }
        }
        return groups.getLast();
    }
}
