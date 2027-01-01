package io.github.yol17.finalera.client.fall;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.yol17.finalera.client.ClientConfig;
import io.github.yol17.finalera.client.TravelEffects;
import io.github.yol17.finalera.registry.ModSounds;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/**
 * La caída por la grieta, la primera vez. Tapa la carga de la base: si el otro lado tarda, se sigue cayendo por el último tramo hasta que
 * esté. Mantener Esc un segundo la saltea.
 */
public class FallScreen extends ReceivingLevelScreen {
    private static final float SKIP = 1.0F;
    private static final double LONGEST = 60.0;
    /** Para filmarla: cuánto avanza por cuadro, sin importar cuánto tarde la computadora en dibujarlo. Cero es el tiempo de verdad. */
    public static double filmStep;
    /** El reloj de la última que se vio, para las pruebas. */
    public static double lastStory;

    private final BooleanSupplier received;
    private final FallRenderer renderer = new FallRenderer();
    private double story;
    private double extra;
    private long before;
    private float held;
    /** Cuánto falta para terminar de irse a blanco, si se salteó. */
    private float leaving = -1.0F;
    private boolean finale;
    private SoundInstance descent;
    private Bed bed;

    public FallScreen(BooleanSupplier received, Reason reason) {
        super(received, reason);
        this.received = received;
    }

    @Override
    protected void init() {
        super.init();
        if (descent == null) {
            descent = SimpleSoundInstance.forUI(ModSounds.FALL_DESCENT.get(), 1.0F, 1.0F);
            minecraft.getSoundManager().play(descent);
        }
    }

    private void advance() {
        long now = System.nanoTime();
        double step = filmStep > 0.0 ? filmStep : before == 0L ? 0.0 : Math.min((now - before) / 1.0E9, 0.1);
        before = now;
        boolean ready = received.getAsBoolean() || extra > LONGEST;
        if (leaving >= 0.0F) {
            leaving += (float) step;
        } else {
            // Se saltea solo si se lo mantiene: un toque sin querer no hace nada.
            boolean pressed = InputConstants.isKeyDown(minecraft.getWindow().getWindow(), InputConstants.KEY_ESCAPE);
            held = pressed ? held + (float) step : Math.max(0.0F, held - (float) step * 3.0F);
            if (held >= SKIP) {
                leaving = 0.0F;
                quiet();
            }
        }
        if (story < Descent.HOLD) {
            story = Math.min(story + step, Descent.HOLD);
        } else if (ready || finale) {
            if (!finale) {
                finale = true;
                if (bed != null) {
                    bed.fade();
                }
                if (leaving < 0.0F) {
                    minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.FALL_ENDING.get(), 1.0F, 1.0F));
                }
            }
            story = Math.min(story + step, Descent.END);
        } else {
            if (bed == null && leaving < 0.0F) {
                bed = new Bed();
                minecraft.getSoundManager().play(bed);
            }
            extra += step;
        }
        lastStory = story;
    }

    private void quiet() {
        minecraft.getSoundManager().stop(descent);
        if (bed != null) {
            bed.fade();
        }
    }

    @Override
    public void tick() {
        boolean over = leaving >= 0.0F ? leaving > 0.6F && received.getAsBoolean() : story >= Descent.END;
        if (over) {
            onClose();
            TravelEffects.arrive(true);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        advance();
        graphics.flush();
        float comfort = minecraft.options.screenEffectScale().get().floatValue();
        Descent.Frame frame = Descent.at(story, extra, comfort);
        if (leaving >= 0.0F) {
            frame.white = Math.max(frame.white, Mth.clamp(leaving / 0.5F, 0.0F, 1.0F));
        }
        renderer.draw(frame, ClientConfig.flashes());
        if (held > 0.05F && leaving < 0.0F) {
            int shade = (int) (Mth.clamp(held * 4.0F, 0.0F, 1.0F) * 255.0F);
            graphics.drawCenteredString(font, Component.translatable("screen.finalera.skip"), width / 2, height - 30, shade << 24 | 0xFFE8C8);
            graphics.fill(width / 2 - 40, height - 17, width / 2 - 40 + (int) (80.0F * Math.min(held / SKIP, 1.0F)), height - 15, shade << 24 | 0xFFB24A);
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void removed() {
        super.removed();
        if (bed != null) {
            bed.fade();
        }
        // Si la tapó otra apenas empezada, que no quede sonando.
        if (story < 1.0) {
            minecraft.getSoundManager().stop(descent);
        }
        renderer.close();
    }

    /** El viento del tramo que se estira. Entra y sale de a poco. */
    private static final class Bed extends AbstractTickableSoundInstance {
        private boolean fading;

        Bed() {
            super(ModSounds.FALL_HOLD.get(), SoundSource.MASTER, SoundInstance.createUnseededRandom());
            looping = true;
            delay = 0;
            volume = 0.05F;
            relative = true;
            attenuation = Attenuation.NONE;
        }

        void fade() {
            fading = true;
        }

        @Override
        public void tick() {
            volume = Mth.clamp(volume + (fading ? -0.12F : 0.14F), 0.0F, 1.0F);
            if (fading && volume <= 0.0F) {
                stop();
            }
        }
    }
}
