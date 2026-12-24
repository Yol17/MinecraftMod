package io.github.yol17.finalera.client;

import net.minecraft.world.phys.Vec3;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.world.Ending;
import io.github.yol17.finalera.world.Era;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** Los últimos momentos de cada época, vistos desde la burbuja. Todo pasa en la pantalla de cada jugador. */
public final class EndingScene {
    /** Cuándo toca tierra el meteorito, de 0 a 1. */
    private static final float IMPACT = 0.6F;
    /** Cuándo llega la onda. */
    private static final float SHOCK = 0.8F;

    /** Cómo se ve el aire: colores del horizonte y del techo, hasta dónde se ve, y en qué momento del día termina. */
    private record Mood(int horizon, int top, float sight, int hour, float shake) {
    }

    private static Era era;
    private static float progress;
    private static float before;
    private static float bearing;
    private static long firstHour;
    private static int unfed;
    private static int time;
    private static AABB safe;

    private static Mood mood(Era era) {
        return switch (era) {
            case PANTANO -> new Mood(0xD9853C, 0x6A4634, 70.0F, 12600, 0.1F);
            case QUEMADO -> new Mood(0xB43212, 0x33100C, 60.0F, 16000, 0.45F);
            case CENIZA -> new Mood(0x77706A, 0x2B2A2E, 34.0F, 8000, 0.4F);
            case SALINA -> new Mood(0xC46A34, 0x2A2C3C, 90.0F, 13800, 0.55F);
            case POLAR -> new Mood(0xDDE4E2, 0x9FB0B8, 26.0F, 5000, 0.35F);
            case SABANA -> new Mood(0xD5E2EA, 0x8FA6BC, 44.0F, 10500, 0.05F);
            case LLANURA -> new Mood(0xF6CFDC, 0x86B8EC, 0.0F, 1200, 0.0F);
            case BOSQUE -> new Mood(0xD9A45C, 0xB98A52, 30.0F, 9000, 0.12F);
            case DESIERTO -> new Mood(0x4C8493, 0x35607C, 40.0F, 7000, 0.25F);
            case COSTA -> new Mood(0xE0521C, 0x2A0E10, 55.0F, 13300, 0.0F);
        };
    }

    /** La máquina de esta época está juntando fuerza. Hay que avisar en cada tick. */
    public static void feed(Era now, float amount, AABB bubble) {
        Minecraft mc = Minecraft.getInstance();
        if (era != now) {
            era = now;
            before = progress = 0.0F;
            bearing = facing(mc);
            firstHour = mc.level == null ? 0L : mc.level.getDayTime();
        }
        // Al salir se ubica adelante; después se queda quieto.
        if (amount < 0.14F && mc.player != null) {
            bearing = facing(mc);
        }
        safe = bubble;
        unfed = 0;
        before = progress;
        progress = amount;
    }

    /** Desde la máquina todo pasa delante de los ventanales, que miran al este. */
    private static float facing(Minecraft mc) {
        return TravelEffects.aboard() != null ? -90.0F : mc.player == null ? 0.0F : mc.player.getYRot();
    }

    public static boolean isPlaying() {
        return era != null;
    }

    static float shaking() {
        if (era == null) {
            return 0.0F;
        }
        if (era == Era.COSTA) {
            float hit = progress > IMPACT ? 0.35F * (1.0F - (progress - IMPACT) / 0.2F) : 0.0F;
            return Math.max(Math.max(hit, 0.0F), progress > SHOCK ? 1.0F - (progress - SHOCK) * 1.5F : 0.0F);
        }
        return mood(era).shake * ramp(0.3F, 0.7F, progress);
    }

    private static float ramp(float from, float to, float value) {
        return (float) Mth.smoothstep(Mth.clamp((value - from) / (to - from), 0.0F, 1.0F));
    }

    /** Cuánto pesa el aire de la escena sobre el de siempre. */
    static float weight(float partial) {
        if (era == null) {
            return 0.0F;
        }
        float now = Mth.lerp(partial, before, progress);
        return era == Era.COSTA ? ramp(SHOCK - 0.02F, SHOCK + 0.06F, now) : ramp(0.25F, 0.65F, now);
    }

    static int fogColor() {
        return mood(era).horizon;
    }

    /** Cero si no cierra la vista. */
    static float sight() {
        return mood(era).sight;
    }

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        time++;
        if (era == null) {
            return;
        }
        if (++unfed > 5 || mc.level == null || mc.player == null) {
            era = null;
            return;
        }
        // Los días pasan volando hasta la hora de la escena. El servidor sigue con la suya.
        float spin = ramp(0.0F, 0.42F, progress);
        int days = mc.options.screenEffectScale().get() < 0.3 ? 0 : 3;
        long last = (firstHour / 24000L + 1L + days) * 24000L + mood(era).hour;
        mc.level.setDayTime(firstHour + (long) ((last - firstHour) * (double) spin));
        particles(mc);
        sounds(mc);
    }

    private static boolean passes(float moment) {
        return before < moment && progress >= moment;
    }

    private static void play(Minecraft mc, SoundEvent sound, float pitch, float volume) {
        mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    private static void sounds(Minecraft mc) {
        RandomSource random = mc.level.random;
        boolean late = progress > 0.4F;
        switch (era) {
            case PANTANO -> {
                if (late && random.nextInt(7) == 0) {
                    play(mc, SoundEvents.FIRE_AMBIENT, 0.8F + random.nextFloat() * 0.4F, 0.7F);
                }
            }
            case QUEMADO, SALINA -> {
                if (late && random.nextInt(14) == 0) {
                    play(mc, random.nextBoolean() ? SoundEvents.LAVA_AMBIENT : SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5F, 0.7F);
                }
                if (passes(0.4F) || passes(0.75F)) {
                    play(mc, SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 0.8F);
                }
            }
            case CENIZA -> {
                if (passes(0.36F)) {
                    play(mc, SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 1.0F);
                }
                if (late && random.nextInt(18) == 0) {
                    play(mc, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6F, 0.6F);
                    mc.level.setSkyFlashTime(2);
                }
            }
            case POLAR -> {
                if (late && random.nextInt(12) == 0) {
                    play(mc, random.nextInt(3) == 0 ? SoundEvents.GENERIC_EXPLODE.value() : SoundEvents.FIRE_EXTINGUISH, 0.5F, 0.4F);
                }
            }
            case LLANURA -> {
                if (late && random.nextInt(9) == 0) {
                    play(mc, SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F + random.nextFloat() * 0.5F, 0.6F);
                }
            }
            case SABANA, BOSQUE -> {
                if (passes(0.3F) || passes(0.65F)) {
                    play(mc, SoundEvents.ELYTRA_FLYING, 0.6F, 0.35F);
                }
            }
            case DESIERTO -> {
                if (passes(0.35F) || passes(0.7F)) {
                    play(mc, SoundEvents.ELYTRA_FLYING, 0.5F, 0.3F);
                }
                if (late && random.nextInt(8) == 0) {
                    play(mc, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.5F, 0.4F);
                }
            }
            case COSTA -> {
                if (passes(0.32F)) {
                    play(mc, SoundEvents.ELYTRA_FLYING, 0.5F, 0.3F);
                }
                // Primero se ve, bastante después se escucha.
                if (passes(IMPACT)) {
                    TravelEffects.dazzle(1.0F);
                }
                if (passes(SHOCK)) {
                    TravelEffects.dazzle(0.35F);
                    play(mc, SoundEvents.GENERIC_EXPLODE.value(), 0.5F, 1.0F);
                    play(mc, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.5F, 1.0F);
                }
                if (progress > SHOCK && random.nextInt(5) == 0) {
                    play(mc, SoundEvents.GENERIC_EXPLODE.value(), 0.6F + random.nextFloat() * 0.4F, 0.3F);
                }
            }
        }
    }

    private static void particles(Minecraft mc) {
        float strength = weight(1.0F);
        int many = (int) (strength * 26.0F);
        for (int i = 0; i < many; i++) {
            boolean first = i % 3 == 0;
            switch (era) {
                case PANTANO -> {
                    fall(mc, first ? dust(ModBlocks.LEPIDODENDRON_LEAVES.get()) : ParticleTypes.ASH, 0.0);
                    if (i % 6 == 0) {
                        rise(mc, first ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE, 0.04);
                    }
                }
                case QUEMADO -> {
                    fall(mc, first ? dust(ModBlocks.ASH.get()) : ParticleTypes.ASH, 0.0);
                    if (i % 8 == 0) {
                        rise(mc, ParticleTypes.LAVA, 0.0);
                    }
                }
                case CENIZA -> fall(mc, first ? ParticleTypes.WHITE_ASH : dust(ModBlocks.ASH.get()), 0.0);
                case SALINA -> {
                    fall(mc, ParticleTypes.ASH, 0.0);
                    if (i % 5 == 0) {
                        rise(mc, first ? ParticleTypes.LAVA : ParticleTypes.LARGE_SMOKE, 0.08);
                    }
                }
                case POLAR -> {
                    if (i % 3 == 0) {
                        rise(mc, i % 2 == 0 ? ParticleTypes.CLOUD : ParticleTypes.CAMPFIRE_COSY_SMOKE, 0.12);
                    }
                }
                case SABANA -> fall(mc, ParticleTypes.SNOWFLAKE, 0.08);
                case LLANURA -> {
                    if (i % 2 == 0) {
                        fall(mc, ParticleTypes.CHERRY_LEAVES, 0.0);
                    }
                    if (i % 7 == 0) {
                        rise(mc, ParticleTypes.HAPPY_VILLAGER, 0.02);
                    }
                }
                case BOSQUE -> blow(mc, dust(first ? Blocks.RED_SAND : Blocks.SAND));
                case DESIERTO -> {
                    fall(mc, ParticleTypes.FALLING_WATER, 0.0);
                    fall(mc, ParticleTypes.RAIN, 0.0);
                    if (first) {
                        rise(mc, ParticleTypes.SPLASH, 0.1);
                    }
                }
                case COSTA -> {
                    fall(mc, first ? ParticleTypes.LAVA : ParticleTypes.ASH, 0.0);
                    if (i % 4 == 0) {
                        blow(mc, first ? ParticleTypes.FLAME : ParticleTypes.LARGE_SMOKE);
                    }
                }
            }
        }
    }

    /** Dónde cae la ceniza: alrededor del que mira o, desde adentro de la máquina, del otro lado del vidrio. */
    private static Vec3 focus(Minecraft mc) {
        TimeMachineBlockEntity machine = TravelEffects.aboard();
        return machine == null ? mc.player.position() : Vec3.atBottomCenterOf(machine.getBlockPos().offset(Interior.FRONT + 17, 0, 0));
    }

    private static ParticleOptions dust(Block block) {
        return new BlockParticleOption(ParticleTypes.FALLING_DUST, block.defaultBlockState());
    }

    private static void fall(Minecraft mc, ParticleOptions kind, double drift) {
        RandomSource random = mc.level.random;
        mc.level.addParticle(kind, focus(mc).x + (random.nextDouble() - 0.5) * 30.0, focus(mc).y + 2.0 + random.nextDouble() * 9.0,
                focus(mc).z + (random.nextDouble() - 0.5) * 30.0, drift, -0.05, drift * 0.5);
    }

    private static void rise(Minecraft mc, ParticleOptions kind, double speed) {
        RandomSource random = mc.level.random;
        int x = Mth.floor(focus(mc).x + (random.nextDouble() - 0.5) * 34.0);
        int z = Mth.floor(focus(mc).z + (random.nextDouble() - 0.5) * 34.0);
        BlockPos ground = new BlockPos(x, mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        mc.level.addParticle(kind, ground.getX() + random.nextDouble(), ground.getY() + 0.1, ground.getZ() + random.nextDouble(), 0.0, speed, 0.0);
    }

    /** Viene desde donde está la escena y pasa de largo. */
    private static void blow(Minecraft mc, ParticleOptions kind) {
        RandomSource random = mc.level.random;
        double x = -Math.sin(Math.toRadians(bearing));
        double z = Math.cos(Math.toRadians(bearing));
        double ahead = 4.0 + random.nextDouble() * 12.0;
        double across = (random.nextDouble() - 0.5) * 26.0;
        mc.level.addParticle(kind, focus(mc).x + x * ahead - z * across, focus(mc).y + random.nextDouble() * 6.0, focus(mc).z + z * ahead + x * across,
                -x * 0.6, 0.02, -z * 0.6);
    }

    static void paint(RenderLevelStageEvent event) {
        if (era == null || event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float now = Mth.lerp(partial, before, progress);
        float t = time + partial;
        float air = weight(partial);
        Mood mood = mood(era);
        SkyPainter sky = new SkyPainter(event.getModelViewMatrix());
        if (era == Era.COSTA) {
            meteor(sky, now, t);
        } else {
            sky.dome(mood.horizon, mood.top, air * (era == Era.LLANURA ? 0.75F : 0.94F));
        }
        switch (era) {
            case PANTANO -> {
                // Incendios en todo el horizonte.
                sky.shine();
                sky.wall(bearing, 180.0F, 9.0F * air, 0xFF8A2A, 0xFFB040, air * 0.8F, 0.75F, t * 2.0F);
                for (int i = 0; i < 9; i++) {
                    sky.glow(bearing + i * 40.0F, 3.0F, 13.0F + 2.0F * Mth.sin(t * 0.2F + i), 0xFF6A1C, air * 0.5F);
                }
            }
            case QUEMADO -> {
                lava(sky, t, air, 14, 26.0F);
                sky.cover();
                for (int i = 0; i < 6; i++) {
                    plume(sky, bearing + i * 60.0F - 20.0F, 26.0F * air, 0x1E1412, air * 0.75F, t + i * 40.0F);
                }
            }
            case CENIZA -> volcano(sky, now, t);
            case SALINA -> {
                // La tierra se abre de punta a punta.
                lava(sky, t, air, 30, 16.0F);
                sky.wall(bearing, 180.0F, 5.0F * air, 0xFFB84A, 0xFF7A20, air, 0.4F, t);
            }
            case POLAR -> {
                sky.shine();
                sky.wall(bearing, 70.0F, 7.0F * air, 0xFF7A30, 0xFF5A20, air * 0.5F, 0.7F, t);
                sky.cover();
                for (int i = 0; i < 10; i++) {
                    plume(sky, bearing + i * 36.0F, (18.0F + i % 3 * 8.0F) * air, 0xF2F6F5, air * 0.6F, t * 2.0F + i * 25.0F);
                }
            }
            case BOSQUE -> {
                float close = ramp(0.35F, 0.95F, now);
                sky.wall(bearing, 180.0F, 10.0F + 22.0F * close, 0xB57F3E, 0xD9A860, air, 0.18F, t);
                sky.wall(bearing, 110.0F, 14.0F + 46.0F * close, 0x9C6A34, 0xCF9A55, air, 0.22F, t * 1.4F);
            }
            case DESIERTO -> {
                float close = ramp(0.35F, 0.95F, now);
                sky.wall(bearing, 180.0F, 4.0F + 16.0F * close, 0x1F5566, 0x4E93A2, air, 0.12F, t);
                sky.wall(bearing, 100.0F, 6.0F + 34.0F * close, 0x17495C, 0x7FC0C8, air, 0.16F, t * 1.5F);
            }
            default -> {
            }
        }
        sky.done();
    }

    /** Chorros de lava a lo largo del horizonte. */
    private static void lava(SkyPainter sky, float t, float air, int jets, float height) {
        sky.shine();
        for (int i = 0; i < jets; i++) {
            float side = bearing + i * 360.0F / jets + Mth.sin(i * 7.1F) * 6.0F;
            float jet = height * air * (0.45F + 0.3F * Mth.sin(i * 3.7F) + 0.25F * Mth.sin(t * 0.35F + i * 2.1F));
            sky.trail(side, -6.0F, side + Mth.sin(t * 0.1F + i) * 2.0F, jet, 2.6F, 0xFFD060, 0xFF4A10, air);
            sky.trail(side, -6.0F, side + 3.0F, jet * 0.6F, 1.8F, 0xFFA030, 0xFF3A10, air);
            sky.glow(side, -1.0F, 10.0F, 0xFF5A18, air * 0.55F);
        }
    }

    /** Una columna de humo que se ensancha arriba. */
    private static void plume(SkyPainter sky, float side, float height, int color, float strength, float t) {
        for (int i = 0; i < 12; i++) {
            float part = i / 11.0F;
            float sway = Mth.sin(t * 0.03F + part * 5.0F) * 2.5F * part;
            sky.disc(side + sway, -4.0F + (height + 4.0F) * part, 3.0F + 6.0F * part * part, SkyPainter.mix(color, 0x6A5A50, 0.18F * Mth.sin(i * 2.3F + t * 0.05F)), strength, 0.45F);
        }
    }

    private static void volcano(SkyPainter sky, float now, float t) {
        float grow = ramp(0.34F, 0.8F, now);
        if (grow <= 0.0F) {
            return;
        }
        // Primero el humo de atrás, después la montaña adelante.
        for (int i = 0; i < 26; i++) {
            float angle = i * 2.4F;
            float reach = (6.0F + i * 2.1F) * grow;
            sky.disc(bearing + Mth.cos(angle) * reach * 1.7F, 40.0F + Mth.sin(angle) * reach * 0.35F, 15.0F * grow + 2.0F, i % 3 == 0 ? 0x1E1B1D : 0x322D2F, 0.9F * grow, 0.4F);
        }
        for (int i = 0; i < 16; i++) {
            float part = i / 15.0F;
            sky.disc(bearing + Mth.sin(t * 0.02F + i) * 2.0F * part, 9.0F + 32.0F * part * grow, 4.0F + 9.0F * part * grow, i % 2 == 0 ? 0x241F21 : 0x3A3335, 0.95F, 0.55F);
        }
        sky.mountain(bearing, 38.0F, 13.0F, 0x1C181A, 0x77706A);
        sky.shine();
        sky.glow(bearing, 10.0F, 17.0F, 0xFF6A20, grow * (0.75F + 0.2F * Mth.sin(t * 0.3F)));
        for (int i = 0; i < 9; i++) {
            float spread = (i - 4) * 3.2F;
            sky.trail(bearing + spread * 0.2F, 9.0F, bearing + spread, 9.0F + (15.0F - Math.abs(spread) * 0.7F) * (0.7F + 0.3F * Mth.sin(t * 0.4F + i)), 1.0F, 0xFFD070, 0xFF4A10, grow);
        }
        if (Mth.sin(t * 1.3F) * Mth.sin(t * 0.37F) > 0.86F) {
            sky.shine();
            sky.trail(bearing + 5.0F, 26.0F, bearing - 4.0F, 46.0F, 0.7F, 0xE8E0FF, 0xC8B8FF, 1.0F);
        }
    }

    private static void meteor(SkyPainter sky, float now, float t) {
        float fall = Mth.clamp((now - 0.16F) / (IMPACT - 0.16F), 0.0F, 1.0F);
        float side = bearing + 24.0F - 24.0F * fall;
        if (now < IMPACT) {
            // Al principio es una estrella más; al final, más brillante que el sol.
            float close = fall * fall * fall;
            float height = 52.0F - 53.0F * (float) Math.pow(fall, 1.7);
            float size = 0.5F + 5.5F * close;
            sky.dome(SkyPainter.mix(0x3A3450, 0xFFB070, close), SkyPainter.mix(0x141226, 0x6A4A58, close), 0.25F + 0.45F * close);
            sky.shine();
            sky.glow(side, height, 14.0F + 46.0F * close, 0xFF9040, 0.25F + 0.55F * close);
            for (int i = -2; i <= 2; i++) {
                sky.trail(side, height, side + (14.0F + 20.0F * fall) + i * 2.0F, height + (12.0F + 26.0F * fall) + Mth.sin(t * 0.6F + i) * 1.5F, size * (1.5F - Math.abs(i) * 0.3F), 0xFFE0A0, 0xFF5018,
                        0.35F + 0.55F * fall);
            }
            sky.disc(side, height, size * 2.2F, 0xFFD890, 0.9F, 0.35F);
            sky.disc(side, height, size * 1.1F, 0xFFFFF0, 1.0F, 0.6F);
            return;
        }
        float after = (now - IMPACT) / (1.0F - IMPACT);
        float dark = ramp(0.1F, 0.6F, after);
        sky.dome(SkyPainter.mix(0xD88A4C, 0xE0521C, dark), SkyPainter.mix(0x5A3238, 0x2A0E10, dark), 0.97F);
        // La bola de fuego y el anillo de escombros que levanta.
        float grow = (float) Math.sqrt(Math.min(1.0F, after * 1.5F));
        sky.shine();
        sky.glow(bearing, 0.0F, 30.0F + 45.0F * grow, 0xFF7A28, 0.9F - 0.3F * after);
        sky.cover();
        for (int i = 0; i < 9; i++) {
            float lean = (i - 4) * 5.0F * grow;
            sky.disc(bearing + lean, 4.0F + (30.0F - Math.abs(i - 4) * 3.0F) * grow, 6.0F + 9.0F * grow, i % 2 == 0 ? 0x3A1610 : 0x5C2414, 0.9F * grow, 0.45F);
        }
        sky.disc(bearing, -3.0F, 9.0F + 19.0F * grow, 0xFF8A20, 1.0F, 0.6F);
        sky.disc(bearing, -4.0F, 7.0F + 14.0F * grow, 0xFFD060, 1.0F, 0.55F);
        sky.disc(bearing, -5.0F, 5.0F + 9.0F * grow, 0xFFFFF0, 1.0F - 0.3F * after, 0.5F);
        // La onda que viene por el suelo.
        float wave = Mth.clamp(after / ((SHOCK - IMPACT) / (1.0F - IMPACT)), 0.0F, 1.0F);
        sky.wall(bearing, 40.0F + 140.0F * wave, 3.0F + 20.0F * wave * wave, 0xB0522A, 0x7A301C, 0.9F * wave, 0.2F, t * 3.0F);
        // Los pedazos vuelven a caer por todo el cielo.
        sky.shine();
        for (int i = 0; i < 34; i++) {
            float life = Mth.frac(i * 0.381F + t * 0.012F * (1.0F + i % 4 * 0.25F));
            float rain = ramp(0.25F, 0.7F, after);
            float at = bearing + (i * 137.5F) % 360.0F - 180.0F;
            float height = 68.0F - 72.0F * life;
            sky.trail(at, height, at + 5.0F, height + 11.0F, 0.55F + i % 3 * 0.2F, 0xFFE8B0, 0xFF5A18, rain * (1.0F - life * 0.3F));
        }
    }

    static void caption(RenderGuiEvent.Post event) {
        if (era == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics graphics = event.getGuiGraphics();
        int width = graphics.guiWidth();
        float now = progress;
        float in = ramp(0.04F, 0.12F, now);
        Ending ending = Ending.of(era);
        // El del meteorito se cuenta después de verlo caer.
        boolean told = now > (era == Era.COSTA ? 0.72F : 0.4F);
        List<FormattedCharSequence> lines = mc.font.split(ending.text(), Math.min(330, width - 40));
        int bar = Math.round((told ? 27.0F + lines.size() * 11.0F : 38.0F) * in);
        graphics.fill(0, 0, width, bar, 0xB0000000);
        if (in < 0.5F) {
            return;
        }
        // Los años corren durante la primera mitad; después se queda en el momento.
        int years = Math.round(Mth.lerp(ramp(0.05F, 0.45F, now), era.millions, ending.millions()));
        graphics.drawCenteredString(mc.font, Component.translatable("ending.finalera.years", years), width / 2, 9, 0xFFFFE2A0);
        boolean outside = safe != null && !safe.contains(mc.player.position());
        if (outside) {
            graphics.drawCenteredString(mc.font, Component.translatable("ending.finalera.outside"), width / 2, 22, time / 5 % 2 == 0 ? 0xFFFF6A50 : 0xFFFFC0A0);
        } else if (told) {
            int y = 22;
            for (FormattedCharSequence line : lines) {
                graphics.drawCenteredString(mc.font, line, width / 2, y, 0xFFF4EBDD);
                y += 11;
            }
        } else if (now < 0.3F) {
            graphics.drawCenteredString(mc.font, Component.translatable("ending.finalera.look"), width / 2, 22, 0xFFC8BCA8);
        }
    }

    private EndingScene() {
    }
}
