package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanArthropleura;
import io.github.yol17.finalera.titan.TitanMeganeura;
import io.github.yol17.finalera.titan.TitanMove;
import io.github.yol17.finalera.titan.TitanPholiderpeton;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Cada ataque de cada titán, de cerca y con un blanco quieto: titan_actos_arthropleura, titan_actos_pholiderpeton y titan_actos_meganeura. Los de la 0.50, con titan_extra_ adelante. */
final class FotosActos {
    /** Cuánto dura, desde dónde se mira (al costado, para arriba y para adelante del titán) y qué se hace en cada tick. */
    private record Take(String name, int ticks, Vec3 eye, IntConsumer play) {
    }

    private static final List<Take> TAKES = new ArrayList<>();
    private static volatile BlockPos center = BlockPos.ZERO;
    private static volatile Titan titan;
    private static Player bot;
    private static ArmorStand puppet;
    private static Vec3 camera;
    private static Vec3 aim;
    private static boolean extra;
    private static int corner;
    private static int step;
    private static int take;
    private static int since;
    private static int total;
    private static String told = "";
    private static volatile String act = "";

    static void run(Minecraft mc, String scene) throws Exception {
        step++;
        String kind = scene.substring(12);
        extra = scene.startsWith("titan_extra_");
        if (step == 40) {
            Fotografo.onServer(mc, player -> setUp(player, kind));
        }
        if (step == 60) {
            mc.setScreen(null);
        }
        if (step == 240) {
            Fotografo.onServer(mc, FotosActos::cast);
        }
        if (step < 300 || titan == null) {
            return;
        }
        if (take >= TAKES.size()) {
            System.out.println("FOTO listo");
            mc.stop();
            return;
        }
        Take now = TAKES.get(take);
        int t = since++;
        Fotografo.onServer(mc, player -> frame(player, now, t));
        if (t > 6) {
            mc.options.fov().set(55);
            Fotografo.shoot(mc, String.format("v%02d_%05d", take, total));
        }
        total++;
        if (t >= now.ticks) {
            since = 0;
            take++;
        }
    }

    private static Vec3 spot(double x, double y, double z) {
        return Vec3.atBottomCenterOf(center).add(x, y, z);
    }

    private static void setUp(ServerPlayer player, String kind) {
        player.serverLevel().setDayTime(4500);
        player.serverLevel().getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, player.server);
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "finalera titan " + kind);
        center = TitanArenas.get(player.serverLevel()).all().getFirst().arena().center();
        player.setGameMode(GameType.CREATIVE);
        player.setInvulnerable(true);
        FotosTitan.look(player, spot(20, 12, -34), spot(0, 4, 0));
    }

    private static void cast(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        // En cámara lenta, para que la computadora de las fotos llegue a dibujar cada tick.
        player.server.tickRateManager().setTickRate(5.0F);
        Titan found = (Titan) level.getEntity(TitanArenas.get(level).all().getFirst().guard());
        if (found instanceof TitanArthropleura one) {
            bot = new TitanBot(level, spot(0, 0, 25), one);
            if (extra) {
                newArthropleura(one);
            } else {
                arthropleura(one);
            }
        } else if (found instanceof TitanPholiderpeton one) {
            bot = new PholiBot(level, spot(0, 0, 30), one);
            if (extra) {
                newPholiderpeton(one);
            } else {
                pholiderpeton(one);
            }
        } else if (found instanceof TitanMeganeura one) {
            bot = new MegaBot(level, spot(0, 0, -32), one);
            if (extra) {
                newMeganeura(one);
            } else {
                meganeura(one);
            }
        }
        bot.setInvulnerable(true);
        puppet = EntityType.ARMOR_STAND.create(level);
        puppet.setNoGravity(true);
        puppet.setInvulnerable(true);
        // Un marcador: se ve, pero los golpes le llegan al bot.
        puppet.getEntityData().set(ArmorStand.DATA_CLIENT_FLAGS, (byte) ArmorStand.CLIENT_FLAG_MARKER);
        puppet.setItemSlot(EquipmentSlot.HEAD, ModItems.CHITIN_HELMET.toStack());
        puppet.setItemSlot(EquipmentSlot.CHEST, ModItems.CHITIN_CHESTPLATE.toStack());
        puppet.setItemSlot(EquipmentSlot.LEGS, ModItems.CHITIN_LEGGINGS.toStack());
        puppet.setItemSlot(EquipmentSlot.FEET, ModItems.CHITIN_BOOTS.toStack());
        puppet.setPos(bot.position());
        level.addFreshEntity(puppet);
        titan = found;
    }

    private static void frame(ServerPlayer player, Take now, int t) {
        now.play.accept(t);
        // En el agarre va un paso atrás del bot, para que la boca lo encuentre a él primero.
        Vec3 shown = now.name.equals("agarre") && !bot.isPassenger() ? bot.position().add(Vec3.directionFromRotation(0.0F, titan.getYRot()).scale(2.4)) : bot.position();
        puppet.moveTo(shown.x, shown.y, shown.z, titan.getYRot() + 180.0F, 0.0F);
        Vec3 middle = titan.position().add(0.0, titan.isBuried() ? 6.0 : 1.8, 0.0);
        if (t == 0 || !clear(player, middle, eye(middle, now, corner))) {
            // Si algo tapa, se cambia a otro lado de una vez.
            for (int i = 0; i < 8; i++) {
                if (clear(player, middle, eye(middle, now, i))) {
                    camera = t > 0 && i == corner ? camera : eye(middle, now, i);
                    corner = i;
                    break;
                }
            }
        }
        camera = camera == null ? eye(middle, now, corner) : camera.lerp(eye(middle, now, corner), titan instanceof TitanMeganeura ? 0.3 : 0.12);
        aim = t == 0 ? middle : aim.lerp(middle, 0.4);
        FotosTitan.look(player, camera, aim);
        if (!act.equals(told) || t == 0) {
            told = act;
            System.out.println("FOTO " + total + " " + act + " " + now.name + " " + titan.position().subtract(spot(0, 0, 0)));
        }
    }

    /** Los ocho lugares desde donde mirar: un costado o el otro, de adelante o de atrás, bajo o alto. */
    private static Vec3 eye(Vec3 middle, Take now, int corner) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, titan.getYRot());
        double side = (corner & 1) == 0 ? now.eye.x : -now.eye.x;
        double front = (corner & 4) == 0 ? now.eye.z : -now.eye.z;
        return middle.add(new Vec3(-ahead.z, 0.0, ahead.x).scale(side)).add(0.0, now.eye.y + ((corner & 2) == 0 ? 0.0 : 7.0), 0.0).add(ahead.scale(front));
    }

    private static boolean clear(ServerPlayer player, Vec3 from, Vec3 to) {
        return player.serverLevel().isEmptyBlock(BlockPos.containing(to)) && player.serverLevel().clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    private static void arthropleura(TitanArthropleura one) {
        IntConsumer tell = t -> act = one.act().name();
        TAKES.add(new Take("dormido", 70, new Vec3(-13, 6, 9), tell));
        TAKES.add(new Take("embestida", 86, new Vec3(-15, 4, 7), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(1);
                one.moveTo(spot(0, 0, -20), 0.0F, 0.0F);
                bot.setPos(spot(0, 0, 14));
                one.act(TitanArthropleura.Act.WINDUP);
            }
            if (one.act() == TitanArthropleura.Act.CHARGE && one.distanceTo(bot) < 12.0F) {
                bot.setPos(spot(5, 0, 14));
            }
        })));
        TAKES.add(new Take("choque", 135, new Vec3(-14, 5, 10), tell.andThen(t -> {
            if (t == 0) {
                // El primer tronco con el camino libre desde el medio.
                ServerLevel level = (ServerLevel) one.level();
                Vec3 tree = one.arena().points(TitanArena.TREE).stream().map(pos -> Vec3.atBottomCenterOf(pos).add(0.5, 0.0, 0.5)).filter(pos -> {
                    Vec3 way = pos.subtract(spot(0, 0, 0)).multiply(1.0, 0.0, 1.0).normalize();
                    for (double far = -12.0; far < 17.0; far += 1.0) {
                        for (int lane = -3; lane <= 3; lane++) {
                            if (!level.isEmptyBlock(BlockPos.containing(pos.subtract(way.scale(3.5 + far + 12.0)).add(-way.z * lane, 1.0, way.x * lane)))) {
                                return false;
                            }
                        }
                    }
                    return true;
                }).findFirst().orElse(spot(0, 0, 18));
                Vec3 out = tree.subtract(spot(0, 0, 0)).multiply(1.0, 0.0, 1.0).normalize();
                Vec3 from = tree.subtract(out.scale(20.0));
                System.out.println("FOTO tronco en " + tree.subtract(spot(0, 0, 0)));
                one.skipTo(1);
                one.moveTo(from.x, center.getY(), from.z, (float) Math.toDegrees(Math.atan2(-out.x, out.z)), 0.0F);
                // Que lo busque por su cuenta: el blanco está justo adelante del tronco.
                bot.setPos(tree.subtract(out.scale(3.5)));
                one.act(TitanArthropleura.Act.AIM);
            }
        })));
        TAKES.add(new Take("bajo_la_turba", 170, new Vec3(-14, 5, 10), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(2);
                one.moveTo(spot(0, 0, -7), 0.0F, 0.0F);
                bot.setPos(spot(0, 0, 4));
                one.act(TitanArthropleura.Act.DIG);
            }
            if (one.act() == TitanArthropleura.Act.ERUPT) {
                bot.setPos(spot(0, 0, 22));
            }
        })));
        TAKES.add(new Take("panza", 90, new Vec3(-5, 0.5, 16), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(3);
                one.moveTo(spot(0, 0, -6), 0.0F, 0.0F);
                bot.setPos(spot(0, 0, 34));
                one.act(TitanArthropleura.Act.ROLL);
            }
            if (t == 14) {
                one.act(TitanArthropleura.Act.OPEN);
            }
        })));
        TAKES.add(new Take("rueda", 190, new Vec3(-13, 3, 10), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(3);
                one.moveTo(spot(0, 0, -20), 0.0F, 0.0F);
                bot.setPos(spot(0, 0, 34));
                one.act(TitanArthropleura.Act.CURL);
            }
            bot.setPos(one.act() == TitanArthropleura.Act.ROLL ? one.position().add(Vec3.directionFromRotation(0.0F, one.getYRot() + 6.0F).scale(12.0)) : bot.position());
        })));
    }

    private static void pholiderpeton(TitanPholiderpeton one) {
        IntConsumer tell = t -> act = one.act().name();
        for (int phase = 1; phase <= 2; phase++) {
            int now = phase;
            TAKES.add(new Take(phase == 1 ? "salto" : "agarre", phase == 1 ? 95 : 150, new Vec3(-10, 5, 9), tell.andThen(t -> {
                if (t == 0) {
                    one.skipTo(now);
                    one.moveTo(spot(0, -2.2, -4), 0.0F, 0.0F);
                    bot.setPos(spot(0, 0, 11.5));
                    one.act(TitanPholiderpeton.Act.WARN);
                }
                if (t == 105) {
                    one.free(true);
                    one.act(TitanPholiderpeton.Act.SINK);
                    bot.setPos(spot(0, 0, 30));
                }
            })));
        }
        land(one, tell, "come", 40, TitanPholiderpeton.Act.EAT, new Vec3(-9, 2, 12), new Vec3(0, 0, 37));
        land(one, tell, "varado", 40, TitanPholiderpeton.Act.STRANDED, new Vec3(-11, 2.5, 9), new Vec3(0, 0, 34.6));
        land(one, tell, "coletazo", 38, TitanPholiderpeton.Act.SWEEP, new Vec3(-12, 9, -4), new Vec3(5, 0, 24));
        TAKES.add(new Take("gas", 110, new Vec3(-15, 5, 4), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(3);
                one.moveTo(spot(0, -2.2, 5), 0.0F, 0.0F);
                bot.setPos(spot(0, 0, 32));
                one.act(TitanPholiderpeton.Act.LURK);
            }
            if (t == 16) {
                one.onGas(one.position());
            }
        })));
    }

    private static void land(TitanPholiderpeton one, IntConsumer tell, String name, int ticks, TitanPholiderpeton.Act act, Vec3 eye, Vec3 target) {
        TAKES.add(new Take(name, ticks, eye, tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(1);
                one.moveTo(spot(0, 0, 26), 0.0F, 0.0F);
                bot.setPos(spot(target.x, target.y, target.z));
                one.act(act);
            }
        })));
    }

    private static void meganeura(TitanMeganeura one) {
        IntConsumer tell = t -> act = one.act().name();
        Vec3 perch = Vec3.atBottomCenterOf(one.arena().points(TitanArena.PERCH).stream().min(Comparator.comparingInt(BlockPos::getY)).orElseThrow());
        Vec3 out = perch.subtract(spot(0, 0, 0)).multiply(1.0, 0.0, 1.0).normalize();
        TAKES.add(new Take("pasada", 95, new Vec3(-11, 1, 7), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(1);
                one.setPos(perch.add(out.scale(24.0)).add(0.0, 7.0, 0.0));
                bot.setPos(perch);
                one.threaten();
            }
        })));
        TAKES.add(new Take("ventarron", 210, new Vec3(-10, 2, 8), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(1);
                one.setPos(perch.add(out.scale(8.0)).add(0.0, 8.0, 0.0));
                bot.setPos(perch.add(out.scale(20.0)));
                one.land(perch);
            }
            if (t == 95) {
                one.act(TitanMeganeura.Act.GUST);
            }
            if (t == 170) {
                one.act(TitanMeganeura.Act.RISE);
            }
        })));
        TAKES.add(new Take("rayo", 130, new Vec3(-10, 2, 8), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(2);
                one.setPos(perch.add(out.scale(7.0)).add(0.0, 13.0, 0.0));
                bot.setPos(perch.add(out.scale(20.0)));
                one.threaten();
            }
            if (t == 14) {
                one.act(TitanMeganeura.Act.SHOCK);
            }
        })));
        TAKES.add(new Take("rapto", 190, new Vec3(-10, 1, 8), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(3);
                one.setPos(perch.add(out.scale(26.0)).add(0.0, 7.0, 0.0));
                bot.setPos(perch.add(out.scale(3.0)));
                one.threaten();
            }
            if (one.act() == TitanMeganeura.Act.CARRY && t > 95) {
                one.mount(bot);
            }
            if (t == 122) {
                one.act(TitanMeganeura.Act.BUCK);
            }
        })));
    }

    // --- los ataques de la 0.50 ---

    private static void newArthropleura(TitanArthropleura one) {
        IntConsumer tell = t -> act = one.act().name();
        TAKES.add(new Take("acoso", 190, new Vec3(-14, 5, 9), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(3);
                one.moveTo(spot(0, 0, -10), 0.0F, 0.0F);
                bot.setPos(spot(0, 0, 4));
                one.force(TitanMove.SIEGE);
            }
            if (t > 24) {
                bot.setPos(spot(Math.sin(t * 0.03) * 12.0, 0, 8 + Math.cos(t * 0.03) * 12.0));
            }
        })));
        TAKES.add(new Take("pozo", 100, new Vec3(-14, 8, 14), tell.andThen(t -> {
            if (t == 0 && !one.pits().isEmpty()) {
                Vec3 pit = Vec3.atBottomCenterOf(one.pits().getLast());
                Vec3 way = spot(0, 0, 0).subtract(pit).multiply(1.0, 0.0, 1.0);
                way = way.length() < 1.0 ? new Vec3(0.0, 0.0, 1.0) : way.normalize();
                one.moveTo(pit.x + way.x * 15.0, center.getY(), pit.z + way.z * 15.0, (float) Math.toDegrees(Math.atan2(way.x, -way.z)), 0.0F);
                bot.setPos(pit.x - way.x * 9.0, center.getY(), pit.z - way.z * 9.0);
                one.act(TitanArthropleura.Act.ROLL);
            }
        })));
        TAKES.add(new Take("sacudida", 60, new Vec3(-12, 7, 10), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(1);
                one.moveTo(spot(0, 0, 0), 0.0F, 0.0F);
                bot.setPos(spot(3.5, 0, 0));
                one.force(TitanMove.THRASH);
            }
        })));
        TAKES.add(new Take("incendio", 135, new Vec3(-13, 5, 14), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(3);
                one.moveTo(spot(0, 0, 0), 0.0F, 0.0F);
                bot.setPos(spot(0, 0, 20));
                one.force(TitanMove.WILDFIRE);
            }
        })));
    }

    private static void inMud(TitanPholiderpeton one, IntConsumer tell, String name, int ticks, int phase, Vec3 eye, double far, IntConsumer play) {
        TAKES.add(new Take(name, ticks, eye, tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(phase);
                // Con la cola ya empieza de espaldas, que es como avisa.
                one.moveTo(spot(0, -2.2, -2), name.equals("cola") ? 180.0F : 0.0F, 0.0F);
                bot.setPos(spot(0, 0, far));
            }
            play.accept(t);
        })));
    }

    private static void newPholiderpeton(TitanPholiderpeton one) {
        IntConsumer tell = t -> act = one.act().name();
        inMud(one, tell, "salto", 95, 1, new Vec3(-13, 5, 9), 17, t -> {
            if (t == 0) {
                one.force(TitanMove.LEAP);
            }
            if (one.act() == TitanPholiderpeton.Act.LEAP) {
                bot.setPos(spot(7, 0, 24));
            } else if (one.act() == TitanPholiderpeton.Act.SWEEP) {
                one.act(TitanPholiderpeton.Act.STRANDED, 60);
            }
        });
        inMud(one, tell, "escupida", 50, 3, new Vec3(-8, 3, 15), 24, t -> {
            if (t == 0) {
                one.force(TitanMove.SPIT);
            }
        });
        inMud(one, tell, "cola", 34, 1, new Vec3(-11, 4, -14), 13, t -> {
            if (t == 0) {
                one.force(TitanMove.TAIL);
            }
        });
        inMud(one, tell, "respira", 44, 3, new Vec3(-8, 3, 15), 26, t -> {
            if (t == 0) {
                one.act(TitanPholiderpeton.Act.BREATHE, 36);
            }
        });
        inMud(one, tell, "frasco", 34, 3, new Vec3(-12, 4, -8), 20, t -> {
            if (t == 0) {
                one.force(TitanMove.SWAT);
            }
        });
        inMud(one, tell, "remolino", 110, 3, new Vec3(-13, 14, 9), 30, t -> {
            if (t == 0) {
                one.force(TitanMove.WHIRLPOOL);
            }
        });
        inMud(one, tell, "ola", 50, 1, new Vec3(-12, 4, 11), 26, t -> {
            if (t == 0) {
                one.force(TitanMove.WAVE);
            }
        });
    }

    private static void newMeganeura(TitanMeganeura one) {
        IntConsumer tell = t -> act = one.act().name();
        Vec3 perch = Vec3.atBottomCenterOf(one.arena().points(TitanArena.PERCH).stream().min(Comparator.comparingInt(BlockPos::getY)).orElseThrow());
        Vec3 out = perch.subtract(spot(0, 0, 0)).multiply(1.0, 0.0, 1.0).normalize();
        TAKES.add(new Take("descarga", 120, new Vec3(-10, 2, 8), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(1);
                one.setPos(perch.add(out.scale(8.0)).add(0.0, 8.0, 0.0));
                bot.setPos(perch.add(out.scale(20.0)));
                one.land(perch);
            }
            if (t == 75) {
                one.force(TitanMove.DISCHARGE);
            }
        })));
        TAKES.add(new Take("rayos", 70, new Vec3(-11, 1, 8), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(2);
                one.setPos(perch.add(out.scale(20.0)).add(0.0, 10.0, 0.0));
                bot.setPos(perch);
                one.force(TitanMove.CHASER);
            }
        })));
        TAKES.add(new Take("volantazo", 60, new Vec3(-10, 3, 11), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(3);
                one.setPos(spot(27, 26, 0));
                bot.setPos(perch);
                one.act(TitanMeganeura.Act.CIRCLE);
            }
            if (t == 22) {
                one.act(TitanMeganeura.Act.SWERVE, 10);
            }
        })));
        TAKES.add(new Take("tempestad", 150, new Vec3(-11, 7, 9), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(2);
                one.setPos(spot(0, 78, 0));
                bot.setPos(perch);
                one.force(TitanMove.TEMPEST);
            }
        })));
        TAKES.add(new Take("corcoveo", 100, new Vec3(-10, 3, 8), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(3);
                one.setPos(spot(35, 40, 0));
                bot.setItemInHand(InteractionHand.MAIN_HAND, ModItems.HOOK.toStack());
                bot.startUsingItem(InteractionHand.MAIN_HAND);
                one.mount(bot);
            }
            // El segundo, antes de que termine el primero: así encadena los dos, como en la pelea.
            if (t == 15 || t == 44) {
                one.act(TitanMeganeura.Act.BUCK);
            }
            if (t == 78) {
                one.act(TitanMeganeura.Act.SHED, 26);
            }
        })));
    }

    private FotosActos() {
    }
}
