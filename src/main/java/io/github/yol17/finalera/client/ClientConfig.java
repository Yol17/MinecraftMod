package io.github.yol17.finalera.client;

import java.util.List;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.TranslatableEnum;

/** Opciones de cada jugador, en la lista de mods. */
public final class ClientConfig {
    /** Mods que ya hacen moverse la luz de lo que se lleva en la mano. */
    private static final List<String> OTHERS = List.of("lambdynlights", "sodiumdynamiclights", "ryoamiclights", "dynamiclightsreforged", "dynamiclights");

    public enum MovingLight implements TranslatableEnum {
        AUTO, ON, OFF;

        @Override
        public Component getTranslatedName() {
            return Component.translatable("finalera.configuration.moving_light." + name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.EnumValue<MovingLight> MOVING_LIGHT;
    public static final ModConfigSpec.IntValue OTHERS_DISTANCE;
    public static final ModConfigSpec.BooleanValue QUAKE_SHAKE;
    private static Boolean another;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        MOVING_LIGHT = builder.comment("AUTO: se apaga sola si hay otro mod de luces en movimiento. ON: siempre. OFF: nunca.")
                .translation("finalera.configuration.moving_light").defineEnum("moving_light", MovingLight.AUTO);
        OTHERS_DISTANCE = builder.comment("Hasta cuantos bloques se ve la luz que llevan los demas jugadores. 0 la apaga.")
                .translation("finalera.configuration.others_distance").defineInRange("others_distance", 48, 0, 128);
        QUAKE_SHAKE = builder.comment("Si la camara se sacude en los temblores.")
                .translation("finalera.configuration.quake_shake").define("quake_shake", true);
        SPEC = builder.build();
    }

    public static boolean movingLight() {
        MovingLight mode = MOVING_LIGHT.get();
        return mode == MovingLight.ON || mode == MovingLight.AUTO && !hasAnother();
    }

    private static boolean hasAnother() {
        if (another == null) {
            another = OTHERS.stream().anyMatch(ModList.get()::isLoaded);
        }
        return another;
    }

    private ClientConfig() {
    }
}
