package io.github.yol17.finalera.titan;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Vida, daño y tiempos de los titanes, todo junto: config/finalera-titanes-v2.toml. Los tiempos van en ticks (20 = 1 segundo). */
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
    public static final ModConfigSpec.IntValue SIEGE_TIME;
    public static final ModConfigSpec.IntValue SIEGE_WARNING;
    public static final ModConfigSpec.IntValue THRASH_WARNING;
    public static final ModConfigSpec.IntValue PITS;
    public static final ModConfigSpec.IntValue BLAZE_WARNING;
    public static final ModConfigSpec.IntValue BLAZE_TIME;
    public static final ModConfigSpec.IntValue FIRE_TIME;

    public static final ModConfigSpec.DoubleValue MUD_HEALTH;
    public static final ModConfigSpec.DoubleValue MUD_DAMAGE;
    public static final ModConfigSpec.DoubleValue MUD_DRAG_DAMAGE;
    public static final ModConfigSpec.IntValue MUD_STRUGGLE;
    public static final ModConfigSpec.IntValue MUD_WARNING;
    public static final ModConfigSpec.IntValue MUD_REST;
    public static final ModConfigSpec.DoubleValue MUD_SWIM;
    public static final ModConfigSpec.DoubleValue MUD_CRAWL;
    public static final ModConfigSpec.IntValue MUD_EAT;
    public static final ModConfigSpec.IntValue MUD_FULL;
    public static final ModConfigSpec.DoubleValue MUD_STEALTH;
    public static final ModConfigSpec.IntValue MUD_LEAP_WARNING;
    public static final ModConfigSpec.IntValue MUD_STRANDED;
    public static final ModConfigSpec.IntValue MUD_WAVE_WARNING;
    public static final ModConfigSpec.DoubleValue MUD_WAVE_SPEED;
    public static final ModConfigSpec.IntValue MUD_SPIT_WARNING;
    public static final ModConfigSpec.IntValue MUD_BLIND;
    public static final ModConfigSpec.IntValue MUD_TAIL_WARNING;
    public static final ModConfigSpec.IntValue MUD_MOUND;
    public static final ModConfigSpec.IntValue MUD_MOUND_BACK;
    public static final ModConfigSpec.IntValue MUD_BREATH;
    public static final ModConfigSpec.DoubleValue MUD_GAS_REACH;
    public static final ModConfigSpec.IntValue MUD_BEACHED;
    public static final ModConfigSpec.DoubleValue MUD_RISE;
    public static final ModConfigSpec.IntValue MUD_WHIRL_WARNING;
    public static final ModConfigSpec.IntValue MUD_WHIRL;

    public static final ModConfigSpec.DoubleValue SKY_HEALTH;
    public static final ModConfigSpec.DoubleValue SKY_DAMAGE;
    public static final ModConfigSpec.DoubleValue SKY_WIND;
    public static final ModConfigSpec.DoubleValue SKY_SPEED;
    public static final ModConfigSpec.DoubleValue SKY_DASH;
    public static final ModConfigSpec.IntValue SKY_CIRCLE;
    public static final ModConfigSpec.IntValue SKY_WARNING;
    public static final ModConfigSpec.IntValue SKY_REST;
    public static final ModConfigSpec.IntValue SKY_FLAP_WARNING;
    public static final ModConfigSpec.IntValue SKY_DISCHARGE_WARNING;
    public static final ModConfigSpec.DoubleValue SKY_DISCHARGE_REACH;
    public static final ModConfigSpec.IntValue SKY_STORM;
    public static final ModConfigSpec.DoubleValue SKY_BOLT;
    public static final ModConfigSpec.DoubleValue SKY_BOLT_REACH;
    public static final ModConfigSpec.DoubleValue SKY_LURE;
    public static final ModConfigSpec.IntValue SKY_CHARGED;
    public static final ModConfigSpec.IntValue SKY_FURY;
    public static final ModConfigSpec.IntValue SKY_STUN;
    public static final ModConfigSpec.DoubleValue SKY_FALL;
    public static final ModConfigSpec.IntValue SKY_CALM;
    public static final ModConfigSpec.IntValue SKY_TEMPEST_WARNING;
    public static final ModConfigSpec.IntValue SKY_TEMPEST;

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
        DAMAGE = number(all, "golpe", "Dano de la embestida, de cuando sale de abajo y de sus otros golpes", 8.0, 0.0, 100.0);
        ROLL_DAMAGE = number(all, "golpe_rodando", "Dano de la rueda", 8.4, 0.0, 100.0);
        FIRE_DAMAGE = number(all, "fuego", "Dano de pisar sus brasas o su fuego", 1.0, 0.0, 20.0);
        SECOND_PHASE = number(all, "costras_fase_2", "Con cuantas costras empieza a enterrarse. Tiene 12", 8, 1, 11);
        GAS_CRUSTS = number(all, "costras_por_gas", "Cuantas costras le saca un frasco de gas", 2, 1, 12);
        CHARGE_WARNING = number(all, "aviso_embestida", "Cuanto avisa antes de embestir, en la fase 1", 30, 10, 100);
        CHARGE_SPEED = number(all, "velocidad_embestida", "Bloques por tick", 0.85, 0.2, 2.0);
        STUN = number(all, "aturdido", "Cuanto queda aturdido al chocar", 36, 10, 400);
        TUNNEL_SPEED = number(all, "velocidad_enterrado", "Bloques por tick. El jugador corre a 0.28", 0.4, 0.1, 1.5);
        ERUPT_WARNING = number(all, "aviso_salida", "Cuanto avisa antes de salir de abajo, en la fase 1", 30, 10, 100);
        CURL_WARNING = number(all, "aviso_rueda", "Cuanto tarda en enroscarse, sin apurarse", 36, 10, 100);
        ROLL_SPEED = number(all, "velocidad_rueda", "Bloques por tick", 0.66, 0.1, 1.5);
        ROLL_TIME = number(all, "tiempo_rueda", "Cuanto rueda", 130, 20, 600);
        DIZZY = number(all, "trabada_en_el_pozo", "Cuanto queda con la panza al aire en un pozo", 60, 20, 600);
        SIEGE_TIME = number(all, "acoso", "Cuanto dura el acoso desde abajo", 240, 20, 1200);
        SIEGE_WARNING = number(all, "aviso_acoso", "Cuanto avisa cada salida del acoso", 15, 6, 100);
        THRASH_WARNING = number(all, "aviso_sacudida", "Cuanto avisa antes de sacudirse al salir del pozo", 12, 4, 100);
        PITS = number(all, "pozos", "Cuantos pozos puede haber a la vez", 5, 1, 12);
        BLAZE_WARNING = number(all, "aviso_incendio", "Cuanto avisa antes de prender toda la turba", 64, 20, 400);
        BLAZE_TIME = number(all, "dura_el_incendio", "Cuanto arde la turba", 66, 10, 400);
        FIRE_TIME = number(all, "dura_el_fuego", "Cuanto tarda en apagarse lo que deja prendido", 150, 20, 1200);
        all.pop();
        all.comment("Pholiderpeton, laguna de barro").push("pholiderpeton");
        MUD_HEALTH = number(all, "vida", "Vida para un jugador", 270.0, 20.0, 5000.0);
        MUD_DAMAGE = number(all, "golpe", "Dano de los mordiscos, el salto y el coletazo", 8.0, 0.0, 100.0);
        MUD_DRAG_DAMAGE = number(all, "golpe_en_el_fondo", "Dano cada segundo y medio mientras te tiene agarrado", 4.0, 0.0, 100.0);
        MUD_STRUGGLE = number(all, "golpes_para_soltarse", "Cuantos golpes hay que darle para que te suelte", 3, 1, 20);
        MUD_WARNING = number(all, "aviso_mordisco", "Cuanto avisa antes de morder, en la fase 1", 22, 8, 100);
        MUD_REST = number(all, "descanso", "Cuanto descansa entre ataque y ataque, en la fase 1", 14, 0, 400);
        MUD_SWIM = number(all, "velocidad_en_el_barro", "Bloques por tick. El jugador corre a 0.28", 0.36, 0.02, 1.0);
        MUD_CRAWL = number(all, "velocidad_en_tierra", "Bloques por tick", 0.15, 0.02, 1.0);
        MUD_EAT = number(all, "comiendo", "Cuanto se queda comiendo afuera", 70, 20, 1200);
        MUD_FULL = number(all, "sin_hambre", "Cuanto tarda en volver a tener hambre", 220, 0, 2400);
        MUD_STEALTH = number(all, "te_pierde_a", "Agachado y a mas de estos bloques, no te nota", 8.0, 0.0, 32.0);
        MUD_LEAP_WARNING = number(all, "aviso_salto", "Cuanto avisa antes de saltar a tierra", 18, 6, 100);
        MUD_STRANDED = number(all, "varado", "Cuanto queda varado si lo esquivan a ultimo momento", 46, 10, 600);
        MUD_WAVE_WARNING = number(all, "aviso_ola", "Cuanto avisa antes de la ola", 24, 8, 100);
        MUD_WAVE_SPEED = number(all, "velocidad_ola", "Bloques por tick", 0.55, 0.1, 2.0);
        MUD_SPIT_WARNING = number(all, "aviso_escupida", "Cuanto avisa antes de escupir", 16, 6, 100);
        MUD_BLIND = number(all, "vista_tapada", "Cuanto dura el barro en los ojos", 70, 0, 1200);
        MUD_TAIL_WARNING = number(all, "aviso_coletazo", "Cuanto avisa antes del coletazo", 16, 6, 100);
        MUD_MOUND = number(all, "aguanta_la_loma", "Cuanto aguanta una loma con alguien arriba", 110, 20, 1200);
        MUD_MOUND_BACK = number(all, "vuelve_la_loma", "Cuanto tarda en volver a asomar una loma", 300, 20, 6000);
        MUD_BREATH = number(all, "respira", "Cuanto tiene la cabeza afuera y la boca abierta", 36, 8, 200);
        MUD_GAS_REACH = number(all, "alcance_del_gas", "A cuantos bloques de la boca tiene que caer el frasco", 3.2, 1.0, 20.0);
        MUD_BEACHED = number(all, "panza_arriba", "Cuanto queda panza arriba en la orilla", 66, 20, 600);
        MUD_RISE = number(all, "crece_por_tick", "Cuanto crece la laguna, en bloques por tick", 0.06, 0.005, 1.0);
        MUD_WHIRL_WARNING = number(all, "aviso_remolino", "Cuanto avisa antes del remolino", 56, 20, 400);
        MUD_WHIRL = number(all, "dura_el_remolino", "Cuanto chupa el remolino", 110, 20, 600);
        all.pop();
        all.comment("Meganeura, arbol de los rayos").push("meganeura");
        SKY_HEALTH = number(all, "vida", "Vida para un jugador", 240.0, 20.0, 5000.0);
        SKY_DAMAGE = number(all, "golpe", "Dano de chocarla y de sus otros golpes", 8.0, 0.0, 100.0);
        SKY_WIND = number(all, "viento", "Fuerza del viento", 0.8, 0.0, 5.0);
        SKY_SPEED = number(all, "velocidad_volando", "Bloques por tick", 0.7, 0.1, 2.0);
        SKY_DASH = number(all, "velocidad_pasada", "Bloques por tick", 1.2, 0.2, 3.0);
        SKY_CIRCLE = number(all, "vueltas", "Cuanto da vueltas entre ataque y ataque, en la fase 1", 22, 5, 1200);
        SKY_WARNING = number(all, "aviso_pasada", "Cuanto avisa antes de tirarse, en la fase 1", 26, 8, 200);
        SKY_REST = number(all, "descanso_posada", "Cuanto se queda posada", 72, 20, 1200);
        SKY_FLAP_WARNING = number(all, "aviso_aletazo", "Cuanto avisa antes del aletazo", 18, 6, 200);
        SKY_DISCHARGE_WARNING = number(all, "aviso_descarga", "Cuanto avisa antes de descargarse alrededor", 20, 6, 200);
        SKY_DISCHARGE_REACH = number(all, "alcance_descarga", "A cuantos bloques llega la descarga", 5.5, 1.0, 32.0);
        SKY_STORM = number(all, "aviso_rayo", "Cuanto se enciende la punta antes del rayo", 64, 20, 300);
        SKY_BOLT = number(all, "golpe_rayo", "Dano del rayo de las puntas. Con la quitina completa no hace nada", 40.0, 0.0, 200.0);
        SKY_BOLT_REACH = number(all, "alcance_rayo", "A cuantos bloques de la punta llega el rayo", 3.0, 0.5, 16.0);
        SKY_LURE = number(all, "alcance_rayo_titan", "A cuantos bloques de la punta la carga a ella", 10.0, 1.0, 32.0);
        SKY_CHARGED = number(all, "cargado", "Cuanto queda cargado el jugador", 160, 20, 1200);
        SKY_FURY = number(all, "furia", "Cuanto queda cargada ella", 140, 20, 1200);
        SKY_STUN = number(all, "aturdida", "Cuanto queda aturdida", 78, 20, 1200);
        SKY_FALL = number(all, "caida", "Lo maximo que lastima caerse del arbol durante la pelea", 8.0, 0.0, 1000.0);
        SKY_CALM = number(all, "entre_corcoveos", "Cuanto pasa entre corcoveo y corcoveo", 44, 10, 400);
        SKY_TEMPEST_WARNING = number(all, "aviso_tempestad", "Cuanto avisa antes de los rayos en todo el arbol", 84, 20, 400);
        SKY_TEMPEST = number(all, "dura_la_tempestad", "Cuanto duran", 80, 10, 400);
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
