package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.block.FloodFindBlock;
import io.github.yol17.finalera.event.AmphibianNight;
import io.github.yol17.finalera.event.DryStorm;
import io.github.yol17.finalera.event.EventDirector;
import io.github.yol17.finalera.event.EventGround;
import io.github.yol17.finalera.event.EventKind;
import io.github.yol17.finalera.event.Flood;
import io.github.yol17.finalera.event.GiantStorm;
import io.github.yol17.finalera.event.LastPool;
import io.github.yol17.finalera.event.Quake;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.ModBiomes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Las fotos de los eventos del mundo, en el terreno de verdad. Adelanta el evento en el servidor para no esperar. */
final class FotosEventos {
    /** Para que se genere y se dibuje el lugar. */
    private static final int WAIT = 1500;
    private static BlockPos home;
    private static int began = -1;

    static void tick(Minecraft mc, String scene, int ticks) throws Exception {
        EventKind kind = EventKind.find(scene.substring("evento_".length()));
        if (mc.screen != null && ticks > 60) {
            mc.setScreen(null);
        }
        if (ticks == 40) {
            Fotografo.onServer(mc, player -> settle(player, kind));
            return;
        }
        if (ticks < WAIT) {
            return;
        }
        int step = ticks - WAIT;
        if (step == 0) {
            shoot(mc, kind, "0_antes");
            Fotografo.onServer(mc, player -> begin(player, kind));
            return;
        }
        switch (kind) {
            case STORM -> {
                at(mc, step, 190, kind, "1_silencio");
                jump(mc, step, 200, GiantStorm.HUSH - 190);
                // Con un rayo a la vista.
                if (step > 420 && step < 1400 && began < 4 && step % 2 == 0 && java.util.stream.StreamSupport.stream(mc.level.entitiesForRendering().spliterator(), false)
                        .anyMatch(one -> one instanceof net.minecraft.world.entity.LightningBolt && mc.player.getViewVector(1.0F).dot(one.position().subtract(mc.player.position()).multiply(1, 0, 1).normalize()) > 0.7)) {
                    began = Math.max(began, 0) + 1;
                    shoot(mc, kind, "2_rayo_" + began);
                }
                at(mc, step, 600, kind, "2_tormenta");
                jump(mc, step, 1400, GiantStorm.RAGE + 400);
                if (step == 1420) {
                    Fotografo.onServer(mc, player -> showBlock(player, "resina", state -> state.is(ModBlocks.RESIN_SCAR.get()), 3.4, 0.4));
                }
                at(mc, step, 1600, kind, "3_resina");
                end(mc, step, 1610);
            }
            case FLOOD -> {
                jump(mc, step, 20, 1000);
                at(mc, step, 160, kind, "1_sube");
                jump(mc, step, 170, 900);
                at(mc, step, 420, kind, "2_arriba");
                jump(mc, step, 430, Flood.STAY + 2600);
                if (step == 480) {
                    Fotografo.onServer(mc, player -> showBlock(player, "pez", state -> state.is(ModBlocks.FLOOD_FIND.get()) && state.getValue(FloodFindBlock.FIND) == FloodFindBlock.Find.FISH, 2.6, 1.2));
                }
                at(mc, step, 620, kind, "3_barro");
                end(mc, step, 630);
            }
            case QUAKE -> {
                jump(mc, step, 20, Quake.OPENS - 20);
                at(mc, step, 40, kind, "1_abriendo");
                jump(mc, step, 60, 400);
                if (step == 70) {
                    Fotografo.onServer(mc, player -> {
                        BlockPos crack = EventDirector.get(player.server).now().center();
                        stand(player, crack.offset(9, 10, 7), Vec3.atCenterOf(crack.below(4)));
                    });
                }
                at(mc, step, 260, kind, "2_grieta");
                if (step == 270) {
                    Fotografo.onServer(mc, player -> {
                        Quake quake = (Quake) EventDirector.get(player.server).now();
                        BlockPos deep = quake.hole().stream().min(java.util.Comparator.comparingInt(BlockPos::getY)).orElseThrow();
                        Vec3 along = quake.hole().stream().filter(pos -> pos.getY() == deep.getY() + 4).map(Vec3::atCenterOf).max(java.util.Comparator.comparingDouble(pos -> pos.distanceToSqr(Vec3.atCenterOf(deep)))).orElse(Vec3.atCenterOf(quake.center()));
                        stand(player, deep.above(1), along);
                    });
                }
                at(mc, step, 420, kind, "3_adentro");
                end(mc, step, 430);
            }
            case DRY_STORM -> {
                at(mc, step, 250, kind, "1_cielo");
                jump(mc, step, 260, DryStorm.GLOOM - 240);
                for (int i = 0; i < 4; i++) {
                    at(mc, step, 440 + i * 130, kind, "2_fuego_" + i);
                }
                jump(mc, step, 850, 200);
                end(mc, step, 860);
            }
            case AMPHIBIANS -> {
                jump(mc, step, 20, AmphibianNight.CHORUS);
                for (int i = 0; i < 4; i++) {
                    at(mc, step, 900 + i * 250, kind, "1_noche_" + i);
                }
                if (step == 1660) {
                    Fotografo.onServer(mc, player -> showBlock(player, "huevas", state -> state.is(ModBlocks.AMPHIBIAN_EGGS.get()), 2.6, 1.9));
                }
                at(mc, step, 1800, kind, "2_huevas");
                end(mc, step, 1810);
            }
            case LAST_POOL -> {
                for (int i = 0; i < 3; i++) {
                    at(mc, step, 900 + i * 250, kind, "1_charco_" + i);
                }
                // Hasta que llega el cazador.
                if (step > 1420 && step % 5 == 0 && began < 0) {
                    Fotografo.onServer(mc, player -> {
                        if (EventDirector.get(player.server).now() instanceof LastPool pool) {
                            if (pool.age() < LastPool.GATHER + LastPool.DRINK - 10) {
                                EventDirector.get(player.server).advance(player.server, 100);
                            } else if (pool.isScattered()) {
                                began = 1;
                            }
                        }
                    });
                }
                if (began > 0 && began++ == 50) {
                    shoot(mc, kind, "2_desbande");
                    finish(mc);
                }
                end(mc, step, 3000);
            }
        }
    }

    private static void at(Minecraft mc, int step, int when, EventKind kind, String name) throws Exception {
        if (step == when) {
            shoot(mc, kind, name);
        }
    }

    private static void shoot(Minecraft mc, EventKind kind, String name) throws Exception {
        Fotografo.shoot(mc, kind.id + "_" + name);
    }

    private static void end(Minecraft mc, int step, int when) {
        if (step == when) {
            finish(mc);
        }
    }

    private static void finish(Minecraft mc) {
        System.out.println("FOTO listo");
        mc.stop();
    }

    private static void jump(Minecraft mc, int step, int when, int ticks) {
        if (step == when) {
            Fotografo.onServer(mc, player -> EventDirector.get(player.server).advance(player.server, ticks));
        }
    }

    private static ResourceKey<Biome> biome(EventKind kind) {
        return switch (kind) {
            case DRY_STORM -> ModBiomes.BURNT_UPLAND;
            case LAST_POOL -> ModBiomes.LAST_REFUGE;
            default -> ModBiomes.COAL_SWAMP;
        };
    }

    private static void settle(ServerPlayer player, EventKind kind) {
        ServerLevel past = player.server.getLevel((kind.eras.contains(Era.PANTANO) ? Era.PANTANO : Era.QUEMADO).dimension);
        player.server.overworld().setDayTime(kind == EventKind.AMPHIBIANS ? 12400 : 4500);
        if (kind != EventKind.STORM) {
            // Sin lluvia, que tapa el paisaje.
            player.server.getWorldData().overworldData().setGameTime(13000L);
        }
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        for (int i = 0; i < 400; i++) {
            int x = (i % 20 - 10) * 96 + 48;
            int z = (i / 20 - 10) * 96 + 48;
            if (!past.getNoiseBiome(x >> 2, 18, z >> 2).is(biome(kind)) || !past.getNoiseBiome(x + 40 >> 2, 18, z >> 2).is(biome(kind)) || !past.getNoiseBiome(x - 40 >> 2, 18, z >> 2).is(biome(kind))) {
                continue;
            }
            for (int dx = -7; dx <= 7; dx++) {
                for (int dz = -7; dz <= 7; dz++) {
                    past.getChunk((x >> 4) + dx, (z >> 4) + dz);
                }
            }
            BlockPos ground = EventGround.ground(past, x, z);
            // Que el evento tenga lugar: se larga y se corta.
            if (ground == null || ground.getY() < past.getSeaLevel() - 1 || !EventDirector.get(player.server).start(past, kind, ground.above())) {
                continue;
            }
            EventDirector.get(player.server).stop(player.server);
            home = ground.above();
            BlockPos eye = open(past, home);
            stand(player, past, eye, Vec3.atCenterOf(eye).add(14.0, -4.0, 5.0));
            System.out.println("FOTO " + kind.id + " en " + home.toShortString());
            return;
        }
        System.out.println("FOTO no encontró lugar para " + kind.id);
    }

    /** Un lugar sin hojas encima de la cara, unos bloques más arriba. */
    private static BlockPos open(ServerLevel level, BlockPos around) {
        for (int ring = 0; ring < 14; ring++) {
            for (int i = 0; i < 12; i++) {
                int x = around.getX() + Mth.floor(Math.cos(i * 0.52) * ring);
                int z = around.getZ() + Mth.floor(Math.sin(i * 0.52) * ring);
                BlockPos ground = EventGround.ground(level, x, z);
                if (ground != null && BlockPos.betweenClosedStream(ground.offset(-2, 3, -2), ground.offset(2, 7, 2)).allMatch(level::isEmptyBlock)) {
                    return ground.above(4);
                }
            }
        }
        return around.above(4);
    }

    private static void begin(ServerPlayer player, EventKind kind) {
        ServerLevel level = player.serverLevel();
        EventDirector director = EventDirector.get(player.server);
        boolean started = director.start(level, kind, home);
        System.out.println("FOTO empieza " + kind.id + ": " + started);
        if (!started) {
            return;
        }
        // Mirando a lo que va a pasar.
        switch (kind) {
            case QUAKE -> {
                BlockPos crack = director.now().center();
                stand(player, crack.offset(15, 9, 11), Vec3.atCenterOf(crack));
            }
            case DRY_STORM -> {
                BlockPos fire = ((DryStorm) director.now()).origin();
                Vec3 wind = director.now().wind();
                BlockPos eye = fire.offset(Mth.floor(wind.x * 20.0), 7, Mth.floor(wind.z * 20.0));
                stand(player, open(level, eye.atY(home.getY())).above(3), Vec3.atCenterOf(fire));
            }
            case AMPHIBIANS -> overlook(player, ((AmphibianNight) director.now()).pool());
            case LAST_POOL -> overlook(player, ((LastPool) director.now()).pool());
            default -> { }
        }
    }

    /** Desde una orilla, un poco en alto, mirando la laguna; del lado que tenga menos hojas en el medio. */
    private static void overlook(ServerPlayer player, BlockPos pool) {
        BlockPos best = pool.offset(13, 7, 0);
        int least = Integer.MAX_VALUE;
        for (int i = 0; i < 16; i++) {
            BlockPos eye = pool.offset(Mth.floor(Math.cos(i * Math.PI / 8.0) * 10.0), 6, Mth.floor(Math.sin(i * Math.PI / 8.0) * 10.0));
            int hidden = 0;
            for (int part = 0; part <= 20; part++) {
                Vec3 spot = Vec3.atCenterOf(eye).lerp(Vec3.atCenterOf(pool.above()), part / 20.0);
                for (int side = -2; side <= 2; side++) {
                    hidden += player.serverLevel().isEmptyBlock(BlockPos.containing(spot).offset(side, 0, side)) ? 0 : 1;
                }
            }
            if (hidden < least) {
                least = hidden;
                best = eye;
            }
        }
        stand(player, best, Vec3.atCenterOf(pool));
    }

    private static void showBlock(ServerPlayer player, String name, java.util.function.Predicate<BlockState> which, double far, double high) {
        ServerLevel level = player.serverLevel();
        BlockPos around = player.blockPosition();
        BlockPos found = null;
        for (BlockPos pos : BlockPos.betweenClosed(around.offset(-58, -20, -58), around.offset(58, 24, 58))) {
            if (level.isLoaded(pos) && which.test(level.getBlockState(pos)) && (found == null || pos.distSqr(around) < found.distSqr(around))) {
                found = pos.immutable();
            }
        }
        System.out.println("FOTO " + name + ": " + found);
        if (found == null) {
            return;
        }
        Vec3 target = Vec3.atCenterOf(found);
        for (int i = 0; i < 16; i++) {
            Vec3 eye = target.add(Math.cos(i * Math.PI / 8.0) * far, high, Math.sin(i * Math.PI / 8.0) * far);
            if (level.isEmptyBlock(BlockPos.containing(eye)) && java.util.stream.IntStream.range(1, 8).allMatch(part -> {
                BlockPos at = BlockPos.containing(eye.lerp(target, part / 10.0));
                return level.isEmptyBlock(at) || at.distManhattan(BlockPos.containing(target)) == 0;
            })) {
                stand(player, level, eye.subtract(0.0, 1.62, 0.0), target);
                return;
            }
        }
    }

    private static void stand(ServerPlayer player, BlockPos feet, Vec3 target) {
        stand(player, player.serverLevel(), feet, target);
    }

    private static void stand(ServerPlayer player, ServerLevel level, BlockPos feet, Vec3 target) {
        stand(player, level, Vec3.atBottomCenterOf(feet), target);
    }

    private static void stand(ServerPlayer player, ServerLevel level, Vec3 feet, Vec3 target) {
        Vec3 way = target.subtract(feet.add(0.0, 1.62, 0.0));
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = (float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.teleportTo(level, feet.x, feet.y, feet.z, yaw, pitch);
    }

    private FotosEventos() {
    }
}
