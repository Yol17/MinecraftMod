package io.github.yol17.finalera.world;

import io.github.yol17.finalera.FinalEra;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Una dimensión por período. Dentro de cada una, el esqueleto decide a qué bioma se llega. */
public enum Era {
    // Conserva el nombre original de la dimensión, para no perder mundos ya empezados.
    CRETACICO("cretacico", "past");

    public final String id;
    public final ResourceKey<Level> dimension;

    Era(String id, String dimension) {
        this.id = id;
        this.dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, dimension));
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

    public Component welcome() {
        return Component.translatable("message.finalera.welcome." + id);
    }
}
