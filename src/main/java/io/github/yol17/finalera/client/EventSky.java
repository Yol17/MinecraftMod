package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.event.EventGround;
import io.github.yol17.finalera.event.Look;
import io.github.yol17.finalera.network.EventPayload;
import io.github.yol17.finalera.registry.ModSounds;
import io.github.yol17.finalera.world.EraWeather;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/** Cómo se ve, se oye y se siente un evento del mundo: el cielo, la niebla, la lluvia, el silencio, el viento que empuja y el temblor. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
public final class EventSky {
    /**
     * @param low   el color del horizonte y de la niebla
     * @param high  el color del techo del cielo
     * @param tint  cuánto tapa al cielo de siempre
     * @param sight hasta dónde deja ver la niebla; 0, lo de siempre
     * @param rain  cuánta lluvia, o -1 para no tocarla
     * @param dark  cuánto se oscurece, como en una tormenta
     * @param hush  cuánto se callan los animales
     */
    private record Style(int low, int high, float tint, float sight, float rain, float dark, float hush) {
    }

    private static final Map<Look, Style> STYLES = new EnumMap<>(Map.of(
            Look.HUSH, new Style(0x4E6B46, 0x1C3324, 0.92F, 96.0F, 0.0F, 0.0F, 1.0F),
            Look.RAGE, new Style(0x33443C, 0x15211C, 0.95F, 23.0F, 1.0F, 0.9F, 0.9F),
            Look.GLOOM, new Style(0x8C6A44, 0x46362A, 0.92F, 120.0F, 0.0F, 0.35F, 0.5F),
            Look.BLAZE, new Style(0x8A5E3A, 0x3A2A20, 0.95F, 84.0F, 0.0F, 0.35F, 0.0F),
            Look.DROUGHT, new Style(0xF0E4BE, 0x7FB4DC, 0.75F, 260.0F, 0.0F, 0.0F, 0.0F)));
    /** El que no cambia nada. */
    private static final Style USUAL = new Style(0, 0, 0.0F, 0.0F, -1.0F, 0.0F, 0.0F);

    private static Look look = Look.NONE;
    private static EventGround.Cover cover = EventGround.Cover.ROOF;
    private static Vec3 wind = Vec3.ZERO;
    private static ClientLevel where;
    private static int left;
    /** El último con color: mientras se va, el cielo sigue siendo ese. */
    private static Style style = USUAL;
    /** Cuánto se nota, de 0 a 1. Cambia de a poco. */
    private static float power;
    private static float shake;
    private static float oldShake;
    private static float gust;
    private static int time;
    private static float setRain = -1.0F;
    private static float realRain;
    private static float realThunder;

    @EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            EventPayload.listener = payload -> {
                look = Look.values()[Math.clamp(payload.look(), 0, Look.values().length - 1)];
                cover = EventGround.Cover.values()[Math.clamp(payload.cover(), 0, 2)];
                wind = new Vec3(payload.windX(), 0.0, payload.windZ());
                where = Minecraft.getInstance().level;
                left = 60;
            };
        }

        private Setup() {
        }
    }

    private static boolean isHere() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level == where;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            power = shake = oldShake = 0.0F;
            setRain = -1.0F;
            left = 0;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        time++;
        Look now = --left > 0 && isHere() ? look : Look.NONE;
        Style wanted = STYLES.get(now);
        if (wanted != null && wanted != style) {
            // Entre dos momentos del mismo evento se pasa de un color al otro sin apagarse.
            style = power < 0.05F ? wanted : mix(style, wanted, 0.03F);
            if (near(style, wanted)) {
                style = wanted;
            }
        }
        // Afuera de ese mundo se corta de golpe: adentro de la máquina hay otro cielo.
        power = isHere() ? Mth.approach(power, wanted == null ? 0.0F : 1.0F, wanted == null ? 0.01F : 0.006F) : 0.0F;
        oldShake = shake;
        float trembling = now == Look.SHAKE ? 1.0F : now == Look.CREAK ? 0.22F : now == Look.UNEASE ? 0.05F : 0.0F;
        shake += (trembling - shake) * 0.08F;
        weather(mc.level);
        if (now == Look.RAGE) {
            storm(mc.level, mc.player);
        } else {
            gust = 0.0F;
        }
    }

    private static boolean near(Style a, Style b) {
        return Math.abs(a.sight - b.sight) < 1.0F && Math.abs(a.tint - b.tint) < 0.02F && Math.abs(a.rain - b.rain) < 0.02F;
    }

    private static Style mix(Style from, Style to, float amount) {
        return new Style(FastColor.ARGB32.lerp(Math.max(amount, 0.06F), from.low | 0xFF000000, to.low | 0xFF000000) & 0xFFFFFF, FastColor.ARGB32.lerp(Math.max(amount, 0.06F), from.high | 0xFF000000, to.high | 0xFF000000) & 0xFFFFFF,
                Mth.lerp(amount, from.tint, to.tint), to.sight == 0.0F ? 0.0F : from.sight == 0.0F ? to.sight : Mth.lerp(amount, from.sight, to.sight), to.rain < 0.0F || from.rain < 0.0F ? to.rain : Mth.lerp(amount, from.rain, to.rain),
                Mth.lerp(amount, from.dark, to.dark), Mth.lerp(amount, from.hush, to.hush));
    }

    /** La lluvia que manda el servidor es la de toda la época; la del evento se pone encima, solo en este cliente. */
    private static void weather(ClientLevel level) {
        if (ArenaMood.storm() > 0.0F) {
            // La tormenta fija de la Meganeura manda.
            setRain = -1.0F;
            return;
        }
        boolean active = power > 0.0F && style.rain >= 0.0F;
        if (!active && setRain < 0.0F) {
            return;
        }
        float rain = level.getRainLevel(1.0F);
        float thunder = rain > 0.0F ? level.getThunderLevel(1.0F) / rain : 0.0F;
        // Si cambió desde la última vez, lo cambió el servidor.
        if (setRain < 0.0F || Math.abs(rain - setRain) > 0.001F) {
            realRain = rain;
            realThunder = thunder;
        }
        if (!active) {
            level.setRainLevel(realRain);
            level.setThunderLevel(realThunder);
            setRain = -1.0F;
            return;
        }
        // Lo de ahora entra rápido: la lluvia no espera a que el cielo termine de cambiar.
        float ease = Math.min(1.0F, power * 2.5F);
        setRain = Mth.lerp(ease, realRain, style.rain);
        level.setRainLevel(setRain);
        level.setThunderLevel(Mth.lerp(ease, realThunder, style.dark));
    }

    // ---------- el viento ----------

    /** Cuánto empuja, en ráfagas, de 0 a 1. */
    static float gustAt(int time) {
        return 0.45F + 0.3F * Mth.sin(time / 23.0F) + 0.25F * Mth.sin(time / 9.0F + Mth.sin(time / 41.0F) * 2.0F);
    }

    private static void storm(ClientLevel level, LocalPlayer player) {
        RandomSource random = level.random;
        gust = Mth.clamp(gustAt(time), 0.0F, 1.0F);
        boolean open = cover == EventGround.Cover.OPEN;
        if (open && !player.getAbilities().flying && !player.isSpectator() && !player.isPassenger()) {
            // En el aire no hay roce: con lo mismo saldría volando.
            double push = (player.onGround() ? 0.045 : 0.011) * gust * (player.isCrouching() ? 0.45 : 1.0) * (player.isInWater() ? 0.3 : 1.0);
            player.setDeltaMovement(player.getDeltaMovement().add(wind.x * push, 0.0, wind.z * push));
        }
        if (time % 38 == 0) {
            float loud = open ? 1.0F : cover == EventGround.Cover.TREES ? 0.6F : 0.25F;
            level.playLocalSound(player.getX() - wind.x * 8.0, player.getEyeY() + 3.0, player.getZ() - wind.z * 8.0, SoundEvents.BREEZE_IDLE_GROUND, SoundSource.WEATHER, loud * (0.8F + gust), 0.5F + random.nextFloat() * 0.15F, false);
        }
        // Agua que pasa de costado: se ve para dónde sopla.
        for (int i = 0; i < 18; i++) {
            double x = player.getX() + random.nextDouble() * 26.0 - 13.0 - wind.x * 5.0;
            double z = player.getZ() + random.nextDouble() * 26.0 - 13.0 - wind.z * 5.0;
            double y = player.getY() + random.nextDouble() * 9.0 - 1.0;
            BlockPos at = BlockPos.containing(x, y, z);
            if (y < level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ())) {
                continue;
            }
            level.addParticle(i < 12 ? ParticleTypes.RAIN : ParticleTypes.SPLASH, x, y, z, wind.x * (0.5 + gust), 0.05, wind.z * (0.5 + gust));
        }
    }

    // ---------- el cielo ----------

    /** La neblina de la época, con la del evento encima. La usa TravelEffects. */
    static EraWeather.Climate over(EraWeather.Climate climate) {
        if (climate == null || power <= 0.0F || style.sight == 0.0F) {
            return climate;
        }
        int mist = FastColor.ARGB32.lerp(power * style.tint, climate.mist() | 0xFF000000, style.low | 0xFF000000) & 0xFFFFFF;
        return new EraWeather.Climate(climate.rain(), climate.storm(), Mth.lerp(power, climate.sight(), style.sight), Mth.lerp(power, climate.rainSight(), style.sight), mist);
    }

    /** Hasta dónde se ve con esa neblina: la del evento no va y viene. */
    static float sight(float usual) {
        return power <= 0.0F || style.sight == 0.0F ? usual : Mth.lerp(power, usual, style.sight);
    }

    @SubscribeEvent
    public static void onSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || power <= 0.01F || style.tint <= 0.0F || !isHere() || TunnelView.isOpen()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float light = Mth.clamp(Mth.cos(mc.level.getTimeOfDay(partial) * Mth.TWO_PI) * 2.0F + 0.5F, 0.08F, 1.0F);
        SkyPainter sky = new SkyPainter(event.getModelViewMatrix());
        sky.dome(SkyPainter.mix(0, style.low, light), SkyPainter.mix(0, style.high, light), power * style.tint);
        sky.done();
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onColor(ViewportEvent.ComputeFogColor event) {
        if (power <= 0.01F || style.tint <= 0.0F || !isHere() || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        float light = Mth.clamp(Mth.cos(mc.level.getTimeOfDay((float) event.getPartialTick()) * Mth.TWO_PI) * 2.0F + 0.5F, 0.08F, 1.0F);
        float mix = power * style.tint * 0.8F;
        event.setRed(Mth.lerp(mix, event.getRed(), (style.low >> 16 & 255) / 255.0F * light));
        event.setGreen(Mth.lerp(mix, event.getGreen(), (style.low >> 8 & 255) / 255.0F * light));
        event.setBlue(Mth.lerp(mix, event.getBlue(), (style.low & 255) / 255.0F * light));
    }

    // ---------- el temblor ----------

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        float partial = (float) event.getPartialTick();
        float amount = Mth.lerp(partial, oldShake, shake);
        if (amount < 0.01F || !isHere() || !ClientConfig.QUAKE_SHAKE.get()) {
            return;
        }
        float t = time + partial;
        event.setPitch(event.getPitch() + (Mth.sin(t * 1.9F) + Mth.sin(t * 3.1F + 1.0F) * 0.6F) * 0.75F * amount);
        event.setYaw(event.getYaw() + (Mth.sin(t * 1.5F + 2.0F) + Mth.sin(t * 2.7F) * 0.6F) * 0.55F * amount);
        event.setRoll(event.getRoll() + Mth.sin(t * 2.3F + 0.7F) * 0.9F * amount);
    }

    // ---------- el silencio ----------

    /** Se callan los animales y el ambiente. El ruido de la tierra, no. */
    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        if (power <= 0.05F || style.hush <= 0.0F || !isHere() || event.getSound() == null || event.getSound().getLocation().equals(ModSounds.CAVERN_RUMBLE.value().getLocation())) {
            return;
        }
        SoundSource source = event.getSound().getSource();
        if ((source == SoundSource.AMBIENT || source == SoundSource.NEUTRAL) && Math.random() < power * 4.0F * style.hush) {
            event.setSound(null);
        }
    }

    private EventSky() {
    }
}
