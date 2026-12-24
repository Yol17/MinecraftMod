package io.github.yol17.finalera.entity;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Lo que la mesa de genes le puede agregar a un huevo. Cada clon lleva uno solo. */
public enum Trait implements StringRepresentable {
    SWIFT("swift"),
    STRONG("strong"),
    TOUGH("tough"),
    GIANT("giant"),
    GENTLE("gentle");

    public static final Codec<Trait> CODEC = StringRepresentable.fromEnum(Trait::values);
    private final String id;

    Trait(String id) {
        this.id = id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public Component title() {
        return Component.translatable("trait.finalera." + id);
    }

    public Component describe() {
        return Component.translatable("trait.finalera." + id + ".text");
    }
}
