package io.github.yol17.finalera.ship;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/** El espacio que viaja: un cuadrado alrededor del núcleo, con algo de suelo abajo y lugar para construir arriba. */
public record Bubble(BlockPos core, int half) {
    public int down() {
        return 2 + half / 3;
    }

    public int up() {
        return half + 6;
    }

    public int side() {
        return half * 2 + 1;
    }

    public BoundingBox box() {
        return new BoundingBox(core.getX() - half, core.getY() - down(), core.getZ() - half, core.getX() + half, core.getY() + up(), core.getZ() + half);
    }

    public AABB area() {
        return AABB.of(box());
    }
}
