package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModSounds;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanMeganeura;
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
    /** La tormenta de la Meganeura es otro tema: primero uno que crece mientras la junta, y al caer los rayos, el grande. Mientras tanto las capas siguen dando vueltas, calladas. */
    private static final String[] STORM = {"music.meganeura_gather", "music.meganeura_tempest"};
    private static final float[] STORM_LOUD = {0.8F, 0.62F};
    private static final Layer[] storm = new Layer[2];
    private static int storming;
    private static Titan foe;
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
            foe = null;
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
        weather(mc, fight ? stormOf(foe) : 0);
        for (int i = 0; i < LAYERS.size(); i++) {
            Layer layer = LAYERS.get(i);
            layer.want = fight && storming == 0 && i < phase ? LOUD[phase - 1] : 0.0F;
            layer.fall = storming > 0 ? 0.06F : 0.009F;
        }
        if (!fight && !LAYERS.isEmpty() && LAYERS.stream().allMatch(layer -> layer.heard <= 0.0F) && storm[0] == null && storm[1] == null) {
            stop(mc);
        }
    }

    /** 1 mientras junta la tormenta, 2 mientras caen los rayos. Si la tormenta pasa a tener otros momentos, se cambia solo acá. */
    private static int stormOf(Titan titan) {
        if (!(titan instanceof TitanMeganeura meganeura) || !titan.isAlive()) {
            return 0;
        }
        return meganeura.act() == TitanMeganeura.Act.SUMMON ? 1 : meganeura.act() == TitanMeganeura.Act.TEMPEST ? 2 : 0;
    }

    private static void weather(Minecraft mc, int now) {
        if (now != storming) {
            storming = now;
            if (now > 0 && mc.options.getSoundSourceVolume(SoundSource.MUSIC) > 0.0F) {
                if (storm[now - 1] != null) {
                    mc.getSoundManager().stop(storm[now - 1]);
                }
                Layer layer = new Layer(ModSounds.titan(STORM[now - 1]), now == 2);
                // Los rayos entran de golpe, y ninguna de las dos baja con los avisos: acá la música es parte del aviso.
                layer.rise = now == 2 ? 1.0F : 0.1F;
                layer.fall = now == 2 ? 0.012F : 0.12F;
                layer.ducks = false;
                layer.want = STORM_LOUD[now - 1];
                storm[now - 1] = layer;
                mc.getSoundManager().play(layer);
            }
        }
        for (int i = 0; i < 2; i++) {
            Layer layer = storm[i];
            if (layer != null && storming != i + 1) {
                layer.want = 0.0F;
                if (layer.heard <= 0.0F) {
                    mc.getSoundManager().stop(layer);
                    storm[i] = null;
                }
            }
        }
    }

    /** Busca al titán. Dormido y cerca, se van leyendo los archivos; despierto, suena. */
    private static void look(Minecraft mc) {
        Titan titan = mc.level.getEntitiesOfClass(Titan.class, mc.player.getBoundingBox().inflate(80.0, 140.0, 80.0), Titan::isAlive).stream().min(Comparator.comparingDouble(mc.player::distanceToSqr)).orElse(null);
        if (titan == null) {
            return;
        }
        foe = titan;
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
        if (!loud && theme.equals("meganeura")) {
            for (String name : STORM) {
                Layer layer = new Layer(ModSounds.titan(name), false);
                LAYERS.add(layer);
                mc.getSoundManager().play(layer);
            }
        }
    }

    private static void stop(Minecraft mc) {
        LAYERS.forEach(mc.getSoundManager()::stop);
        LAYERS.clear();
        for (int i = 0; i < 2; i++) {
            if (storm[i] != null) {
                mc.getSoundManager().stop(storm[i]);
                storm[i] = null;
            }
        }
        storming = 0;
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
        private float rise = 0.014F;
        private float fall = 0.009F;
        private boolean ducks = true;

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
            heard = Mth.approach(heard, want, want > heard ? rise : fall);
            volume = heard * (ducks ? level : 1.0F);
        }
    }

    private TitanMusic() {
    }
}
