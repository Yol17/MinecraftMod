package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanArthropleura;
import io.github.yol17.finalera.titan.TitanMeganeura;
import io.github.yol17.finalera.titan.TitanPholiderpeton;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Cada ataque de cada titán, de cerca y con un blanco quieto: actos_arthropleura, actos_pholiderpeton y actos_meganeura. */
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
    private static int step;
    private static int take;
    private static int since;
    private static int total;
    private static String told = "";
    private static volatile String act = "";

    static void run(Minecraft mc, String scene) throws Exception {
        step++;
        String kind = scene.substring(6);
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
        if (t > 6 && t % 2 == 0) {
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
        Titan found = (Titan) level.getEntity(TitanArenas.get(level).all().getFirst().guard());
        if (found instanceof TitanArthropleura one) {
            bot = new TitanBot(level, spot(0, 0, 25), one);
            arthropleura(one);
        } else if (found instanceof TitanPholiderpeton one) {
            bot = new PholiBot(level, spot(0, 0, 30), one);
            pholiderpeton(one);
        } else if (found instanceof TitanMeganeura one) {
            bot = new MegaBot(level, spot(0, 0, -32), one);
            meganeura(one);
        }
        bot.setInvulnerable(true);
        puppet = EntityType.ARMOR_STAND.create(level);
        puppet.setNoGravity(true);
        puppet.setInvulnerable(true);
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
        puppet.moveTo(bot.getX(), bot.getY(), bot.getZ(), titan.getYRot() + 180.0F, 0.0F);
        Vec3 ahead = Vec3.directionFromRotation(0.0F, titan.getYRot());
        Vec3 middle = titan.position().add(0.0, titan.isBuried() ? 6.0 : 1.5, 0.0);
        Vec3 wanted = middle.add(new Vec3(-ahead.z, 0.0, ahead.x).scale(now.eye.x)).add(0.0, now.eye.y, 0.0).add(ahead.scale(now.eye.z));
        camera = t == 0 ? wanted : camera.lerp(wanted, 0.09);
        aim = t == 0 ? middle : aim.lerp(middle, 0.3);
        FotosTitan.look(player, camera, aim);
        if (!act.equals(told) || t == 0) {
            told = act;
            System.out.println("FOTO " + total + " " + act + " " + now.name + " " + titan.position().subtract(spot(0, 0, 0)));
        }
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
        TAKES.add(new Take("choque", 120, new Vec3(-14, 5, 10), tell.andThen(t -> {
            if (t == 0) {
                Vec3 tree = Vec3.atBottomCenterOf(one.arena().points(TitanArena.TREE).getFirst()).add(0.5, 0.0, 0.5);
                Vec3 out = tree.subtract(spot(0, 0, 0)).multiply(1.0, 0.0, 1.0).normalize();
                Vec3 from = tree.subtract(out.scale(22.0));
                one.skipTo(1);
                one.moveTo(from.x, center.getY(), from.z, (float) Math.toDegrees(Math.atan2(-out.x, out.z)), 0.0F);
                bot.setPos(tree.add(out.scale(4.0)));
                one.act(TitanArthropleura.Act.WINDUP);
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
        TAKES.add(new Take("rueda", 300, new Vec3(-13, 3, 10), tell.andThen(t -> {
            if (t == 0) {
                one.skipTo(3);
                one.moveTo(spot(0, 0, -20), 0.0F, 0.0F);
                bot.setPos(spot(0, 0, 60));
                one.act(TitanArthropleura.Act.CURL);
            }
            bot.setPos(one.act() == TitanArthropleura.Act.ROLL ? one.position().add(Vec3.directionFromRotation(0.0F, one.getYRot() + 6.0F).scale(12.0)) : bot.position());
        })));
    }

    private static void pholiderpeton(TitanPholiderpeton one) {
        IntConsumer tell = t -> act = one.act().name();
        for (int phase = 1; phase <= 2; phase++) {
            int now = phase;
            TAKES.add(new Take(phase == 1 ? "salto" : "agarre", phase == 1 ? 95 : 150, new Vec3(-12, 3, 8), tell.andThen(t -> {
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
        land(one, tell, "huele", 40, TitanPholiderpeton.Act.SNIFF, new Vec3(-9, 2, 12), new Vec3(0, 0, 40));
        land(one, tell, "come", 40, TitanPholiderpeton.Act.EAT, new Vec3(-9, 2, 12), new Vec3(0, 0, 40));
        land(one, tell, "mordisco", 40, TitanPholiderpeton.Act.BITE, new Vec3(-11, 2.5, 9), new Vec3(0, 0, 34.6));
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
                bot.setPos(perch.add(out.scale(40.0)));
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
                bot.setPos(perch.add(out.scale(40.0)));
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
            if (one.act() == TitanMeganeura.Act.CARRY && t > 100) {
                one.mount(bot);
            }
            if (t == 125) {
                one.act(TitanMeganeura.Act.BUCK);
            }
        })));
    }

    private FotosActos() {
    }
}
