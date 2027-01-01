package io.github.yol17.finalera.client;

import io.github.yol17.finalera.world.ModBiomes;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import io.github.yol17.finalera.client.screen.DoorScreen;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.client.screen.TimeTunnelScreen;
import io.github.yol17.finalera.world.Ending;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.EraWeather;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FogType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionTransitionScreenEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Lo que se siente cerca de la máquina: temblor, niebla y destello. Todo con lo que ya trae el juego. */
public final class TravelEffects {
    /** De 0 a 1: cuánto se descontrola todo. */
    private static float power;
    /** Cuánto se nota la bruma propia de cada bioma, de 0 a 1. */
    private static float marsh;
    private static float refuge;
    /** En la cordillera y en el mar abierto corre viento, y la neblina no se junta. */
    private static float open;
    private static float oldPower;
    private static float flash;
    private static float oldFlash;
    private static float wanted;
    private static int time;
    private static boolean accident;
    private static int falling;
    private static TimeMachineBlockEntity aboard;
    private static int transit;

    public static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(TravelEffects::tunnels);
        gameBus.addListener(TravelEffects::tick);
        gameBus.addListener(TravelEffects::shake);
        gameBus.addListener(TravelEffects::widen);
        gameBus.addListener(TravelEffects::tint);
        gameBus.addListener(TravelEffects::close);
        gameBus.addListener(TravelEffects::blind);
        gameBus.addListener(EndingScene::paint);
        gameBus.addListener(TravelEffects::aurora);
        gameBus.addListener(TunnelView::paint);
        gameBus.addListener(TunnelView::caption);
    }

    /** Entre épocas se ve el túnel en lugar de la pantalla de carga. */
    private static void tunnels(RegisterDimensionTransitionScreenEvent event) {
        // La puerta del amonite no es un viaje. Directo adentro se cae solo en el accidente y por la grieta de la ruina.
        event.registerConditionalEffect(Interior.LEVEL, Level.OVERWORLD, (received, reason) -> accident ? new TimeTunnelScreen(received, reason, 0, Era.PANTANO.millions)
                : isFalling() ? new io.github.yol17.finalera.client.fall.FallScreen(received, reason) : new DoorScreen(received, reason));
        event.registerIncomingEffect(Interior.LEVEL, DoorScreen::new);
        event.registerOutgoingEffect(Interior.LEVEL, DoorScreen::new);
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
        if (machine.isShip()) {
            aboard = machine;
            if (transit > 0 && machine.transit() == 0) {
                arrive(false);
            }
            if (transit == 0 && machine.transit() > 0) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PORTAL_TRAVEL, 1.1F, 0.35F));
                dazzle(1.0F);
            }
            transit = machine.transit();
        }
        double distance = Math.sqrt(mc.player.distanceToSqr(machine.getBlockPos().getCenter()));
        if (progress > 0.0F) {
            accident = !machine.isShip();
            // El accidente sacude mucho más que un viaje normal.
            // Si se está viendo el final de la época, la niebla violeta espera al último momento.
            float strength = machine.showsEnding() ? (float) Math.pow(progress, 14.0) * 0.8F : machine.isShip() ? progress * 0.55F : progress * progress;
            if (machine.showsEnding()) {
                EndingScene.feed(machine.here(), progress, null);
            }
            // Desde cualquier sala se siente; en la calle, solo cerca.
            wanted = Math.max(wanted, strength * (float) (machine.isShip() ? 1.0 : Mth.clamp(1.4 - distance / 28.0, 0.0, 1.0)));
        }
    }

    /** En la época del polo sur, las noches tienen aurora. */
    private static void aurora(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || era(mc) != Era.POLAR || TunnelView.isOpen()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float night = Mth.clamp(-Mth.cos(mc.level.getTimeOfDay(partial) * Mth.TWO_PI) * 2.5F + 0.4F, 0.0F, 1.0F) * (1.0F - 0.6F * mc.level.getRainLevel(partial));
        if (night <= 0.0F) {
            return;
        }
        float t = mc.level.getGameTime() % 240000L + partial;
        SkyPainter sky = new SkyPainter(event.getModelViewMatrix());
        sky.shine();
        sky.curtain(-90.0F, 75.0F, 22.0F, 62.0F, 0x4CFFA0, 0x8A5CFF, night * 0.75F, t);
        sky.curtain(-110.0F, 60.0F, 34.0F, 80.0F, 0x3CE8C0, 0xE060C0, night * 0.45F, t * 0.8F + 400.0F);
        sky.curtain(70.0F, 65.0F, 26.0F, 58.0F, 0x5CFF8C, 0x6A70FF, night * 0.5F, t * 1.1F + 900.0F);
        sky.done();
    }

    /** La máquina en la que se está, o nulo. */
    static TimeMachineBlockEntity aboard() {
        Minecraft mc = Minecraft.getInstance();
        return aboard != null && mc.level != null && mc.level.dimension() == Interior.LEVEL && !aboard.isRemoved() ? aboard : null;
    }

    /** La época que se tiene alrededor, o del otro lado del vidrio. */
    static Era era(Minecraft mc) {
        TimeMachineBlockEntity machine = aboard();
        return machine != null ? machine.here() : mc.level == null ? null : Era.of(mc.level.dimension());
    }

    /** Si el viaje que empieza es el primero, el que sale mal. Se pregunta una sola vez. */
    public static boolean takeAccident() {
        boolean answer = accident;
        accident = false;
        return answer;
    }

    /** Está por caer por la grieta de la ruina: lo que sigue es la caída y no una puerta. */
    static void fall() {
        falling = time + 60;
    }

    /**
     * Si el viaje que empieza es la caída por la grieta. No se gasta al preguntar: al cambiar de mundo el juego pide la pantalla dos veces, y si la
     * segunda recibiera que no, la puerta taparía la caída apenas empezada. Se vence sola, mucho antes de que se pueda volver a salir.
     */
    private static boolean isFalling() {
        return time < falling;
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
        io.github.yol17.finalera.client.fall.FallArt.rest();
        EndingScene.tick();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.level != null) {
            // De a poco, para que al cruzar de un bioma al otro no salte.
            net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome> biome = mc.level.getBiome(mc.player.blockPosition());
            marsh = Mth.approach(marsh, biome.is(ModBiomes.CALAMITES_MARSH) ? 1.0F : 0.0F, 0.012F);
            open = Mth.approach(open, ModBiomes.isRange(biome) ? 1.0F : biome.is(ModBiomes.PANTHALASSA) || biome.is(ModBiomes.CRINOID_SEA) ? 0.6F : 0.0F, 0.008F);
            refuge = Mth.approach(refuge, biome.is(ModBiomes.LAST_REFUGE) ? 1.0F : 0.0F, 0.012F);
        }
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
        Era era = era(mc);
        EraWeather.Climate climate = era == null ? null : EraWeather.of(era);
        if (climate == null || climate.sight() == 0.0F) {
            return null;
        }
        float storm = ArenaMood.storm();
        if (marsh <= 0.0F && refuge <= 0.0F && open <= 0.0F && storm <= 0.0F) {
            return climate;
        }
        float marsh = TravelEffects.marsh * (1.0F - ArenaMood.clearing());
        if (storm > 0.0F) {
            climate = new EraWeather.Climate(climate.rain(), climate.storm(), Mth.lerp(storm, climate.sight(), 270.0F), Mth.lerp(storm, climate.rainSight(), 250.0F), net.minecraft.util.FastColor.ARGB32.lerp(storm * 0.8F, climate.mist() | 0xFF000000, 0xFF6B7280) & 0xFFFFFF);
        }
        // En el cañaveral no se ve a tres pasos; en el refugio la bruma es verde.
        return new EraWeather.Climate(climate.rain(), climate.storm(), Mth.lerp(marsh, climate.sight(), 58.0F) * (1.0F + open * 1.4F), Mth.lerp(marsh, climate.rainSight(), 40.0F) * (1.0F + open * 1.4F),
                net.minecraft.util.FastColor.ARGB32.lerp(refuge * 0.8F, climate.mist() | 0xFF000000, 0xFFA6BC98) & 0xFFFFFF);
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
        if (TunnelView.isOpen() && event.getCamera().getFluidInCamera() == FogType.NONE) {
            event.setRed(0.05F);
            event.setGreen(0.03F);
            event.setBlue(0.07F);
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
        // La escafandra de nácar deja ver más lejos bajo el agua.
        if (event.getType() == FogType.WATER && mc.player != null && mc.player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.HEAD).is(io.github.yol17.finalera.registry.ModItems.DIVER_HELMET.get())) {
            far = Math.max(far * 1.6F, 72.0F);
        }
        // La vista por la ventana se termina: que se pierda en la bruma y no de golpe.
        if (aboard() != null && event.getType() == FogType.NONE && event.getMode() == FogRenderer.FogMode.FOG_TERRAIN && far > 72.0F) {
            near = Math.min(near, 34.0F);
            far = 72.0F;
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
