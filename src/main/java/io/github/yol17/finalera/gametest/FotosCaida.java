package io.github.yol17.finalera.gametest;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.client.fall.FallScreen;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.ship.Ruin;
import io.github.yol17.finalera.ship.Shell;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

/**
 * La primera caída, como le pasa a cualquiera: mundo nuevo, en supervivencia y caminando a la grieta. Filma la pantalla cuadro por cuadro con
 * un reloj propio, así el video sale parejo aunque la computadora de las fotos sea lenta.
 */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
final class FotosCaida {
    private static final int FRAMES = 60;
    private static volatile BlockPos core;
    private static String shown = "";
    private static boolean walking;
    private static int frame;
    private static int inside;
    private static int walked;
    private static long started;

    static void tick(Minecraft mc, int ticks) throws Exception {
        String now = mc.screen == null ? "nada" : mc.screen.getClass().getSimpleName();
        if (!now.equals(shown)) {
            shown = now;
            System.out.println("FOTO pantalla " + now + " en el tick " + ticks + ", " + (mc.level == null ? "sin mundo" : mc.level.dimension().location()));
        }
        if (ticks == 40) {
            FallScreen.filmStep = 1.0 / FRAMES;
            mc.options.showAutosaveIndicator().set(false);
            Fotografo.onServer(mc, player -> {
                core = Ruin.get(player.server).raise(player.server.overworld());
                BlockPos door = Shell.form(player.server, Shell.shapeOf(player.server), true).door();
                player.setGameMode(GameType.SURVIVAL);
                player.connection.teleport(core.getX() + door.getX() + 7.5, core.getY() + 0.5, core.getZ() + 0.5, 90.0F, 0.0F);
            });
        }
        boolean loading = mc.screen instanceof ReceivingLevelScreen;
        if (mc.screen != null && !loading && ticks > 60) {
            mc.setScreen(null);
        }
        if (core == null || ticks < 240) {
            return;
        }
        boolean base = mc.level.dimension() == Interior.LEVEL;
        if (!base) {
            // A pie, derecho a la grieta.
            mc.player.setYRot(90.0F);
            mc.options.keyUp.setDown(!loading);
            if (!walking) {
                walking = true;
                System.out.println("FOTO camina hacia la grieta desde " + mc.player.position());
            }
            if (++walked % 100 == 0) {
                System.out.println("FOTO sigue en " + mc.player.position());
            }
            if (walked == 3000) {
                finish(mc);
            }
            return;
        }
        mc.options.keyUp.setDown(false);
        if (!loading && ++inside == 40) {
            System.out.println("FOTO despierta en " + mc.player.position() + " mirando a " + mc.player.getYRot() + ", vida " + mc.player.getHealth() + ", cuadros " + frame);
            Fotografo.shoot(mc, "llegada");
            finish(mc);
        }
    }

    private static void finish(Minecraft mc) {
        System.out.println("FOTO listo");
        Runtime.getRuntime().halt(0);
    }

    @SubscribeEvent
    public static void onFrame(RenderFrameEvent.Post event) throws Exception {
        Minecraft mc = Minecraft.getInstance();
        Screen screen = mc.screen;
        if (!System.getProperty("finalera.foto", "").equals("caida") || !(screen instanceof FallScreen)) {
            return;
        }
        if (FallScreen.lastStory < 0.02 && frame > 0) {
            // El juego abre la pantalla dos veces: se filma la que queda.
            frame = 0;
        }
        if (frame == 0) {
            started = System.currentTimeMillis();
        }
        Fotografo.shoot(mc, String.format("caida_%05d", frame++));
        if (frame % 60 == 0) {
            System.out.println("FOTO van " + frame + " cuadros, historia " + FallScreen.lastStory + ", " + (System.currentTimeMillis() - started) / frame + " ms cada uno");
        }
    }

    private FotosCaida() {
    }
}
