package io.github.yol17.finalera.gametest;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.client.EndingScene;
import io.github.yol17.finalera.ship.Landing;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.EraWeather;
import java.nio.FloatBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

/**
 * Los paisajes que se ven adentro de los vidrios de la caída. De cada uno saca dos imágenes: el color, y a qué distancia está cada punto,
 * que es lo que después deja mirarlos con profundidad. Escenas: paisaje_presente, paisaje_cretacico, paisaje_jurasico, paisaje_triasico,
 * paisaje_erupcion y paisaje_carbonifero.
 */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
final class FotosPaisajes {
    /** El bioma, la hora, cuánto se mira para arriba y cuántas fotos. Sin bioma, el presente. */
    private record Place(String biome, long hour, float pitch, int shots) {
    }

    private record Spot(Vec3 eye, float yaw, double score) {
    }

    private static final int LOAD = 1000;
    private static final int EACH = 90;
    private static volatile List<Spot> spots = List.of();
    private static int place = -1;
    private static int since;
    private static String wanted;
    private static float ending;

    private static List<Place> places(String scene) {
        return switch (scene.substring(8)) {
            case "presente" -> List.of(new Place("", 1200L, -3.0F, 4), new Place("", 11900L, -3.0F, 3));
            case "cretacico" -> List.of(new Place("araucaria_forest", 11900L, -4.0F, 5), new Place("kawas_forest", 11900L, -3.0F, 4), new Place("red_plain", 11900L, -3.0F, 4));
            case "jurasico" -> List.of(new Place("fern_savanna", 11900L, -3.0F, 4), new Place("polar_forest", 16500L, -9.0F, 4));
            case "triasico" -> List.of(new Place("ash_valley", 3000L, -3.0F, 4), new Place("gypsum_flats", 11900L, -3.0F, 3));
            case "erupcion" -> List.of(new Place("ash_valley", 3000L, -9.0F, 4));
            default -> List.of(new Place("coal_swamp", 3500L, -2.0F, 5), new Place("calamites_marsh", 3500L, -2.0F, 3));
        };
    }

    static void tick(Minecraft mc, String scene) {
        List<Place> places = places(scene);
        if (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen)) {
            mc.setScreen(null);
        }
        if (place < 0 || since++ > LOAD + EACH * places.get(place).shots) {
            place++;
            since = 0;
            spots = List.of();
            ending = 0.0F;
            if (place == places.size()) {
                System.out.println("FOTO listo");
                Runtime.getRuntime().halt(0);
            }
            mc.options.gamma().set(0.5);
            mc.options.fov().set(80);
            mc.options.bobView().set(false);
            mc.options.renderDistance().set(12);
            mc.options.cloudStatus().set(CloudStatus.FANCY);
            Place now = places.get(place);
            Fotografo.onServer(mc, player -> go(player, now));
        }
        Place now = places.get(place);
        if (since == LOAD - 60) {
            Fotografo.onServer(mc, player -> spots = scout(player, now));
        }
        int shot = (since - LOAD) / EACH;
        int step = (since - LOAD) % EACH;
        if (since < LOAD || shot >= now.shots || spots.size() <= shot) {
            return;
        }
        Spot spot = spots.get(shot);
        if (step == 0) {
            ending = 0.0F;
            Fotografo.onServer(mc, player -> player.connection.teleport(spot.eye.x, spot.eye.y - player.getEyeHeight(), spot.eye.z, spot.yaw, now.pitch));
        }
        if (scene.endsWith("erupcion")) {
            // Dos momentos: cuando recién estalla y con todo el cielo cerrado.
            float moment = shot % 2 == 0 ? 0.6F : 0.76F;
            ending = Math.min(moment, step < 8 ? 0.01F : (step - 8) / 60.0F * moment);
            EndingScene.feed(Era.CENIZA, ending, null);
        }
        if (step == EACH - 4) {
            wanted = String.format("%s_%d%d", scene.substring(8), place, shot);
        }
    }

    private static void go(ServerPlayer player, Place now) {
        var server = player.server;
        server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
        server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
        server.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        ServerLevel level = server.overworld();
        BlockPos at = player.blockPosition();
        if (now.biome.isEmpty()) {
            // Una pradera con montañas cerca: lo que más se parece a "nuestro mundo".
            var found = level.findClosestBiome3d(biome -> biome.is(net.minecraft.world.level.biome.Biomes.MEADOW) || biome.is(net.minecraft.world.level.biome.Biomes.FLOWER_FOREST), at, 6400, 32, 64);
            at = found == null ? at : found.getFirst();
        } else {
            var key = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, now.biome));
            Era era = Era.with(key);
            level = server.getLevel(era.dimension);
            long time = 13000L;
            while (EraWeather.of(era) != null && (EraWeather.rains(era, time) || EraWeather.rains(era, time + 1200))) {
                time += 100L;
            }
            server.getWorldData().overworldData().setGameTime(time);
            var found = level.findClosestBiome3d(biome -> biome.is(key), new BlockPos(0, 70, 0), 6400, 32, 64);
            at = found == null ? BlockPos.ZERO : found.getFirst();
        }
        server.overworld().setDayTime(now.hour);
        level.setDayTime(now.hour);
        System.out.println("FOTO " + now.biome + " en " + at.toShortString());
        player.teleportTo(level, at.getX() + 0.5, 130.0, at.getZ() + 0.5, 0.0F, 20.0F);
    }

    /** Busca desde dónde se ve mejor: lejos al medio, algo cerca a los costados y nada pegado a la cara. */
    private static List<Spot> scout(ServerPlayer player, Place now) {
        ServerLevel level = player.serverLevel();
        List<Spot> all = new ArrayList<>();
        BlockPos center = player.blockPosition();
        var home = level.getBiome(center);
        for (int dx = -64; dx <= 64; dx += 8) {
            for (int dz = -64; dz <= 64; dz += 8) {
                int x = center.getX() + dx;
                int z = center.getZ() + dz;
                if (!now.biome.isEmpty() && !level.getBiome(new BlockPos(x, 75, z)).is(home)) {
                    continue;
                }
                BlockPos ground = Landing.ground(level, x, z);
                int water = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                double floor = level.getFluidState(ground.above()).isEmpty() ? ground.getY() + 1 : Math.min(water, level.getSeaLevel() + 1);
                for (double up : new double[] {2.2, 5.0}) {
                    Vec3 eye = new Vec3(x + 0.5, floor + up, z + 0.5);
                    if (!level.isEmptyBlock(BlockPos.containing(eye)) || !level.isEmptyBlock(BlockPos.containing(eye).above())) {
                        continue;
                    }
                    for (int yaw = 0; yaw < 360; yaw += 30) {
                        all.add(new Spot(eye, yaw, score(level, player, eye, yaw)));
                    }
                }
            }
        }
        all.sort(Comparator.comparingDouble(spot -> -spot.score));
        List<Spot> best = new ArrayList<>();
        for (Spot spot : all) {
            if (best.stream().allMatch(other -> other.eye.distanceTo(spot.eye) > 18.0) && best.size() < now.shots) {
                best.add(spot);
                System.out.println("FOTO mirador " + spot);
            }
        }
        return best;
    }

    private static double score(ServerLevel level, ServerPlayer player, Vec3 eye, float yaw) {
        double sum = 0.0;
        int close = 0;
        for (int side = -3; side <= 3; side++) {
            for (int tilt = -1; tilt <= 1; tilt++) {
                Vec3 to = eye.add(Vec3.directionFromRotation(tilt * 13.0F - 3.0F, yaw + side * 15.0F).scale(90.0));
                var hit = level.clip(new ClipContext(eye, to, ClipContext.Block.VISUAL, ClipContext.Fluid.ANY, player));
                double far = hit.getType() == HitResult.Type.MISS ? 90.0 : hit.getLocation().distanceTo(eye);
                if (far < 4.0) {
                    return -1.0;
                }
                close += far > 6.0 && far < 22.0 && Math.abs(side) >= 2 ? 1 : 0;
                // Al medio conviene ver lejos; al costado, que haya algo que pase cerca.
                sum += Math.abs(side) < 2 ? Math.min(far, 70.0) : Math.min(far, 25.0);
            }
        }
        return sum + Math.min(close, 7) * 22.0;
    }

    /** El color y la distancia, apenas termina de dibujarse el mundo. */
    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) throws Exception {
        if (wanted == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL) {
            return;
        }
        String name = wanted;
        wanted = null;
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        Path folder = Path.of("fotos");
        Files.createDirectories(folder);
        try (NativeImage image = Screenshot.takeScreenshot(target)) {
            image.writeToFile(folder.resolve(name + ".png"));
        }
        target.bindWrite(false);
        int width = target.width;
        int height = target.height;
        FloatBuffer depth = MemoryUtil.memAllocFloat(width * height);
        GL11.glReadPixels(0, 0, width, height, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, depth);
        float a = event.getProjectionMatrix().m22();
        float b = event.getProjectionMatrix().m32();
        try (NativeImage image = new NativeImage(width, height, false)) {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    float d = depth.get((height - 1 - y) * width + x);
                    // Un bloque sobre la distancia, en dieciséis bits: rojo lo grueso y verde lo fino. El cielo queda en cero.
                    float far = d >= 1.0F ? Float.MAX_VALUE : b / (d * 2.0F - 1.0F + a);
                    int near = Math.clamp(Math.round(65535.0F / Math.max(Math.abs(far), 1.0F)), 0, 65535);
                    image.setPixelRGBA(x, y, 0xFF000000 | (near & 255) << 8 | near >> 8);
                }
            }
            image.writeToFile(folder.resolve(name + "_lejos.png"));
        }
        MemoryUtil.memFree(depth);
        System.out.println("FOTO " + name);
    }

    private FotosPaisajes() {
    }
}
