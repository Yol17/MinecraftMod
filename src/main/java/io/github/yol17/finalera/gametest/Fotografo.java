package io.github.yol17.finalera.gametest;

import com.mojang.blaze3d.platform.NativeImage;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.entity.Carnotaurus;
import io.github.yol17.finalera.entity.Dinosaur.Action;
import io.github.yol17.finalera.registry.ModEntities;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Abre un mundo plano, pone al Carnotaurus en cada estado y saca fotos. Solo funciona con -Dfinalera.foto=true. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
public final class Fotografo {
    private static final boolean ON = Boolean.getBoolean("finalera.foto");
    private static final Action[] POSES = {Action.NONE, Action.WARN, Action.WINDUP, Action.STUN, Action.SLEEP};
    private static final List<Carnotaurus> CAST = new ArrayList<>();
    private static boolean started;
    private static int ticks;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) throws Exception {
        if (!ON) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (!started) {
            if (mc.getOverlay() == null && mc.screen != null) {
                started = true;
                mc.options.pauseOnLostFocus = false;
                mc.options.renderDistance().set(6);
                LevelSettings settings = new LevelSettings("foto", GameType.CREATIVE, false, Difficulty.EASY, true, new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel("foto", settings, new WorldOptions(1L, false, false),
                        registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(), mc.screen);
            }
            return;
        }
        if (mc.level == null || mc.player == null || mc.getSingleplayerServer() == null) {
            return;
        }
        ticks++;
        mc.options.hideGui = true;
        if (ticks == 60) {
            mc.getSingleplayerServer().execute(() -> setUp(mc));
        }
        if (ticks == 90) {
            mc.setScreen(null);
        }
        // Mientras tanto, el último camina y después corre.
        if (ticks > 80 && CAST.size() > POSES.length) {
            Carnotaurus walker = CAST.getLast();
            mc.getSingleplayerServer().execute(() -> walker.getNavigation().moveTo(walker.getX() + 6.0, walker.getY(), 12.0, ticks > 150 ? 1.35 : 0.9));
        }
        if (ticks == 126 || ticks == 140 || ticks == 190) {
            shoot(mc, "foto" + ticks);
        }
        if (ticks == 200) {
            System.out.println("FOTO listo");
            mc.stop();
        }
    }

    private static void setUp(Minecraft mc) {
        ServerLevel level = mc.getSingleplayerServer().overworld();
        level.setDayTime(5000);
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        double y = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, 0, 0);
        for (int i = 0; i <= POSES.length; i++) {
            Carnotaurus dino = ModEntities.CARNOTAURUS.get().create(level);
            boolean walker = i == POSES.length;
            // Dos filas, todos de costado.
            dino.moveTo(walker ? -14.0 : (i % 3) * 9.0 - 9.0, y, walker ? 12.0 : i < 3 ? 0.0 : 6.0, -90.0F, 0.0F);
            dino.yBodyRot = dino.yHeadRot = -90.0F;
            dino.goalSelector.removeAllGoals(goal -> true);
            dino.targetSelector.removeAllGoals(goal -> true);
            level.addFreshEntity(dino);
            if (!walker) {
                dino.setAction(POSES[i]);
            }
            CAST.add(dino);
        }
        ServerPlayer player = level.getServer().getPlayerList().getPlayers().getFirst();
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.connection.teleport(0.0, y + 6.0, 21.0, 180.0F, 20.0F);
    }

    private static void shoot(Minecraft mc, String name) throws Exception {
        Path folder = Path.of("fotos");
        Files.createDirectories(folder);
        try (NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(folder.resolve(name + ".png"));
        }
        System.out.println("FOTO " + name);
    }

    private Fotografo() {
    }
}
