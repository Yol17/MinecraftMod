package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.entity.WallCrawler;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

/** Escorpiones o arañas sueltos en una cueva de verdad: congela el juego si alguno flota, y después filma a uno trepando. */
final class FotosEscorpion {
    private static final List<WallCrawler> ALL = new ArrayList<>();
    private static final Map<WallCrawler, Integer> FLOATING = new HashMap<>();
    private static final Set<WallCrawler> SHOWN = new HashSet<>();
    /** Cuánto se espera a que alguno flote antes de pasar a filmar. */
    private static final int WATCH = 2000;
    private static volatile boolean here;
    private static volatile int frozen;
    private static volatile boolean filming;
    private static volatile boolean over;
    private static volatile String state = "piso";
    private static String scene;
    private static int since;
    private static int frames;
    private static WallCrawler star;
    private static Goal act;
    private static int quiet;
    private static int after;

    static void tick(Minecraft mc, String name, int ticks) throws Exception {
        scene = name;
        if (ticks == 40) {
            Fotografo.onServer(mc, FotosEscorpion::arrive);
        }
        if (ticks > 60 && mc.screen != null) {
            mc.setScreen(null);
        }
        if (!here || mc.level.dimension() != Era.PANTANO.dimension) {
            return;
        }
        since++;
        if (since < 500) {
            return;
        }
        if (since == 500) {
            Fotografo.onServer(mc, FotosEscorpion::release);
        }
        if (frozen > 0) {
            // Ya está congelado: la cámara llega, se acomoda y saca la foto.
            frozen++;
            if (frozen == 30) {
                Fotografo.shoot(mc, "vuela_" + SHOWN.size());
                Fotografo.onServer(mc, player -> {
                    player.server.tickRateManager().setFrozen(false);
                    frozen = 0;
                });
            }
            return;
        }
        if (filming) {
            mc.options.fov().set(45);
            if (frames % 3 == 0) {
                Fotografo.shoot(mc, String.format("v_%03d_%s", frames / 3, state));
            }
            frames++;
        }
        if (over || since > 9000) {
            System.out.println("FOTO listo");
            mc.stop();
            return;
        }
        Fotografo.onServer(mc, FotosEscorpion::watch);
    }

    private static void arrive(ServerPlayer player) {
        ServerLevel past = player.server.getLevel(Era.PANTANO.dimension);
        past.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, player.server);
        BlockPos home = past.findClosestBiome3d(biome -> biome.is(ModBiomes.COAL_SWAMP), new BlockPos(1700, 80, 300), 6400, 64, 64).getFirst();
        BlockPos best = null;
        int most = -1;
        for (BlockPos spot : CuevasComunesTests.spots(past, home, ModBiomes.COAL_SWAMP, -20, 45, 30, 5L)) {
            int floors = EscorpionTests.floors(past, spot).size();
            if (floors > most) {
                most = floors;
                best = spot;
            }
        }
        System.out.println("FOTO cueva en " + best.toShortString() + " con " + most + " lugares");
        player.setGameMode(GameType.SPECTATOR);
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 99999, 0, false, false));
        player.teleportTo(past, best.getX() + 0.5, best.getY(), best.getZ() + 0.5, 0.0F, 0.0F);
        here = true;
    }

    private static void release(ServerPlayer player) {
        ALL.addAll(EscorpionTests.scatter(player.serverLevel(), player.blockPosition(), 16, scene.endsWith("eophrynus") ? ModEntities.EOPHRYNUS.get() : scene.endsWith("arthrolycosa") ? ModEntities.ARTHROLYCOSA.get() : ModEntities.EOSCORPIUS.get()));
        System.out.println("FOTO soltó " + ALL.size());
    }

    private static void watch(ServerPlayer player) {
        if (frozen > 0 || ALL.isEmpty() || over) {
            return;
        }
        for (WallCrawler one : ALL) {
            one.setNoActionTime(0);
            if (!filming && !one.isPerched() && one.onGround()) {
                one.climbSoon();
            }
            int count = one.isAlive() && one.isNoGravity() && !EscorpionTests.leaning(one) ? FLOATING.merge(one, 1, Integer::sum) : 0;
            if (count == 0) {
                FLOATING.remove(one);
            }
            if (!filming && since < WATCH && count >= 4 && SHOWN.size() < 4 && !SHOWN.contains(one) && look(player, one.position(), one.getYRot(), 1.9)) {
                SHOWN.add(one);
                frozen = 1;
                player.server.tickRateManager().setFrozen(true);
                System.out.println("FOTO flota en " + one.position() + " mirando a " + one.getYRot() + ", elegida " + one.isPerched() + ", ticks " + count + ", pared a " + String.format("%.2f", EscorpionTests.wall(one)));
                return;
            }
        }
        try {
            film(player);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object read(Object goal, String name) throws ReflectiveOperationException {
        Field field = goal.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(goal);
    }

    private static void film(ServerPlayer player) throws ReflectiveOperationException {
        if (since < WATCH && SHOWN.size() < 4) {
            return;
        }
        if (star == null) {
            for (WallCrawler one : ALL) {
                for (var wrapped : one.goalSelector.getAvailableGoals()) {
                    if (!wrapped.isRunning() || !wrapped.getGoal().getClass().getSimpleName().equals("WallGoal") || one.isPerched()) {
                        continue;
                    }
                    BlockPos base = (BlockPos) read(wrapped.getGoal(), "base");
                    Direction side = (Direction) read(wrapped.getGoal(), "side");
                    double far = one.position().distanceTo(Vec3.atBottomCenterOf(base));
                    double tall = (double) read(wrapped.getGoal(), "height") - base.getY();
                    if (tall < 1.3 || tall > 2.5 || far < 1.0 || far > 3.5) {
                        continue;
                    }
                    if (look(player, Vec3.atBottomCenterOf(base).add(side.getStepX() * 0.3, 1.25, side.getStepZ() * 0.3), side.toYRot(), 3.9) && seen(player, base, side, (double) read(wrapped.getGoal(), "height"))) {
                        star = one;
                        act = wrapped.getGoal();
                        filming = true;
                        System.out.println("FOTO filma en " + base.toShortString() + " hacia " + side);
                        return;
                    }
                }
            }
            return;
        }
        double base = ((BlockPos) read(act, "base")).getY();
        state = star.isPerched() ? star.getDeltaMovement().y > 0.01 ? "sube" : star.getDeltaMovement().y < -0.01 ? "baja" : "quieto" : star.isClinging() ? "roza" : star.onGround() ? "piso" : "aire";
        if (state.equals("quieto") && star.getY() > base + 1.0 && ++quiet == 60) {
            Field stay = act.getClass().getDeclaredField("stay");
            stay.setAccessible(true);
            stay.set(act, read(act, "ticks"));
        }
        if (quiet >= 60 && !star.isPerched() || frames > 900) {
            after++;
        }
        over = after > 45;
    }

    private static boolean filmingSoon() {
        return since >= WATCH || SHOWN.size() >= 4;
    }

    /** Que desde ahí se vea la pared entera, no un pedazo. */
    private static boolean seen(ServerPlayer player, BlockPos base, Direction side, double top) {
        for (double y = base.getY() + 0.2; y <= top + 0.3; y += 0.4) {
            Vec3 to = new Vec3(base.getX() + 0.5 + side.getStepX() * 0.2, y, base.getZ() + 0.5 + side.getStepZ() * 0.2);
            if (player.level().clip(new ClipContext(player.getEyePosition(), to, ClipContext.Block.VISUAL, ClipContext.Fluid.ANY, CollisionContext.empty())).getType() != HitResult.Type.MISS) {
                return false;
            }
        }
        return true;
    }

    /** Se para a esa distancia, de costado, en algún lugar desde donde se vea. */
    private static boolean look(ServerPlayer player, Vec3 at, float yaw, double away) {
        ServerLevel level = player.serverLevel();
        for (double angle : filmingSoon() ? new double[] {112, -112, 125, -125, 100, -100, 140, -140} : new double[] {80, -80, 60, -60, 100, -100, 125, -125, 150, -150, 180}) {
            for (double up : new double[] {0.5, 0.1, 1.0}) {
                double turn = Math.toRadians(yaw + angle);
                Vec3 eye = at.add(-Math.sin(turn) * away, up, Math.cos(turn) * away);
                HitResult hit = level.clip(new ClipContext(eye, at.add(0.0, 0.2, 0.0), ClipContext.Block.VISUAL, ClipContext.Fluid.ANY, CollisionContext.empty()));
                if (hit.getType() == HitResult.Type.MISS && level.isEmptyBlock(BlockPos.containing(eye))) {
                    Vec3 to = at.add(0.0, 0.15, 0.0).subtract(eye);
                    player.connection.teleport(eye.x, eye.y - player.getEyeHeight(), eye.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
                    return true;
                }
            }
        }
        return false;
    }

    private FotosEscorpion() {
    }
}
