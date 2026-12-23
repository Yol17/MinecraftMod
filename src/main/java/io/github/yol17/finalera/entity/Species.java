package io.github.yol17.finalera.entity;

import com.mojang.serialization.Codec;
import io.github.yol17.finalera.registry.ModEntities;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;

/** Cada especie que se puede desenterrar y clonar. */
public enum Species implements StringRepresentable {
    GASPARINISAURA("gasparinisaura", 0x687A3E, 0xD6C896, () -> ModEntities.GASPARINISAURA.get()),
    AMARGASAURUS("amargasaurus", 0x5C7076, 0xCE6230, () -> ModEntities.AMARGASAURUS.get()),
    CARNOTAURUS("carnotaurus", 0x844830, 0x522A20, () -> ModEntities.CARNOTAURUS.get());

    public static final Codec<Species> CODEC = StringRepresentable.fromEnum(Species::values);
    private final String name;
    public final int eggColor;
    public final int spotColor;
    private final Supplier<EntityType<? extends Dinosaur>> type;

    Species(String name, int eggColor, int spotColor, Supplier<EntityType<? extends Dinosaur>> type) {
        this.name = name;
        this.eggColor = eggColor;
        this.spotColor = spotColor;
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
