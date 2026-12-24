package io.github.yol17.finalera.ship;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Cosas comunes a todos los viajes. */
public final class Voyage {
    /** Sin avisar a los vecinos ni soltar objetos: nada se tiene que romper a mitad de la mudanza. */
    static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** Lleva a uno. La pantalla del viaje tapa la llegada, así que mientras tanto nada lo lastima. */
    public static Entity carry(Entity traveler, ServerLevel to, Vec3 spot) {
        if (traveler instanceof Player player) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 220, 4, false, false));
        }
        return traveler.changeDimension(new DimensionTransition(to, spot, Vec3.ZERO, traveler.getYRot(), traveler.getXRot(), DimensionTransition.PLACE_PORTAL_TICKET));
    }

    private Voyage() {
    }
}
