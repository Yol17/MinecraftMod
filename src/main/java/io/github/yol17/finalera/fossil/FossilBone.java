package io.github.yol17.finalera.fossil;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** Piezas de un esqueleto, en orden anatómico de la cabeza a la cola. */
public enum FossilBone implements StringRepresentable {
    SKULL("skull"), SPINE("spine"), RIBS("ribs"), LEG("leg"), TAIL("tail");

    public static final Codec<FossilBone> CODEC = StringRepresentable.fromEnum(FossilBone::values);
    private final String name;

    FossilBone(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
