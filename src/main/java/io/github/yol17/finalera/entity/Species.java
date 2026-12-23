package io.github.yol17.finalera.entity;

import com.mojang.serialization.Codec;
import io.github.yol17.finalera.registry.ModEntities;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;

/** Cada especie que se puede desenterrar y clonar. */
public enum Species implements StringRepresentable {
    GASPARINISAURA("gasparinisaura", 0x687A3E, 0xD6C896, 0.76F, 0.35F, 1, 20, () -> ModEntities.GASPARINISAURA.get()),
    AMARGASAURUS("amargasaurus", 0x5C7076, 0xCE6230, 1.34F, 0.15F, 2, 40, () -> ModEntities.AMARGASAURUS.get()),
    CARNOTAURUS("carnotaurus", 0x844830, 0x522A20, 1.45F, 0.18F, 2, 40, () -> ModEntities.CARNOTAURUS.get());

    public static final Codec<Species> CODEC = StringRepresentable.fromEnum(Species::values);
    private final String name;
    public final int eggColor;
    public final int spotColor;
    /** Lleva el modelo a su largo real: 1,7 m, 9 m y 8 m. */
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
