package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.client.RiftEffects;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.ship.Ruin;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Se abre cuando alguien se acerca, tira hacia adentro y, al tocarla, se cae a la base. */
public class RiftTearBlockEntity extends BlockEntity {
    /** Desde dónde se siente el tirón. */
    public static final double REACH = 5.5;
    private float open;
    private float oldOpen;

    public RiftTearBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RIFT_TEAR.get(), pos, state);
    }

    /** De 0 a 1. */
    public float open(float partial) {
        return Mth.lerp(partial, oldOpen, open);
    }

    public Vec3 heart() {
        return worldPosition.getCenter();
    }

    /** Cuánto empuja por tick a esa distancia. Caminar empuja casi el triple: siempre se puede salir. */
    public static double pull(double distance) {
        return distance >= REACH ? 0.0 : 0.010 + 0.024 * (1.0 - distance / REACH);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RiftTearBlockEntity tear) {
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(0.1, 0.9, 0.7))) {
            if (player.isAlive() && !player.isSpectator() && !player.isOnPortalCooldown()) {
                Ruin.get(player.server).enter(player);
            }
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, RiftTearBlockEntity tear) {
        tear.oldOpen = tear.open;
        tear.open = Mth.approach(tear.open, RiftEffects.around(level, tear), 0.035F);
    }
}
