package io.github.yol17.finalera.titan;

import com.mojang.serialization.Codec;
import io.github.yol17.finalera.world.Era;
import net.minecraft.util.StringRepresentable;

/** Los jefes. Por ahora, los tres del Carbonífero. El nombre queda grabado en los mundos: no cambiarlo. */
public enum TitanKind implements StringRepresentable {
    ARTHROPLEURA("arthropleura", Era.PANTANO),
    PHOLIDERPETON("pholiderpeton", Era.PANTANO),
    MEGANEURA("meganeura", Era.QUEMADO);

    public static final Codec<TitanKind> CODEC = StringRepresentable.fromEnum(TitanKind::values);

    private final String name;
    /** La parada donde está su campo de batalla. */
    public final Era era;

    TitanKind(String name, Era era) {
        this.name = name;
        this.era = era;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** El que se llama así, o nulo. */
    public static TitanKind of(String name) {
        for (TitanKind kind : values()) {
            if (kind.name.equals(name)) {
                return kind;
            }
        }
        return null;
    }
}
