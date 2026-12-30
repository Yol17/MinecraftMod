package io.github.yol17.finalera.titan;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Vida, daño y tiempos de los titanes, todo junto: config/finalera-titanes.toml. Los tiempos van en ticks (20 = 1 segundo). */
public final class TitanConfig {
    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.DoubleValue EXTRA_HEALTH;
    public static final ModConfigSpec.IntValue PATIENCE;
    public static final ModConfigSpec.IntValue WAKE_DISTANCE;
    public static final ModConfigSpec.BooleanValue NEEDS_RIFTS;

    public static final ModConfigSpec.DoubleValue HEALTH;
    public static final ModConfigSpec.DoubleValue DAMAGE;
    public static final ModConfigSpec.DoubleValue ROLL_DAMAGE;
    public static final ModConfigSpec.DoubleValue FIRE_DAMAGE;
    public static final ModConfigSpec.IntValue SECOND_PHASE;
    public static final ModConfigSpec.IntValue GAS_CRUSTS;
    public static final ModConfigSpec.IntValue CHARGE_WARNING;
    public static final ModConfigSpec.DoubleValue CHARGE_SPEED;
    public static final ModConfigSpec.IntValue STUN;
    public static final ModConfigSpec.DoubleValue TUNNEL_SPEED;
    public static final ModConfigSpec.IntValue ERUPT_WARNING;
    public static final ModConfigSpec.IntValue CURL_WARNING;
    public static final ModConfigSpec.DoubleValue ROLL_SPEED;
    public static final ModConfigSpec.IntValue ROLL_TIME;
    public static final ModConfigSpec.IntValue DIZZY;
    public static final ModConfigSpec.IntValue DIZZY_CRASH;
    public static final ModConfigSpec.IntValue FIRE_TIME;

    static {
        ModConfigSpec.Builder all = new ModConfigSpec.Builder();
        all.comment("Lo que vale para los tres").push("comun");
        EXTRA_HEALTH = number(all, "vida_por_jugador", "Cuanta vida suma cada jugador despues del primero: 0.6 es un 60% mas", 0.6, 0.0, 5.0);
        PATIENCE = number(all, "espera_sin_nadie", "Cuanto espera sin nadie en la arena antes de volver a su lugar y curarse", 80, 20, 1200);
        WAKE_DISTANCE = number(all, "se_despierta_a", "A cuantos bloques se despierta", 15, 4, 48);
        NEEDS_RIFTS = all.comment("Si para pasar al Triasico hacen falta las tres grietas del Carbonifero").translation(key("pide_grietas")).define("pide_grietas", false);
        all.pop();

        all.comment("Arthropleura, crater de turba").push("arthropleura");
        HEALTH = number(all, "vida", "Vida para un jugador. La mitad son las costras; la otra mitad, los golpes de la fase 3", 240.0, 20.0, 5000.0);
        DAMAGE = number(all, "golpe", "Dano de la embestida y de cuando sale de abajo", 6.2, 0.0, 100.0);
        ROLL_DAMAGE = number(all, "golpe_rodando", "Dano de la rueda", 6.2, 0.0, 100.0);
        FIRE_DAMAGE = number(all, "fuego", "Dano de pisar sus brasas o su fuego", 1.0, 0.0, 20.0);
        SECOND_PHASE = number(all, "costras_fase_2", "Con cuantas costras empieza a enterrarse. Tiene 12", 8, 1, 11);
        GAS_CRUSTS = number(all, "costras_por_gas", "Cuantas costras le saca un frasco de gas", 2, 1, 12);
        CHARGE_WARNING = number(all, "aviso_embestida", "Cuanto avisa antes de embestir", 30, 10, 100);
        CHARGE_SPEED = number(all, "velocidad_embestida", "Bloques por tick", 0.85, 0.2, 2.0);
        STUN = number(all, "aturdido", "Cuanto queda aturdido al chocar", 60, 10, 400);
        TUNNEL_SPEED = number(all, "velocidad_enterrado", "Bloques por tick. El jugador corre a 0.28", 0.4, 0.1, 1.5);
        ERUPT_WARNING = number(all, "aviso_salida", "Cuanto avisa antes de salir de abajo", 30, 10, 100);
        CURL_WARNING = number(all, "aviso_rueda", "Cuanto tarda en enroscarse", 36, 10, 100);
        ROLL_SPEED = number(all, "velocidad_rueda", "Bloques por tick", 0.6, 0.1, 1.5);
        ROLL_TIME = number(all, "tiempo_rueda", "Cuanto rueda", 120, 20, 600);
        DIZZY = number(all, "mareado", "Cuanto queda con la panza al aire despues de rodar", 110, 20, 600);
        DIZZY_CRASH = number(all, "mareado_por_tronco", "Lo mismo, si choco contra un tronco", 170, 20, 600);
        FIRE_TIME = number(all, "dura_el_fuego", "Cuanto tarda en apagarse lo que deja prendido", 150, 20, 1200);
        all.pop();
        SPEC = all.build();
    }

    private static String key(String name) {
        return "finalera.configuration." + name;
    }

    private static ModConfigSpec.DoubleValue number(ModConfigSpec.Builder all, String name, String text, double value, double low, double high) {
        return all.comment(text).translation(key(name)).defineInRange(name, value, low, high);
    }

    private static ModConfigSpec.IntValue number(ModConfigSpec.Builder all, String name, String text, int value, int low, int high) {
        return all.comment(text).translation(key(name)).defineInRange(name, value, low, high);
    }

    private TitanConfig() {
    }
}
