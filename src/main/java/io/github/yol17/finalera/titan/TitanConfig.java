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

    public static final ModConfigSpec.DoubleValue MUD_HEALTH;
    public static final ModConfigSpec.DoubleValue MUD_DAMAGE;
    public static final ModConfigSpec.DoubleValue MUD_DRAG_DAMAGE;
    public static final ModConfigSpec.IntValue MUD_STRUGGLE;
    public static final ModConfigSpec.IntValue MUD_WARNING;
    public static final ModConfigSpec.IntValue MUD_REST;
    public static final ModConfigSpec.DoubleValue MUD_SWIM;
    public static final ModConfigSpec.DoubleValue MUD_CRAWL;
    public static final ModConfigSpec.IntValue MUD_ASHORE;
    public static final ModConfigSpec.IntValue MUD_FULL;
    public static final ModConfigSpec.DoubleValue MUD_SUSPICION;
    public static final ModConfigSpec.DoubleValue MUD_GAS_REACH;
    public static final ModConfigSpec.IntValue MUD_BEACHED;
    public static final ModConfigSpec.DoubleValue MUD_RISE;

    public static final ModConfigSpec.DoubleValue SKY_HEALTH;
    public static final ModConfigSpec.DoubleValue SKY_DAMAGE;
    public static final ModConfigSpec.DoubleValue SKY_WIND;
    public static final ModConfigSpec.DoubleValue SKY_SPEED;
    public static final ModConfigSpec.DoubleValue SKY_DASH;
    public static final ModConfigSpec.IntValue SKY_CIRCLE;
    public static final ModConfigSpec.IntValue SKY_WARNING;
    public static final ModConfigSpec.IntValue SKY_REST;
    public static final ModConfigSpec.IntValue SKY_STORM;
    public static final ModConfigSpec.DoubleValue SKY_BOLT;
    public static final ModConfigSpec.DoubleValue SKY_BOLT_REACH;
    public static final ModConfigSpec.DoubleValue SKY_LURE;
    public static final ModConfigSpec.IntValue SKY_STUN;
    public static final ModConfigSpec.IntValue SKY_CALM;
    public static final ModConfigSpec.DoubleValue SKY_FALL;

    static {
        ModConfigSpec.Builder all = new ModConfigSpec.Builder();
        all.comment("Lo que vale para los tres").push("comun");
        EXTRA_HEALTH = number(all, "vida_por_jugador", "Cuanta vida suma cada jugador despues del primero: 0.6 es un 60% mas", 0.6, 0.0, 5.0);
        PATIENCE = number(all, "espera_sin_nadie", "Cuanto espera sin nadie en la arena antes de volver a su lugar y curarse", 80, 20, 1200);
        WAKE_DISTANCE = number(all, "se_despierta_a", "A cuantos bloques se despierta", 15, 4, 48);
        NEEDS_RIFTS = all.comment("Si para pasar al Triasico hacen falta las tres grietas del Carbonifero").translation(key("pide_las_tres_grietas")).define("pide_las_tres_grietas", true);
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
        all.comment("Pholiderpeton, laguna de barro").push("pholiderpeton");
        MUD_HEALTH = number(all, "vida", "Vida para un jugador", 330.0, 20.0, 5000.0);
        MUD_DAMAGE = number(all, "golpe", "Dano de los mordiscos y el coletazo", 6.2, 0.0, 100.0);
        MUD_DRAG_DAMAGE = number(all, "golpe_en_el_fondo", "Dano cada segundo y medio mientras te tiene agarrado", 3.0, 0.0, 100.0);
        MUD_STRUGGLE = number(all, "golpes_para_soltarse", "Cuantos golpes hay que darle para que te suelte", 3, 1, 20);
        MUD_WARNING = number(all, "aviso_mordisco", "Cuanto burbujea antes de morder", 30, 10, 100);
        MUD_REST = number(all, "descanso_mordisco", "Cuanto espera entre mordisco y mordisco", 60, 0, 400);
        MUD_SWIM = number(all, "velocidad_en_el_barro", "Bloques por tick", 0.17, 0.02, 1.0);
        MUD_CRAWL = number(all, "velocidad_en_tierra", "Bloques por tick", 0.09, 0.02, 1.0);
        MUD_ASHORE = number(all, "tiempo_en_tierra", "Cuanto se queda en tierra despues de comer", 200, 20, 1200);
        MUD_FULL = number(all, "sin_hambre", "Cuanto tarda en volver a tener hambre", 160, 0, 2400);
        MUD_SUSPICION = number(all, "desconfia_a", "Desde la fase 2, a cuantos bloques de la carne no tiene que haber nadie", 9.0, 0.0, 32.0);
        MUD_GAS_REACH = number(all, "alcance_del_gas", "A cuantos bloques lo alcanza un frasco que revienta en el barro", 5.0, 1.0, 20.0);
        MUD_BEACHED = number(all, "panza_arriba", "Cuanto queda panza arriba en la orilla", 130, 20, 600);
        MUD_RISE = number(all, "crece_por_tick", "Cuanto crece la laguna, en bloques por tick", 0.04, 0.005, 1.0);
        all.pop();
        all.comment("Meganeura, arbol de los rayos").push("meganeura");
        SKY_HEALTH = number(all, "vida", "Vida para un jugador", 300.0, 20.0, 5000.0);
        SKY_DAMAGE = number(all, "golpe", "Dano de chocarla cuando pasa", 6.2, 0.0, 100.0);
        SKY_WIND = number(all, "viento", "Fuerza del viento", 0.8, 0.0, 5.0);
        SKY_SPEED = number(all, "velocidad_volando", "Bloques por tick", 0.6, 0.1, 2.0);
        SKY_DASH = number(all, "velocidad_pasada", "Bloques por tick", 1.1, 0.2, 3.0);
        SKY_CIRCLE = number(all, "vueltas", "Cuanto da vueltas entre pasada y pasada", 80, 10, 1200);
        SKY_WARNING = number(all, "aviso_pasada", "Cuanto avisa antes de tirarse", 32, 10, 200);
        SKY_REST = number(all, "descanso_posada", "Cuanto se queda posada", 220, 40, 1200);
        SKY_STORM = number(all, "aviso_rayo", "Cuanto se enciende la punta antes del rayo", 75, 30, 300);
        SKY_BOLT = number(all, "golpe_rayo", "Dano del rayo. Con la quitina completa no hace nada", 24.0, 0.0, 100.0);
        SKY_BOLT_REACH = number(all, "alcance_rayo", "A cuantos bloques de la punta lastima al jugador", 3.5, 0.5, 16.0);
        SKY_LURE = number(all, "alcance_rayo_titan", "A cuantos bloques de la punta la alcanza a ella", 9.0, 1.0, 32.0);
        SKY_STUN = number(all, "aturdida", "Cuanto queda aturdida por el rayo", 220, 20, 1200);
        SKY_FALL = number(all, "caida", "Lo maximo que lastima caerse del arbol durante la pelea", 8.0, 0.0, 1000.0);
        SKY_CALM = number(all, "entre_corcoveos", "Cuanto pasa entre corcoveo y corcoveo", 50, 10, 400);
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
