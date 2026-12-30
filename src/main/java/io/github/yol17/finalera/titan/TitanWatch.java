package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** Pone a cada titán en su campo cuando alguien se acerca, y les avisa cuando explota gas. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class TitanWatch {
    private static final int EVERY = 20;
    private static final int NEAR = 48;

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.getGameTime() % EVERY == 0L) {
            for (TitanArenas.Site site : TitanArenas.get(level).all()) {
                check(level, site);
            }
        }
    }

    private static void check(ServerLevel level, TitanArenas.Site site) {
        TitanArena arena = site.arena();
        BlockPos center = arena.center();
        if (site.isBeaten() || typeOf(arena.titan()) == null || !isLoaded(level, arena) || level.players().stream().noneMatch(player -> isNear(player, arena))) {
            site.missing = 0;
            return;
        }
        if (site.guard() != null && level.getEntity(site.guard()) != null) {
            site.missing = 0;
            return;
        }
        // Si ya tenía uno, puede estar por terminar de cargarse.
        site.missing += EVERY;
        if (site.guard() == null || site.missing >= EVERY * 4) {
            spawn(level, site);
        }
    }

    private static boolean isNear(Player player, TitanArena arena) {
        return arena.contains(player.getX(), player.getZ(), NEAR);
    }

    /** El centro y los cuatro bordes: así, si el titán no está, es que no está de verdad. */
    private static boolean isLoaded(ServerLevel level, TitanArena arena) {
        int r = arena.radius();
        for (BlockPos pos : new BlockPos[] {arena.center(), arena.center().offset(r, 0, 0), arena.center().offset(-r, 0, 0), arena.center().offset(0, 0, r), arena.center().offset(0, 0, -r)}) {
            if (!level.isPositionEntityTicking(pos)) {
                return false;
            }
        }
        return true;
    }

    /** El titán de ese campo, o nulo si esa pelea todavía no está hecha. */
    public static EntityType<? extends Titan> typeOf(TitanKind kind) {
        return kind == TitanKind.ARTHROPLEURA ? ModEntities.TITAN_ARTHROPLEURA.get() : null;
    }

    /** Lo pone a dormir en el centro. */
    public static Titan spawn(ServerLevel level, TitanArenas.Site site) {
        Titan titan = typeOf(site.arena().titan()).create(level);
        BlockPos center = site.arena().center();
        titan.moveTo(center.getX() + 0.5, center.getY(), center.getZ() + 0.5, 0.0F, 0.0F);
        titan.guard(site.arena());
        titan.reset();
        TitanArenas.get(level).setGuard(site, titan.getUUID());
        level.addFreshEntity(titan);
        return titan;
    }

    public static void onGas(ServerLevel level, Vec3 center) {
        List<Titan> near = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Titan titan && titan.isAlive() && titan.distanceToSqr(center) < 400.0) {
                near.add(titan);
            }
        }
        near.forEach(titan -> titan.onGas(center));
    }

    private TitanWatch() {
    }
}
