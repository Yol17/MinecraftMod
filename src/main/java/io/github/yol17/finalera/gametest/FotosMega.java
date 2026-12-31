package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.TitanArena;
import io.github.yol17.finalera.titan.TitanArenas;
import io.github.yol17.finalera.titan.TitanMeganeura;
import io.github.yol17.finalera.titan.TitanMeganeura.Act;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Fotos y videos de la Meganeura: titan_mfotos, y titan_mvideo1 a 3. */
final class FotosMega {
    private static final List<String> SHOTS = List.of("a_arbol", "b_dormida", "c_posada", "d_viento", "e_punta", "f_aturdida", "g_se_lo_lleva", "h_en_el_lomo", "i_planeador", "j_planeador_yo");
    private static volatile BlockPos center = BlockPos.ZERO;
    private static volatile TitanMeganeura titan;
    private static volatile MegaBot bot;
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
            Fotografo.onServer(mc, FotosMega::setUp);
        }
        if (step == 60) {
            mc.setScreen(null);
        }
        if (step == 240) {
            Fotografo.onServer(mc, FotosMega::cast);
        }
        if (step < 300) {
            return;
        }
        since++;
        if (scene.equals("titan_mfotos")) {
            stills(mc);
        } else {
            film(mc, scene.charAt(scene.length() - 1) - '0');
        }
    }

    private static Vec3 spot(double x, double y, double z) {
        return Vec3.atBottomCenterOf(center).add(x, y, z);
    }

    private static void setUp(ServerPlayer player) {
        player.serverLevel().setDayTime(4500);
        player.server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), "finalera titan meganeura");
        center = TitanArenas.get(player.serverLevel()).all().getFirst().arena().center();
        player.setGameMode(GameType.CREATIVE);
        player.setInvulnerable(true);
        FotosTitan.look(player, spot(40, 40, -60), spot(0, 38, 0));
    }

    private static void cast(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        titan = (TitanMeganeura) level.getEntity(TitanArenas.get(level).all().getFirst().guard());
        bot = new MegaBot(level, spot(0, 0, -32), titan);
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

    private static Vec3 perch() {
        return Vec3.atBottomCenterOf(titan.arena().points(TitanArena.PERCH).stream().min(Comparator.comparingInt(BlockPos::getY)).orElseThrow());
    }

    private static Vec3 tip() {
        return Vec3.atBottomCenterOf(titan.arena().points(TitanArena.TIP).stream().min(Comparator.comparingInt(BlockPos::getY)).orElseThrow());
    }

    /** Desde afuera del árbol, a esa distancia y altura del lugar. */
    private static void outside(ServerPlayer player, Vec3 at, double far, double up, double turn) {
        Vec3 way = at.subtract(spot(0, 0, 0)).multiply(1.0, 0.0, 1.0).normalize().yRot((float) turn);
        FotosTitan.look(player, at.add(way.scale(far)).add(0.0, up, 0.0), at.add(0.0, 2.0, 0.0));
    }

    private static void stills(Minecraft mc) throws Exception {
        if (shot >= SHOTS.size()) {
            return;
        }
        String now = SHOTS.get(shot);
        int after = switch (now) {
            case "a_arbol" -> 30;
            case "e_punta" -> 150;
            case "h_en_el_lomo" -> 72;
            default -> 34;
        };
        mc.options.hideGui = !(now.equals("c_posada") || now.equals("h_en_el_lomo") || now.equals("j_planeador_yo"));
        if (since == 1) {
            Fotografo.onServer(mc, player -> stage(player, now));
        }
        if (now.equals("e_punta")) {
            Fotografo.onServer(mc, player -> {
                bot.setPos(tip());
                puppet.setPos(tip());
            });
        }
        if (now.equals("g_se_lo_lleva")) {
            Fotografo.onServer(mc, player -> {
                puppet.setPos(bot.position());
                FotosTitan.look(player, titan.position().add(9.0, 1.0, 9.0), titan.position().add(0.0, 1.0, 0.0));
            });
        }
        if (now.equals("h_en_el_lomo")) {
            real(mc);
        }
        if (now.equals("i_planeador") && since == 4) {
            mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
        if (now.equals("j_planeador_yo") && since == 4) {
            mc.options.setCameraType(CameraType.FIRST_PERSON);
        }
        if (since == after) {
            Fotografo.shoot(mc, now);
            System.out.println("FOTO titan " + now + " " + titan.act() + " " + titan.position().subtract(spot(0, 0, 0)) + " vida " + titan.getHealth() + " jugador " + mc.player.position().subtract(spot(0, 0, 0)) + " " + mc.player.getDeltaMovement());
        }
        if (since == after + 6) {
            since = 0;
            if (++shot >= SHOTS.size()) {
                System.out.println("FOTO listo");
                mc.stop();
            }
        }
    }

    private static void stage(ServerPlayer player, String now) {
        player.setGameMode(GameType.CREATIVE);
        switch (now) {
            case "a_arbol" -> FotosTitan.look(player, spot(46, 44, -78), spot(0, 38, 0));
            case "b_dormida" -> FotosTitan.look(player, spot(3, 5, -13), spot(0, 1.5, 0));
            case "c_posada", "d_viento", "f_aturdida" -> {
                titan.skipTo(now.equals("f_aturdida") ? 2 : 1);
                titan.setPos(perch());
                titan.act(now.equals("c_posada") ? Act.REST : now.equals("d_viento") ? Act.GUST : Act.STUNNED);
                bot.setPos(perch().add(1.5, 0.0, 2.0));
                puppet.setPos(bot.position());
                if (now.equals("c_posada")) {
                    player.setGameMode(GameType.SURVIVAL);
                    player.getAbilities().mayfly = true;
                }
                outside(player, perch(), 11.0, 4.0, 0.5);
            }
            case "e_punta" -> {
                titan.setPos(tip().add(20.0, 8.0, 0.0));
                titan.skipTo(2);
                outside(player, tip(), 22.0, 6.0, 0.9);
            }
            case "g_se_lo_lleva" -> {
                titan.skipTo(3);
                titan.setPos(spot(26, 40, 0));
                bot.startRiding(titan, true);
                titan.act(Act.CARRY);
            }
            case "h_en_el_lomo" -> {
                // Un jugador de verdad, con el gancho, contra una que está quieta en el aire.
                bot.stopRiding();
                titan.free(false);
                titan.skipTo(3);
                titan.setPos(spot(30, 40, 0));
                bot.setPos(spot(30, 34, -24));
                titan.hover();
                player.setGameMode(GameType.SURVIVAL);
                player.getInventory().selected = 0;
                player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.HOOK.toStack());
                player.getInventory().setItem(1, ModItems.CHITIN_SPEAR.toStack());
                player.getAbilities().mayfly = true;
                FotosTitan.look(player, spot(30, 42, -16), spot(30, 42, 0));
            }
            case "i_planeador", "j_planeador_yo" -> {
                titan.free(false);
                titan.act(Act.LEAVE);
                player.setGameMode(GameType.SURVIVAL);
                player.getAbilities().mayfly = false;
                player.getAbilities().flying = false;
                player.onUpdateAbilities();
                player.setItemInHand(InteractionHand.MAIN_HAND, ModItems.GLIDER.toStack());
                player.connection.teleport(spot(34, 60, 0).x, spot(34, 60, 0).y, spot(34, 60, 0).z, 60.0F, 14.0F);
            }
            default -> {
            }
        }
    }

    /** Tira el gancho con la tecla, espera estar arriba, cambia a la lanza y pega con la mira. */
    private static void real(Minecraft mc) throws Exception {
        if (since == 8) {
            Vec3 way = titan.getParts()[1].getBoundingBox().getCenter().subtract(mc.player.getEyePosition());
            mc.player.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
            mc.player.setXRot((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
        }
        if (since == 10) {
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        }
        if (since == 15 || since == 19) {
            Fotografo.shoot(mc, "h_a_soga" + since);
        }
        if (since >= 10 && since < 46 && since % 4 == 0) {
            System.out.println("FOTO soga tick " + since + " a " + mc.player.distanceTo(titan) + ", montado " + (mc.player.getVehicle() != null));
        }
        if (since == 46) {
            mc.options.keyUse.setDown(false);
            System.out.println("FOTO gancho de verdad: montado " + (mc.player.getVehicle() == null ? "no" : mc.player.getVehicle().getType()) + " " + titan.act());
            mc.gameMode.releaseUsingItem(mc.player);
            mc.player.getInventory().selected = 1;
            mc.player.setXRot(70.0F);
            mc.player.setYRot(titan.getYRot());
        }
        if (since == 54) {
            boolean aimed = mc.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof io.github.yol17.finalera.titan.TitanPart;
            System.out.println("FOTO desde el lomo la mira da en ella: " + aimed + ", vida antes " + titan.getHealth());
            if (aimed) {
                mc.gameMode.attack(mc.player, ((EntityHitResult) mc.hitResult).getEntity());
            }
        }
        if (since == 58) {
            System.out.println("FOTO después del golpe " + titan.getHealth());
            mc.player.setXRot(20.0F);
        }
    }

    private static void film(Minecraft mc, int phase) throws Exception {
        if (since == 1) {
            Fotografo.onServer(mc, player -> {
                titan.skipTo(phase);
                bot.setPos(perch());
            });
        }
        Fotografo.onServer(mc, player -> {
            bot.play();
            boolean up = bot.isPassenger();
            puppet.moveTo(bot.getX(), bot.getY(), bot.getZ(), up ? titan.getYRot() : bot.getYRot(), 0.0F);
            // De afuera, siguiendo a los dos; más lejos cuanto más separados están.
            Vec3 middle = titan.position().add(bot.position()).scale(0.5);
            double wide = Math.max(12.0, Math.min(26.0, titan.position().distanceTo(bot.position()) * 0.8 + 9.0));
            Vec3 out = middle.subtract(spot(0, 0, 0)).multiply(1.0, 0.0, 1.0);
            out = out.length() < 1.0 ? new Vec3(1.0, 0.0, 0.0) : out.normalize();
            Vec3 wanted = middle.add(out.yRot(0.6F).scale(wide)).add(0.0, wide * 0.35, 0.0);
            camera = camera == null ? wanted : camera.lerp(wanted, 0.06);
            aim = aim == null ? middle : aim.lerp(middle, 0.14);
            FotosTitan.look(player, camera, aim.add(0.0, 1.0, 0.0));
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
        if (since > 1000 || titan.isRemoved()) {
            System.out.println("FOTO listo, " + frames + " cuadros");
            mc.stop();
        }
    }

    private FotosMega() {
    }
}
