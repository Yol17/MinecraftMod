package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.client.StormCloud;
import io.github.yol17.finalera.ship.Fleet;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.ship.Landing;
import io.github.yol17.finalera.ship.Ruin;
import io.github.yol17.finalera.ship.Shell;
import io.github.yol17.finalera.world.Era;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.Vec3;

/** La ruina de lejos, de cerca y de noche; después se cae por la grieta y se mira la misma concha en el pasado. */
final class FotosRuina {
    /** Desde dónde se mira, contando desde el núcleo, hacia dónde, y a qué hora. */
    private record View(String name, boolean past, double x, double up, double z, double toX, double toY, double toZ, long hour, boolean strike) {
    }

    private static final View[] VIEWS = {
            new View("1_lejos", false, 95.0, 22.0, 95.0, -8.0, 34.0, 0.0, 5000L, true),
            new View("2_cerca", false, 16.0, 9.0, 27.0, -9.0, 8.0, 0.0, 5000L, false),
            new View("3_boca", false, 9.0, 1.7, 1.0, -4.0, 2.2, 0.0, 5000L, false),
            new View("4_grieta", false, 1.2, 1.7, 0.4, -4.0, 1.5, 0.0, 5000L, false),
            new View("5_noche", false, 34.0, 12.0, 44.0, -6.0, 24.0, 0.0, 17500L, false),
            new View("6_caida", true, 18.0, 9.0, 27.0, -9.0, 7.0, 0.0, 5000L, false),
            new View("7_caida_noche", true, 18.0, 7.0, 22.0, -9.0, 7.0, 0.0, 17500L, false)};
    private static BlockPos core;
    private static BlockPos fallen;
    private static int view = -1;
    private static int since;
    private static boolean falling;
    private static int inside;

    static long seed(String scene) {
        return SEEDS[scene.charAt(scene.length() - 1) - 'a'];
    }

    private static final long[] SEEDS = {4L, 3L, 1L};

    static void tick(Minecraft mc, int ticks) throws Exception {
        if (ticks == 40) {
            Fotografo.onServer(mc, player -> {
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                player.server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, player.server);
                player.server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, player.server);
                core = Ruin.get(player.server).raise(player.server.overworld());
                System.out.println("FOTO ruina en " + core.toShortString() + ", comienzo en " + player.server.overworld().getSharedSpawnPos().toShortString() + ", forma " + Shell.shapeOf(player.server));
            });
        }
        if (mc.screen != null && ticks > 60 && !falling && !(mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen)) {
            mc.setScreen(null);
        }
        if (core == null) {
            return;
        }
        if (falling) {
            if (mc.screen instanceof io.github.yol17.finalera.client.screen.TimeTunnelScreen && ++inside == 70) {
                Fotografo.shoot(mc, "ruina_55_tunel");
            }
            if (mc.level.dimension() == Interior.LEVEL && mc.screen == null && ++since > 160) {
                Fotografo.shoot(mc, "ruina_56_adentro");
                Fotografo.onServer(mc, player -> fallen = Fleet.get(player.server).of(player.getUUID()).pos());
                falling = false;
                next(mc);
            }
            return;
        }
        if (view < 0) {
            next(mc);
            return;
        }
        since++;
        int ready = view == 0 ? 800 : view == 5 ? 700 : 200;
        View now = VIEWS[view];
        if (since >= ready && (!now.strike || StormCloud.isStriking() || since > ready + 700)) {
            Fotografo.shoot(mc, "ruina_" + now.name);
            if (view == 4) {
                // A la grieta.
                falling = true;
                since = 0;
                Fotografo.onServer(mc, player -> {
                    BlockPos door = Shell.form(player.server, Shell.shapeOf(player.server), true).door();
                    player.connection.teleport(core.getX() + door.getX() + 0.5, core.getY() + 0.5, core.getZ() + 0.5, 90.0F, 0.0F);
                });
                return;
            }
            next(mc);
        }
    }

    private static void next(Minecraft mc) {
        view++;
        since = 0;
        if (view == VIEWS.length) {
            System.out.println("FOTO listo");
            Runtime.getRuntime().halt(0);
        }
        View now = VIEWS[view];
        Fotografo.onServer(mc, player -> look(player, now));
    }

    private static void look(ServerPlayer player, View now) {
        ServerLevel level = now.past ? player.server.getLevel(Era.PANTANO.dimension) : player.server.overworld();
        BlockPos from = now.past ? fallen : core;
        player.server.overworld().setDayTime(now.hour);
        level.setDayTime(now.hour);
        Vec3 eye = Vec3.atBottomCenterOf(from).add(now.x, now.up, now.z);
        double floor = Landing.ground(level, (int) Math.floor(eye.x), (int) Math.floor(eye.z)).getY() + 3.0;
        if (now.up > 3.0 && eye.y < floor) {
            eye = new Vec3(eye.x, floor, eye.z);
        }
        Vec3 way = Vec3.atBottomCenterOf(from).add(now.toX, now.toY, now.toZ).subtract(eye);
        player.teleportTo(level, eye.x, eye.y - player.getEyeHeight(), eye.z, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
    }

    private FotosRuina() {
    }
}
