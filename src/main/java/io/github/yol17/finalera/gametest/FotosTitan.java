package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanArthropleura;
import io.github.yol17.finalera.titan.TitanArthropleura.Act;
import io.github.yol17.finalera.titan.TitanGround;
import io.github.yol17.finalera.titan.TitanKind;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

/** Fotos y videos de las peleas: titan_fotos, y titan_video1 a 3, uno por fase. */
final class FotosTitan {
    private static volatile BlockPos center = new BlockPos(0, 0, 0);
    /** Una foto: en qué fase, haciendo qué, cuánto esperar, y desde dónde mirarlo contando desde el titán. */
    private record Shot(String name, int phase, Act act, int after, Vec3 eye, Vec3 look, boolean bar) {
    }

    private static final List<Shot> SHOTS = List.of(
            new Shot("a_dormido", 1, Act.SLEEP, 40, new Vec3(13, 7, 15), new Vec3(0, 1, 3), false),
            new Shot("b_aviso", 1, Act.WINDUP, 24, new Vec3(11, 10, -8), new Vec3(0, 0, 14), true),
            new Shot("c_aturdido", 2, Act.STUN, 24, new Vec3(-11, 6, 14), new Vec3(0, 1, 3), true),
            new Shot("d_circulo", 2, Act.RUMBLE, 24, new Vec3(9, 7, 9), new Vec3(0, 0, 0), false),
            new Shot("e_sale", 2, Act.ERUPT, 14, new Vec3(12, 5, 12), new Vec3(0, 2, 3), false),
            new Shot("f_se_enrosca", 3, Act.CURL, 18, new Vec3(14, 5, 3), new Vec3(0, 3, 0), false),
            new Shot("g_rueda", 3, Act.ROLL, 30, new Vec3(13, 5, 6), new Vec3(0, 3, -2), true),
            new Shot("h_panza", 3, Act.OPEN, 34, new Vec3(7, 3.5, 15), new Vec3(0, 2.5, 4), true),
            new Shot("h_z_golpe", 3, Act.OPEN, 44, new Vec3(2.6, 1.6, 6.9), new Vec3(0, 2.2, 3.8), true),
            new Shot("i_muerte", 3, null, 50, new Vec3(12, 7, 10), new Vec3(0, 1, 0), false),
            new Shot("j_grieta", 3, null, 60, new Vec3(3, 2.5, 5), new Vec3(0, 1, 0), false));

    private static volatile TitanArthropleura titan;
    private static volatile TitanBot bot;
    private static volatile ArmorStand puppet;
    private static Vec3 camera;
    private static Vec3 aim;
    private static Act told;
    private static int step;
    private static int shot = -1;
    private static int frames;
    private static int lastFrame;
    private static int since;

    static void run(Minecraft mc, String scene) throws Exception {
        step++;
        if (step == 40) {
            Fotografo.onServer(mc, player -> setUp(player, scene.equals("titan_fotos")));
        }
        // En los videos no lo pone nadie: tiene que aparecer solo en su campo.
        if (step == 200) {
            Fotografo.onServer(mc, FotosTitan::cast);
        }
        if (step == 60) {
            mc.setScreen(null);
        }
        if (step < 260) {
            return;
        }
        if (scene.equals("titan_fotos")) {
            stills(mc);
        } else {
            film(mc, scene.charAt(scene.length() - 1) - '0');
        }
    }

    private static void setUp(ServerPlayer player, boolean command) {
        ServerLevel level = player.serverLevel();
        level.setDayTime(4500);
        if (command) {
            player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "finalera titan arthropleura");
            center = TitanArenas.get(level).all().getFirst().arena().center();
            System.out.println("FOTO comando: campo en " + center);
        } else {
            TitanGround.build(level, TitanKind.ARTHROPLEURA, center);
        }
        player.setGameMode(GameType.CREATIVE);
        look(player, spot(18, 14, -22), spot(0, 1, 0));
    }

    private static Vec3 spot(double x, double y, double z) {
        return Vec3.atBottomCenterOf(center).add(x, y, z);
    }

    private static void cast(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        TitanArenas.Site site = TitanArenas.get(level).all().getFirst();
        titan = (TitanArthropleura) level.getEntity(site.guard());
        System.out.println("FOTO en su campo: " + titan);
        bot = new TitanBot(level, spot(0, 0, 25), titan);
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
    }

    private static void look(ServerPlayer player, Vec3 eye, Vec3 target) {
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        Vec3 to = target.subtract(eye);
        player.connection.teleport(eye.x, eye.y - player.getEyeHeight(), eye.z, (float) Math.toDegrees(Math.atan2(-to.x, to.z)), (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
    }

    private static void stills(Minecraft mc) throws Exception {
        if (shot < 0) {
            shot = 0;
            since = 0;
        }
        if (shot >= SHOTS.size()) {
            return;
        }
        Shot now = SHOTS.get(shot);
        since++;
        mc.options.hideGui = !now.bar;
        if (since == 1) {
            Fotografo.onServer(mc, player -> {
                // Para que se vea la barra hay que estar peleando.
                player.setGameMode(now.bar ? GameType.SURVIVAL : GameType.CREATIVE);
                player.getAbilities().mayfly = true;
                player.setInvulnerable(true);
                if (now.act != null) {
                    titan.moveTo(spot(0, 0, 0), 0.0F, 0.0F);
                    if (now.act != Act.SLEEP) {
                        titan.skipTo(now.phase);
                    }
                    titan.moveTo(spot(0, now.act == Act.RUMBLE || now.act == Act.ERUPT ? -5.0 : 0.0, 0), 0.0F, 0.0F);
                    titan.act(now.act);
                } else if (now.name.equals("i_muerte")) {
                    titan.act(Act.SKID);
                    titan.hurt(player.damageSources().genericKill(), 10000.0F);
                }
            });
        }
        if (since == now.after - 5) {
            Fotografo.onServer(mc, player -> look(player, titan.position().add(now.eye), titan.position().add(now.look)));
        }
        // Un golpe de verdad, con la mira y por la red, como lo haría un jugador.
        if (now.name.equals("h_z_golpe") && since == now.after - 2) {
            boolean aimed = mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit && hit.getEntity() instanceof io.github.yol17.finalera.titan.TitanPart;
            System.out.println("FOTO la mira da en un pedazo: " + aimed + ", vida antes " + titan.getHealth());
            if (aimed) {
                mc.gameMode.attack(mc.player, ((net.minecraft.world.phys.EntityHitResult) mc.hitResult).getEntity());
            }
        }
        if (since == now.after) {
            System.out.println("FOTO vida " + titan.getHealth());
            Fotografo.shoot(mc, now.name);
            System.out.println("FOTO titan " + now.name + " " + titan.act() + " " + titan.position() + " costras " + titan.crusts());
        }
        if (since == now.after + 6) {
            since = 0;
            if (++shot >= SHOTS.size()) {
                System.out.println("FOTO listo");
                mc.stop();
            }
        }
    }

    /** El bot pelea solo y la cámara mira desde afuera. */
    private static void film(Minecraft mc, int phase) throws Exception {
        since++;
        if (since == 1) {
            Fotografo.onServer(mc, player -> {
                bot.setPos(spot(4, 0, 20));
                titan.skipTo(phase);
            });
        }
        Fotografo.onServer(mc, player -> {
            bot.play();
            puppet.moveTo(bot.getX(), bot.getY(), bot.getZ(), bot.getYRot(), 0.0F);
            // De costado a los dos, girando de a poco.
            Vec3 there = new Vec3(titan.getX(), center.getY(), titan.getZ());
            Vec3 middle = there.add(bot.position()).scale(0.5);
            Vec3 line = bot.position().subtract(there).normalize();
            Vec3 side = new Vec3(-line.z, 0.0, line.x).scale(camera != null && camera.subtract(middle).dot(new Vec3(-line.z, 0.0, line.x)) < 0.0 ? -16.0 : 16.0);
            Vec3 wanted = middle.add(side).add(0.0, 13.0, 0.0);
            camera = camera == null ? wanted : camera.lerp(wanted, 0.05);
            aim = aim == null ? middle : aim.lerp(middle, 0.12);
            look(player, camera, aim.add(0.0, 1.0, 0.0));
            if (titan.act() != told) {
                told = titan.act();
                System.out.println("FOTO " + since + " " + told + " " + titan.position().subtract(spot(0, 0, 0)) + " bot " + bot.position().subtract(spot(0, 0, 0)) + " costras " + titan.crusts());
            }
        });
        // Un cuadro cada tres ticks, si la compu da.
        if (since > 5 && since - lastFrame >= 3) {
            lastFrame = since;
            Fotografo.shoot(mc, String.format("v%d_%05d", phase, since));
            frames++;
        }
        if (since > (phase == 1 ? 760 : 900) || titan.isRemoved()) {
            System.out.println("FOTO listo, " + frames + " cuadros");
            mc.stop();
        }
    }

    private FotosTitan() {
    }
}
