package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanPholiderpeton;
import io.github.yol17.finalera.titan.TitanPholiderpeton.Act;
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

/** Fotos y videos del Pholiderpeton: titan_pfotos, y titan_pvideo1 a 3. */
final class FotosPholi {
    /** Dónde poner al titán (contando desde el centro, y mirando a -z) y desde dónde mirarlo, contando desde él. */
    private record Shot(String name, int phase, Act act, int after, Vec3 at, Vec3 eye, Vec3 look, boolean bar) {
    }

    private static final Vec3 DEEP = new Vec3(0, -2.2, 0);
    private static final Vec3 SHORE = new Vec3(0, 0, -21);
    private static final List<Shot> SHOTS = List.of(
            new Shot("a_acecha", 1, Act.LURK, 40, DEEP, new Vec3(9, 5.5, -15), new Vec3(0, 2, -4), true),
            new Shot("b_aviso", 1, Act.WARN, 24, DEEP, new Vec3(10, 7, -12), new Vec3(0, 2, -9), false),
            new Shot("c_muerde", 1, Act.LUNGE, 10, DEEP, new Vec3(9, 5, -16), new Vec3(0, 2, -9), false),
            new Shot("c_z_agarra", 2, Act.DRAG, 12, new Vec3(0, -1.2, -3), new Vec3(8, 3.5, -15), new Vec3(0, 1.5, -8), false),
            new Shot("d_come", 1, Act.EAT, 30, new Vec3(0, 0, -13.5), new Vec3(-10, 5, -9), new Vec3(0, 1, -3), true),
            new Shot("e_coletazo", 1, Act.SWEEP, 22, SHORE, new Vec3(12, 7, 7), new Vec3(0, 1, 0), false),
            new Shot("f_crecida", 2, Act.LURK, 330, DEEP, new Vec3(24, 19, -24), new Vec3(0, 0, 0), true),
            new Shot("g_panza_arriba", 3, Act.BEACHED, 40, new Vec3(0, 0, -26), new Vec3(-10, 6, -7), new Vec3(0, 1, 0), true),
            new Shot("h_barro", 3, Act.LURK, 40, DEEP, new Vec3(5.5, 3.6, -9), new Vec3(0, 2.2, -6), false),
            new Shot("h_z_botas", 3, Act.LURK, 60, DEEP, new Vec3(-7, 6, 7), new Vec3(-2, 2.4, 2), false),
            new Shot("i_grieta", 3, null, 130, DEEP, new Vec3(14, 9, -16), new Vec3(0, 1, -6), false));

    private static volatile BlockPos center = BlockPos.ZERO;
    private static volatile TitanPholiderpeton titan;
    private static volatile PholiBot bot;
    private static ArmorStand puppet;
    private static Vec3 camera;
    private static Vec3 aim;
    private static Act told;
    private static int step;
    private static int shot;
    private static int since;
    private static int lastFrame;
    private static int frames;

    static void run(Minecraft mc, String scene) throws Exception {
        step++;
        if (step == 40) {
            Fotografo.onServer(mc, FotosPholi::setUp);
        }
        if (step == 60) {
            mc.setScreen(null);
        }
        if (step == 200) {
            Fotografo.onServer(mc, FotosPholi::cast);
        }
        if (step < 260) {
            return;
        }
        since++;
        if (scene.equals("titan_pfotos")) {
            stills(mc);
        } else {
            film(mc, scene.charAt(scene.length() - 1) - '0');
        }
    }

    private static void setUp(ServerPlayer player) {
        player.serverLevel().setDayTime(4500);
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "finalera titan pholiderpeton");
        center = TitanArenas.get(player.serverLevel()).all().getFirst().arena().center();
        player.setGameMode(GameType.CREATIVE);
        FotosTitan.look(player, spot(24, 18, -24), spot(0, 0, 0));
    }

    private static Vec3 spot(double x, double y, double z) {
        return Vec3.atBottomCenterOf(center).add(x, y, z);
    }

    private static void cast(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        titan = (TitanPholiderpeton) level.getEntity(TitanArenas.get(level).all().getFirst().guard());
        bot = new PholiBot(level, spot(0, 0, -27), titan);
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

    private static void stills(Minecraft mc) throws Exception {
        if (shot >= SHOTS.size()) {
            return;
        }
        Shot now = SHOTS.get(shot);
        mc.options.hideGui = !now.bar;
        if (since == 1) {
            Fotografo.onServer(mc, player -> {
                player.setGameMode(now.bar ? GameType.SURVIVAL : GameType.CREATIVE);
                player.getAbilities().mayfly = true;
                player.setInvulnerable(true);
                if (now.act == null) {
                    titan.hurt(player.damageSources().genericKill(), 10000.0F);
                    return;
                }
                titan.skipTo(now.phase);
                titan.moveTo(spot(now.at.x, now.at.y, now.at.z), 180.0F, 0.0F);
                titan.act(now.act);
                // El jugador de verdad, con las botas puestas y sin volar, tiene que quedar arriba del barro.
                if (now.name.equals("h_z_botas")) {
                    player.setItemSlot(EquipmentSlot.FEET, ModItems.MUD_BOOTS.toStack());
                    player.setGameMode(GameType.SURVIVAL);
                    player.connection.teleport(spot(-6, 0, 6).x, center.getY() - 2.0, spot(-6, 0, 6).z, -150.0F, 15.0F);
                    mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
                    return;
                }
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                if (now.act == Act.DRAG) {
                    puppet.startRiding(titan, true);
                }
                FotosTitan.look(player, titan.position().add(now.eye), titan.position().add(now.look));
            });
        }
        if (since == now.after && now.name.equals("h_z_botas")) {
            System.out.println("FOTO botas: el jugador esta a " + (mc.player.getY() - center.getY()) + " del borde del barro, en el piso " + mc.player.onGround());
        }
        if (since == now.after - 5 && !now.name.equals("h_z_botas")) {
            Fotografo.onServer(mc, player -> FotosTitan.look(player, titan.position().add(now.eye), titan.position().add(now.look)));
        }
        if (since == now.after) {
            Fotografo.shoot(mc, now.name);
            System.out.println("FOTO titan " + now.name + " " + titan.act() + " " + titan.position().subtract(spot(0, 0, 0)) + " " + titan.getHealth());
        }
        if (since == now.after + 6) {
            since = 0;
            if (++shot >= SHOTS.size()) {
                System.out.println("FOTO listo");
                mc.stop();
            }
        }
    }

    private static void film(Minecraft mc, int phase) throws Exception {
        if (since == 1) {
            Fotografo.onServer(mc, player -> titan.skipTo(phase));
        }
        Fotografo.onServer(mc, player -> {
            bot.play();
            puppet.moveTo(bot.getX(), bot.getY(), bot.getZ(), bot.getYRot(), 0.0F);
            Vec3 there = new Vec3(titan.getX(), center.getY(), titan.getZ());
            Vec3 middle = there.add(bot.position()).scale(0.5);
            Vec3 line = bot.position().subtract(there).multiply(1.0, 0.0, 1.0).normalize();
            Vec3 across = new Vec3(-line.z, 0.0, line.x);
            Vec3 wanted = middle.add(across.scale(camera != null && camera.subtract(middle).dot(across) < 0.0 ? -14.0 : 14.0)).add(0.0, 11.0, 0.0);
            camera = camera == null ? wanted : camera.lerp(wanted, 0.04);
            aim = aim == null ? middle : aim.lerp(middle, 0.1);
            FotosTitan.look(player, camera, aim.add(0.0, 0.5, 0.0));
            if (titan.act() != told) {
                told = titan.act();
                System.out.println("FOTO " + since + " " + told + " " + titan.position().subtract(spot(0, 0, 0)) + " bot " + bot.position().subtract(spot(0, 0, 0)) + " vida " + titan.getHealth());
            }
        });
        if (since > 5 && since - lastFrame >= 3) {
            lastFrame = since;
            Fotografo.shoot(mc, String.format("v%d_%05d", phase, since));
            frames++;
        }
        if (since > 950 || titan.isRemoved()) {
            System.out.println("FOTO listo, " + frames + " cuadros");
            mc.stop();
        }
    }

    private FotosPholi() {
    }
}
