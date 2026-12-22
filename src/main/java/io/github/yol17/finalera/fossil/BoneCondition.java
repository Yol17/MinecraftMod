package io.github.yol17.finalera.fossil;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** Estado de conservación. Cuanto mejor, más ADN se le puede sacar. */
public enum BoneCondition implements StringRepresentable {
    INTACT("intact"), CRACKED("cracked"), BROKEN("broken");

    public static final Codec<BoneCondition> CODEC = StringRepresentable.fromEnum(BoneCondition::values);
    private final String name;

    BoneCondition(String name) {
        this.name = name;
    }

    public BoneCondition worse() {
        return this == INTACT ? CRACKED : BROKEN;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
