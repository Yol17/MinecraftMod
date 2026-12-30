package io.github.yol17.finalera.client;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.network.ArenaMoodPayload;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModSounds;
import io.github.yol17.finalera.titan.TitanKind;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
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
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/** Lo que se siente cerca del campo de un titán: el aire se oscurece, los animales se callan y se ve humo por arriba de los árboles. */
@EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT)
public final class ArenaMood {
    private static final double FAR = 135.0;
    private static final double FULL = 60.0;
    private static ArenaMoodPayload here;
    private static ClientLevel where;
    private static int left;
    /** De 0 a 1. Cambia de a poco. */
    private static float mood;
    private static float storm;
    private static ClientLevel stormy;
    private static float setRain;
    private static float realRain;
    private static float realThunder;

    private static boolean isLagoon() {
        return here != null && here.titan() == TitanKind.PHOLIDERPETON.ordinal();
    }

    private static boolean isStorm() {
        return here != null && here.titan() == TitanKind.MEGANEURA.ordinal();
    }

    /** Cuánto se siente la tormenta fija del árbol. Empieza mucho antes que el resto: la niebla se abre y se lo ve de lejos. */
    static float storm() {
        return storm;
    }

    /** La lluvia que manda el servidor es la de toda la época; la de acá se suma encima, solo en este cliente. */
    private static void weather(ClientLevel level, double far) {
        float want = isStorm() ? (float) Mth.clamp((250.0 - far) / 90.0, 0.0, 1.0) : 0.0F;
        if (stormy != level) {
            stormy = level;
            storm = 0.0F;
            setRain = -1.0F;
        }
        if (want == 0.0F && storm == 0.0F) {
            return;
        }
        float rain = level.getRainLevel(1.0F);
        float thunder = rain > 0.0F ? level.getThunderLevel(1.0F) / rain : 0.0F;
        // Si cambió desde la última vez, lo cambió el servidor.
        if (Math.abs(rain - setRain) > 0.001F) {
            realRain = rain;
            realThunder = thunder;
        }
        storm = Mth.approach(storm, want, 0.01F);
        setRain = Math.max(realRain, storm);
        level.setRainLevel(setRain);
        // Oscuro, pero no del todo: el árbol se tiene que recortar contra el cielo.
        level.setThunderLevel(Math.max(realThunder, storm * 0.45F));
    }

    /** En la laguna, la niebla cerrada del cañaveral se abre: se la ve entera desde la orilla. */
    static float clearing() {
        return isLagoon() ? mood : 0.0F;
    }

    @EventBusSubscriber(modid = FinalEra.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Setup {
        @SubscribeEvent
        public static void onSetup(FMLClientSetupEvent event) {
            ArenaMoodPayload.listener = payload -> {
                here = payload;
                where = Minecraft.getInstance().level;
                left = 100;
            };
        }

        private Setup() {
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        boolean near = left > 0 && where == mc.level;
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        double far = near ? Math.hypot(eye.x - here.center().getX(), eye.z - here.center().getZ()) : 999.0;
        mood += ((float) Mth.clamp((FAR - far) / (FAR - FULL), 0.0, 1.0) - mood) * 0.03F;
        weather(mc.level, far);
        if (!near) {
            return;
        }
        left--;
        RandomSource random = mc.level.random;
        for (BlockPos smoke : here.smokes()) {
            if (isStorm()) {
                // Las puntas chispean, como antes de que caiga un rayo.
                if (random.nextInt(4) == 0) {
                    mc.level.addAlwaysVisibleParticle(ParticleTypes.ELECTRIC_SPARK, true, smoke.getX() + random.nextDouble(), smoke.getY() + random.nextDouble() * 0.6 - 0.3, smoke.getZ() + random.nextDouble(), (random.nextDouble() - 0.5) * 2.0, random.nextDouble() * 2.0, (random.nextDouble() - 0.5) * 2.0);
                }
                if (random.nextInt(6) == 0) {
                    mc.level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, smoke.getX() + random.nextDouble(), smoke.getY() - 1.0, smoke.getZ() + random.nextDouble(), 0.02, 0.03, 0.0);
                }
                continue;
            }
            if (isLagoon()) {
                // Vapor finito y ancho: se ve de lejos y no tapa la pelea.
                if (random.nextInt(5) == 0) {
                    mc.level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, smoke.getX() + random.nextDouble() * 9.0 - 4.0, smoke.getY() + 5.0 + random.nextDouble() * 8.0, smoke.getZ() + random.nextDouble() * 9.0 - 4.0, 0.0, 0.06, 0.0);
                }
                continue;
            }
            mc.level.addAlwaysVisibleParticle(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, smoke.getX() - 1.0 + random.nextDouble() * 3.0, smoke.getY() + random.nextDouble() * 2.0, smoke.getZ() - 1.0 + random.nextDouble() * 3.0, 0.0, 0.08, 0.0);
        }
        // La turba humea en todo el cráter; de la laguna sale un vapor bajo.
        for (int i = 0; i < 12; i++) {
            int x = Mth.floor(eye.x) + random.nextInt(61) - 30;
            int z = Mth.floor(eye.z) + random.nextInt(61) - 30;
            BlockPos ground = new BlockPos(x, mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
            double out = Math.hypot(x - here.center().getX(), z - here.center().getZ());
            if (isStorm()) {
                // Ceniza que arrastra el viento.
                if (out < 60.0) {
                    mc.level.addParticle(ParticleTypes.WHITE_ASH, true, x + random.nextDouble(), ground.getY() + random.nextDouble() * 6.0, z + random.nextDouble(), 0.0, 0.0, 0.0);
                }
                continue;
            }
            if (isLagoon()) {
                if (i < 4 && out < 26.0) {
                    mc.level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, x + random.nextDouble(), ground.getY() + 0.05, z + random.nextDouble(), 0.0, 0.012, 0.0);
                } else if (out < 13.0) {
                    mc.level.addParticle(ParticleTypes.BUBBLE_POP, true, x + random.nextDouble(), ground.getY() + 0.02, z + random.nextDouble(), 0.0, 0.0, 0.0);
                }
            } else if (out < 48.0 && mc.level.getBlockState(ground.below()).is(ModBlocks.PEAT.get())) {
                mc.level.addParticle(i < 5 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.LARGE_SMOKE, true, x + random.nextDouble(), ground.getY() + 0.05, z + random.nextDouble(), 0.0, i < 5 ? 0.02 : 0.005, 0.0);
            }
        }
        if (mood > 0.3F && random.nextInt(420) == 0) {
            Vec3 way = Vec3.atCenterOf(here.center()).subtract(eye).normalize().scale(12.0);
            mc.level.playLocalSound(eye.x + way.x, eye.y + way.y, eye.z + way.z, ModSounds.CAVERN_RUMBLE.value(), SoundSource.AMBIENT, 0.5F + mood * 0.8F, 0.55F + random.nextFloat() * 0.12F, false);
        }
    }

    /** Se calla el monte: ni animales ni ambiente. */
    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        if (mood < 0.15F || event.getSound() == null || event.getSound().getLocation().equals(ModSounds.CAVERN_RUMBLE.value().getLocation())) {
            return;
        }
        SoundSource source = event.getSound().getSource();
        if ((source == SoundSource.AMBIENT || source == SoundSource.NEUTRAL) && (mood > 0.6F || Math.random() < mood * 1.4)) {
            event.setSound(null);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onColor(ViewportEvent.ComputeFogColor event) {
        if (mood > 0.01F && event.getCamera().getFluidInCamera() == FogType.NONE) {
            float mix = mood * 0.5F;
            event.setRed(Mth.lerp(mix, event.getRed(), isStorm() ? 0.36F : isLagoon() ? 0.24F : 0.26F));
            event.setGreen(Mth.lerp(mix, event.getGreen(), isStorm() ? 0.39F : isLagoon() ? 0.25F : 0.21F));
            event.setBlue(Mth.lerp(mix, event.getBlue(), isStorm() ? 0.47F : isLagoon() ? 0.19F : 0.16F));
        }
    }

    private ArenaMood() {
    }
}
