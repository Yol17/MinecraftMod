package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModEntities;
import java.util.ArrayList;
import java.util.List;
import io.github.yol17.finalera.world.TestTree;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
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
        // Si quedó algo roto y ya nadie pelea ahí, se arregla solo.
        if (!site.scars.isEmpty() && isLoaded(level, arena) && (site.guard() == null || level.getEntity(site.guard()) instanceof Titan titan && titan.isAsleep())) {
            site.scars.healAll(level);
            TitanArenas.get(level).setDirty();
        }
        if (arena.titan() == TitanKind.MEGANEURA && !site.isTest() && !site.isBeaten() && arena.points(TitanArena.HOLLOW).isEmpty() && isLoaded(level, arena) && level.players().stream().anyMatch(player -> isNear(player, arena))) {
            TestTree.hollowOut(level, center);
        }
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
        return switch (kind) {
            case ARTHROPLEURA -> ModEntities.TITAN_ARTHROPLEURA.get();
            case PHOLIDERPETON -> ModEntities.TITAN_PHOLIDERPETON.get();
            case MEGANEURA -> ModEntities.TITAN_MEGANEURA.get();
        };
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

    /** Si ese lugar es del campo de un titán. Las cuevas de abajo no cuentan. */
    public static boolean isField(ServerLevel level, BlockPos pos) {
        return TitanArenas.get(level).all().stream().anyMatch(site -> site.arena().contains(pos.getX(), pos.getZ(), 2.0) && pos.getY() > site.arena().center().getY() - 12);
    }

    /** Si ese barro de más todavía tiene que estar: hay un titán peleando que creció su laguna hasta ahí. */
    public static boolean isFlooded(ServerLevel level, BlockPos pos) {
        for (TitanArenas.Site site : TitanArenas.get(level).all()) {
            if (site.arena().contains(pos.getX(), pos.getZ(), 4.0) && site.guard() != null && level.getEntity(site.guard()) instanceof Titan titan && titan.floods()) {
                return true;
            }
        }
        return false;
    }

    /** Peleando en el árbol, caerse duele pero no mata: siempre se puede volver a subir. */
    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player && !player.level().isClientSide && !player.level().getEntitiesOfClass(TitanMeganeura.class, player.getBoundingBox().inflate(130.0),
                titan -> !titan.isAsleep() && titan.fights(player)).isEmpty()) {
            event.setDistance(Math.min(event.getDistance(), 3.0F + TitanConfig.SKY_FALL.get().floatValue()));
        }
    }

    /** El que está agarrado no se baja agachándose. */
    @SubscribeEvent
    public static void onDismount(EntityMountEvent event) {
        if (event.isDismounting() && event.getEntityBeingMounted() instanceof Titan titan && !event.getLevel().isClientSide && titan.holds(event.getEntityMounting())) {
            event.setCanceled(true);
        }
    }

    /** Si se va del mundo agarrado, lo suelta antes: si no, se llevaría al titán. */
    @SubscribeEvent
    public static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity().getVehicle() instanceof Titan titan) {
            titan.free(false);
        }
    }

    private TitanWatch() {
    }
}
