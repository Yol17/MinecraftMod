package io.github.yol17.finalera.world;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Species;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/** Las tres épocas. Cada grieta lleva a la del animal cuyo esqueleto la abrió. */
public enum Era {
    // La primera conserva el nombre original de la dimensión, para no perder mundos ya empezados.
    COLONIA("colonia", "past"), AMARGA("amarga", "past_amarga"), ANACLETO("anacleto", "past_anacleto");

    public final String id;
    public final ResourceKey<Level> dimension;

    Era(String id, String dimension) {
        this.id = id;
        this.dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, dimension));
    }

    public static Era of(Species species) {
        return switch (species) {
            case AMARGASAURUS -> AMARGA;
            case GASPARINISAURA -> ANACLETO;
            case CARNOTAURUS -> COLONIA;
        };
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
