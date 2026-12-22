package io.github.yol17.finalera.fossil;

import net.minecraft.util.StringRepresentable;

public enum PlasterState implements StringRepresentable {
    NONE("none"), WET("wet"), DRY("dry");

    private final String name;

    PlasterState(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
