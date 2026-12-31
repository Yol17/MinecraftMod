package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModSounds;
import io.github.yol17.finalera.titan.Titan;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * La música de las peleas. Cada titán tiene tres capas del mismo largo que arrancan juntas y dan vueltas a la vez: la fase decide cuáles se oyen.
 * Baja sola cuando suena un aviso, porque los ataques se reconocen de oído.
 */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
public final class TitanMusic {
    /** Volumen según la fase: con más capas, cada una más baja, así la pelea no se va haciendo cada vez más fuerte. */
    private static final float[] LOUD = {0.62F, 0.54F, 0.47F};
    private static final int WARM_UP = 40;
    private static final List<Layer> LAYERS = new ArrayList<>();
    private static String theme = "";
    /** Cuánto falta para que las tres capas estén leídas del disco. Si arrancaran antes, cada una empezaría a destiempo. */
    private static int warming;
    private static int phase;
    /** Cuánto hace que no se ve al titán peleando. */
    private static int quiet = 1000;
    private static int duck;
    private static float level = 1.0F;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            stop(mc);
            theme = "";
            quiet = 1000;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        if (mc.level.getGameTime() % 10 == 0) {
            look(mc);
        }
        quiet++;
        duck = Math.max(0, duck - 1);
        level = Mth.approach(level, duck > 0 ? 0.42F : 1.0F, duck > 0 ? 0.12F : 0.03F);
        if (theme.isEmpty()) {
            return;
        }
        if (warming > 0) {
            if (--warming == 0) {
                stop(mc);
            }
            return;
        }
        boolean fight = quiet < 60;
        // Con la música apagada en las opciones, o recién cortada por el juego, no insiste a cada rato.
        boolean may = mc.options.getSoundSourceVolume(SoundSource.MUSIC) > 0.0F && (LAYERS.isEmpty() || mc.level.getGameTime() % 40 == 0);
        if (fight && may && LAYERS.stream().noneMatch(layer -> mc.getSoundManager().isActive(layer))) {
            stop(mc);
            play(mc, true);
        }
        if (fight && mc.level.getGameTime() % 20 == 0) {
            mc.getMusicManager().stopPlaying();
        }
        for (int i = 0; i < LAYERS.size(); i++) {
            LAYERS.get(i).want = fight && i < phase ? LOUD[phase - 1] : 0.0F;
        }
        if (!fight && !LAYERS.isEmpty() && LAYERS.stream().allMatch(layer -> layer.heard <= 0.0F)) {
            stop(mc);
        }
    }

    /** Busca al titán. Dormido y cerca, se van leyendo los archivos; despierto, suena. */
    private static void look(Minecraft mc) {
        Titan titan = mc.level.getEntitiesOfClass(Titan.class, mc.player.getBoundingBox().inflate(80.0, 140.0, 80.0), Titan::isAlive).stream().min(Comparator.comparingDouble(mc.player::distanceToSqr)).orElse(null);
        if (titan == null) {
            return;
        }
        String name = BuiltInRegistries.ENTITY_TYPE.getKey(titan.getType()).getPath().replace("titan_", "");
        if (!name.equals(theme)) {
            stop(mc);
            theme = name;
            warming = WARM_UP;
            play(mc, false);
        }
        if (!titan.isAsleep()) {
            quiet = 0;
            phase = Mth.clamp(titan.phase(), 1, 3);
        }
    }

    private static void play(Minecraft mc, boolean loud) {
        for (int i = 1; i <= 3; i++) {
            Layer layer = new Layer(ModSounds.titan("music." + theme + "_" + i), loud);
            LAYERS.add(layer);
            mc.getSoundManager().play(layer);
        }
    }

    private static void stop(Minecraft mc) {
        LAYERS.forEach(mc.getSoundManager()::stop);
        LAYERS.clear();
    }

    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        if (event.getSound() == null || !event.getSound().getLocation().getNamespace().equals(FinalEra.MOD_ID)) {
            return;
        }
        String name = event.getSound().getLocation().getPath();
        if (name.startsWith("titan_") && (name.endsWith("_warn") || name.endsWith(".breathe"))) {
            duck = Math.max(duck, name.contains("wildfire") || name.contains("tempest") ? 64 : 28);
        }
    }

    private static final class Layer extends AbstractTickableSoundInstance {
        private float want;
        private float heard;

        private Layer(SoundEvent sound, boolean loops) {
            super(sound, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            looping = loops;
            delay = 0;
            relative = true;
            attenuation = Attenuation.NONE;
            volume = 0.0F;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            heard = Mth.approach(heard, want, want > heard ? 0.014F : 0.009F);
            volume = heard * level;
        }
    }

    private TitanMusic() {
    }
}
