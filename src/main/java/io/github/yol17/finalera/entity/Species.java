package io.github.yol17.finalera.entity;

import com.mojang.serialization.Codec;
import io.github.yol17.finalera.registry.ModEntities;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;

/** Cada especie que se puede desenterrar y clonar. */
public enum Species implements StringRepresentable {
    GASPARINISAURA("gasparinisaura", 0x687A3E, 0xD6C896, 0.3F, 0.35F, 1, 20, () -> ModEntities.GASPARINISAURA.get()),
    AMARGASAURUS("amargasaurus", 0x5C7076, 0xCE6230, 0.8F, 0.15F, 2, 40, () -> ModEntities.AMARGASAURUS.get()),
    CARNOTAURUS("carnotaurus", 0x844830, 0x522A20, 0.8F, 0.18F, 2, 40, () -> ModEntities.CARNOTAURUS.get()),
    PATAGOTITAN("patagotitan", 0x7D7262, 0x4C5A58, 1.6F, 0.08F, 3, 60, () -> ModEntities.PATAGOTITAN.get()),
    BUITRERAPTOR("buitreraptor", 0x9A5A34, 0x2E3440, 0.27F, 0.35F, 1, 20, () -> ModEntities.BUITRERAPTOR.get()),
    PATAGOPELTA("patagopelta", 0x5E6A48, 0xC2A878, 0.42F, 0.3F, 1, 30, () -> ModEntities.PATAGOPELTA.get()),
    ARCHAEOTHYRIS("archaeothyris", 0x78523A, 0x5C8C80, 0.25F, 0.35F, 1, 20, () -> ModEntities.ARCHAEOTHYRIS.get());

    public static final Codec<Species> CODEC = StringRepresentable.fromEnum(Species::values);
    private final String name;
    public final int eggColor;
    public final int spotColor;
    /** Lleva el modelo a su largo real. El Patagotitan queda en 24 m: con los 31 del animal no entraría entre los árboles. */
    public final float modelScale;
    /** Tamaño al nacer, como parte del adulto. */
    public final float hatchScale;
    /** Bloques que ocupa cada pieza del esqueleto a lo largo. */
    public final int fossilStep;
    /** Lo que tarda en llegar a adulto. */
    public final int growthTicks;
    private final Supplier<EntityType<? extends Dinosaur>> type;

    Species(String name, int eggColor, int spotColor, float modelScale, float hatchScale, int fossilStep, int growthMinutes, Supplier<EntityType<? extends Dinosaur>> type) {
        this.name = name;
        this.eggColor = eggColor;
        this.spotColor = spotColor;
        this.modelScale = modelScale;
        this.hatchScale = hatchScale;
        this.fossilStep = fossilStep;
        this.growthTicks = growthMinutes * 60 * 20;
        this.type = type;
    }

    public EntityType<? extends Dinosaur> type() {
        return type.get();
    }

    public Component displayName() {
        return Component.translatable("entity.finalera." + name);
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
