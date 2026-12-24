package io.github.yol17.finalera.client;

import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.client.screen.TimeTunnelScreen;
import io.github.yol17.finalera.ship.Bubble;
import io.github.yol17.finalera.world.Ending;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.EraWeather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FogType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionTransitionScreenEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Vector3f;

/** Lo que se siente cerca de la máquina: temblor, niebla, destello y el borde de la burbuja. Todo con lo que ya trae el juego. */
public final class TravelEffects {
    private static final DustParticleOptions AMBER = new DustParticleOptions(new Vector3f(1.0F, 0.68F, 0.22F), 1.1F);
    /** De 0 a 1: cuánto se descontrola todo. */
    private static float power;
    private static float oldPower;
    private static float flash;
    private static float oldFlash;
    private static float wanted;
    private static int time;
    private static boolean accident;

    public static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(TravelEffects::tunnels);
        gameBus.addListener(TravelEffects::tick);
        gameBus.addListener(TravelEffects::shake);
        gameBus.addListener(TravelEffects::widen);
        gameBus.addListener(TravelEffects::tint);
        gameBus.addListener(TravelEffects::close);
        gameBus.addListener(TravelEffects::blind);
        gameBus.addListener(EndingScene::paint);
    }

    /** Entre épocas se ve el túnel en lugar de la pantalla de carga. */
    private static void tunnels(RegisterDimensionTransitionScreenEvent event) {
        for (Era to : Era.values()) {
            event.registerConditionalEffect(to.dimension, Level.OVERWORLD, (received, reason) -> new TimeTunnelScreen(received, reason, 0, to.millions));
            event.registerConditionalEffect(Level.OVERWORLD, to.dimension, (received, reason) -> new TimeTunnelScreen(received, reason, to.millions, 0));
            for (Era from : Era.values()) {
                if (from != to) {
                    event.registerConditionalEffect(to.dimension, from.dimension, (received, reason) -> new TimeTunnelScreen(received, reason, to.millions < from.millions ? Ending.of(from).millions() : from.millions, to.millions));
                }
            }
        }
    }

    /** Una vez por tick por cada máquina a la vista. */
    public static void around(Level level, TimeMachineBlockEntity machine, float progress) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        double distance = Math.sqrt(mc.player.distanceToSqr(machine.getBlockPos().getCenter()));
        if (progress > 0.0F) {
            accident = !machine.isShip();
            // El accidente sacude mucho más que un viaje normal.
            // Si se está viendo el final de la época, la niebla violeta espera al último momento.
            float strength = machine.showsEnding() ? (float) Math.pow(progress, 14.0) * 0.8F : machine.isShip() ? progress * 0.55F : progress * progress;
            if (machine.showsEnding() && distance < 60.0) {
                EndingScene.feed(machine.here(), progress, machine.bubble().area());
            }
            wanted = Math.max(wanted, strength * (float) Mth.clamp(1.4 - distance / 28.0, 0.0, 1.0));
        }
        if (machine.isShip() && distance < 56.0) {
            border(level, machine.bubble(), progress);
            if (!machine.isFree() && machine.here() == Era.PANTANO && !machine.isSupplied() && level.random.nextInt(4) == 0) {
                BlockPos core = machine.getBlockPos();
                level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, core.getX() + 0.5, core.getY() + 6.0, core.getZ() + 0.5, 0.0, 0.06, 0.0);
            }
        }
    }

    /** El borde se marca en el piso, con las esquinas más altas. */
    private static void border(Level level, Bubble bubble, float progress) {
        RandomSource random = level.random;
        BlockPos core = bubble.core();
        int points = Math.round((2 + bubble.half() / 3.0F) * (1.0F + progress * 6.0F));
        for (int i = 0; i < points; i++) {
            boolean corner = random.nextInt(5) == 0;
            double along = corner ? bubble.side() * random.nextInt(2) : random.nextDouble() * bubble.side();
            double across = bubble.side() * random.nextInt(2);
            boolean turn = random.nextBoolean();
            double x = core.getX() - bubble.half() + (turn ? along : across);
            double z = core.getZ() - bubble.half() + (turn ? across : along);
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x - 0.01), Mth.floor(z - 0.01));
            double y = (Math.abs(ground - core.getY()) > 4 ? core.getY() : ground) + 0.1 + random.nextDouble() * (corner ? 2.5 : 0.3);
            if (progress > 0.0F && random.nextInt(3) == 0) {
                level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0, 0.1 + progress * 0.25, 0.0);
            } else {
                level.addParticle(AMBER, x, y, z, 0.0, 0.02, 0.0);
            }
        }
    }

    /** Si el viaje que empieza es el primero, el que sale mal. Se pregunta una sola vez. */
    public static boolean takeAccident() {
        boolean answer = accident;
        accident = false;
        return answer;
    }

    /** Al salir del túnel: destello, golpe y un temblor que se va apagando. */
    public static void arrive(boolean crash) {
        flash = oldFlash = 1.0F;
        power = oldPower = crash ? 1.0F : 0.45F;
        Minecraft mc = Minecraft.getInstance();
        mc.getSoundManager().play(SimpleSoundInstance.forUI(crash ? SoundEvents.GENERIC_EXPLODE.value() : SoundEvents.TRIDENT_RETURN, crash ? 0.5F : 0.6F, crash ? 0.8F : 1.0F));
    }

    /** Un destello de esa fuerza, de 0 a 1. */
    static void dazzle(float amount) {
        flash = Math.max(flash, amount);
    }

    private static void tick(ClientTickEvent.Post event) {
        time++;
        EndingScene.tick();
        oldPower = power;
        oldFlash = flash;
        power = wanted > power ? power + (wanted - power) * 0.25F : Math.max(wanted, power * 0.93F - 0.002F);
        flash = Math.max(wanted > 0.9F ? (wanted - 0.9F) * 10.0F : 0.0F, flash * 0.9F - 0.01F);
        wanted = 0.0F;
    }

    private static float power(double partial) {
        return Mth.clamp((float) Mth.lerp(partial, oldPower, power), 0.0F, 1.0F);
    }

    /** Respeta la opción de efectos de distorsión del juego. */
    private static float comfort() {
        return Minecraft.getInstance().options.screenEffectScale().get().floatValue();
    }

    private static void shake(ViewportEvent.ComputeCameraAngles event) {
        float amount = Math.max(power(event.getPartialTick()), EndingScene.shaking() * 0.7F) * comfort();
        if (amount > 0.01F) {
            double t = time + event.getPartialTick();
            float size = amount * amount * 5.0F;
            event.setRoll(event.getRoll() + (float) (Math.sin(t * 1.7) + Math.sin(t * 2.9)) * size * 0.6F);
            event.setPitch(event.getPitch() + (float) Math.sin(t * 2.3 + 1.0) * size * 0.4F);
            event.setYaw(event.getYaw() + (float) Math.sin(t * 1.9 + 2.0) * size * 0.4F);
        }
    }

    private static void widen(ViewportEvent.ComputeFov event) {
        float amount = power(event.getPartialTick()) * comfort();
        event.setFOV(event.getFOV() * (1.0F + amount * amount * 0.3F));
    }

    /** El clima de donde está el jugador, solo si tiene neblina. */
    private static EraWeather.Climate climate(Minecraft mc) {
        Era era = mc.level == null ? null : Era.of(mc.level.dimension());
        EraWeather.Climate climate = era == null ? null : EraWeather.of(era);
        return climate == null || climate.sight() == 0.0F ? null : climate;
    }

    private static void tint(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        EraWeather.Climate climate = climate(mc);
        if (climate != null && event.getCamera().getFluidInCamera() == FogType.NONE) {
            // Neblina de verdad: clara de día, aunque haya tormenta.
            float light = Mth.clamp(Mth.cos(mc.level.getTimeOfDay((float) event.getPartialTick()) * Mth.TWO_PI) * 2.0F + 0.5F, 0.06F, 1.0F)
                    * (1.0F - 0.25F * mc.level.getThunderLevel((float) event.getPartialTick()));
            event.setRed(Mth.lerp(0.65F, event.getRed(), (climate.mist() >> 16 & 255) / 255.0F * light));
            event.setGreen(Mth.lerp(0.65F, event.getGreen(), (climate.mist() >> 8 & 255) / 255.0F * light));
            event.setBlue(Mth.lerp(0.65F, event.getBlue(), (climate.mist() >> 0 & 255) / 255.0F * light));
        }
        float scene = EndingScene.weight((float) event.getPartialTick());
        if (scene > 0.0F && event.getCamera().getFluidInCamera() == FogType.NONE) {
            int color = EndingScene.fogColor();
            event.setRed(Mth.lerp(scene, event.getRed(), (color >> 16 & 255) / 255.0F));
            event.setGreen(Mth.lerp(scene, event.getGreen(), (color >> 8 & 255) / 255.0F));
            event.setBlue(Mth.lerp(scene, event.getBlue(), (color & 255) / 255.0F));
        }
        float amount = power(event.getPartialTick()) * 0.85F;
        event.setRed(Mth.lerp(amount, event.getRed(), 0.62F));
        event.setGreen(Mth.lerp(amount, event.getGreen(), 0.3F));
        event.setBlue(Mth.lerp(amount, event.getBlue(), 0.55F));
    }

    private static void close(ViewportEvent.RenderFog event) {
        float near = event.getNearPlaneDistance();
        float far = event.getFarPlaneDistance();
        Minecraft mc = Minecraft.getInstance();
        EraWeather.Climate climate = climate(mc);
        if (climate != null && event.getType() == FogType.NONE) {
            float partial = (float) event.getPartialTick();
            float sight = EraWeather.sight(climate, mc.level.getGameTime(), partial, mc.level.getRainLevel(partial));
            if (sight < far) {
                near = event.getMode() == FogRenderer.FogMode.FOG_SKY ? 0.0F : sight * 0.08F;
                far = sight;
            }
        }
        float scene = EndingScene.weight((float) event.getPartialTick());
        if (scene > 0.0F && EndingScene.sight() > 0.0F && event.getType() == FogType.NONE && EndingScene.sight() < far) {
            near = Mth.lerp(scene, near, 1.0F);
            far = Mth.lerp(scene, far, EndingScene.sight());
        }
        float amount = power(event.getPartialTick());
        if (amount > 0.05F) {
            near = Mth.lerp(amount, near, 2.0F);
            far = Mth.lerp(amount, far, 26.0F);
        }
        if (far != event.getFarPlaneDistance()) {
            event.setNearPlaneDistance(near);
            event.setFarPlaneDistance(far);
            event.setCanceled(true);
        }
    }

    private static void blind(RenderGuiEvent.Post event) {
        EndingScene.caption(event);
        float amount = Mth.clamp(Mth.lerp(event.getPartialTick().getGameTimeDeltaPartialTick(true), oldFlash, flash), 0.0F, 1.0F);
        if (amount > 0.01F) {
            event.getGuiGraphics().fill(0, 0, event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(), (int) (amount * 255.0F) << 24 | 0xFFF4DC);
        }
    }

    private TravelEffects() {
    }
}
