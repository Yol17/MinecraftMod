package io.github.yol17.finalera.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.yol17.finalera.entity.Species;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * @param territory lado del territorio, en chunks: hay un solo grupo por territorio
 * @param chance    probabilidad de que un territorio esté ocupado
 * @param spacing   distancia entre animales al aparecer
 */
public record HerdConfiguration(Species species, int min, int max, int territory, float chance, int spacing, float nestChance)
        implements FeatureConfiguration {
    public static final Codec<HerdConfiguration> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Species.CODEC.fieldOf("species").forGetter(HerdConfiguration::species),
            Codec.INT.fieldOf("min").forGetter(HerdConfiguration::min),
            Codec.INT.fieldOf("max").forGetter(HerdConfiguration::max),
            Codec.INT.fieldOf("territory").forGetter(HerdConfiguration::territory),
            Codec.FLOAT.fieldOf("chance").forGetter(HerdConfiguration::chance),
            Codec.INT.fieldOf("spacing").forGetter(HerdConfiguration::spacing),
            Codec.FLOAT.fieldOf("nest_chance").forGetter(HerdConfiguration::nestChance)).apply(instance, HerdConfiguration::new));
}
