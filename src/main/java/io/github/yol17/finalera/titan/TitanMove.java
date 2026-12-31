package io.github.yol17.finalera.titan;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Cada ataque de cada titán. El cuaderno anota uno por uno; el nombre se guarda en las partidas. */
public enum TitanMove {
    CHARGE(TitanKind.ARTHROPLEURA, 1),
    ERUPTION(TitanKind.ARTHROPLEURA, 2),
    SIEGE(TitanKind.ARTHROPLEURA, 2),
    ROLL(TitanKind.ARTHROPLEURA, 3),
    THRASH(TitanKind.ARTHROPLEURA, 1),
    WILDFIRE(TitanKind.ARTHROPLEURA, 3, true),

    BITE(TitanKind.PHOLIDERPETON, 1),
    LEAP(TitanKind.PHOLIDERPETON, 1),
    WAVE(TitanKind.PHOLIDERPETON, 1),
    SPIT(TitanKind.PHOLIDERPETON, 1),
    TAIL(TitanKind.PHOLIDERPETON, 1),
    FEINT(TitanKind.PHOLIDERPETON, 1),
    DRAG(TitanKind.PHOLIDERPETON, 2),
    SWAT(TitanKind.PHOLIDERPETON, 3),
    WHIRLPOOL(TitanKind.PHOLIDERPETON, 2, true),

    PASS(TitanKind.MEGANEURA, 1),
    FLAP(TitanKind.MEGANEURA, 1),
    DISCHARGE(TitanKind.MEGANEURA, 1),
    BOLT(TitanKind.MEGANEURA, 2),
    CHASER(TitanKind.MEGANEURA, 2),
    CARRY(TitanKind.MEGANEURA, 3),
    BUCK(TitanKind.MEGANEURA, 3),
    TEMPEST(TitanKind.MEGANEURA, 2, true);

    public final TitanKind titan;
    /** Desde qué fase lo usa. */
    public final int phase;
    /** No se esquiva: hay que hacer algo para evitarlo. */
    public final boolean sure;

    TitanMove(TitanKind titan, int phase) {
        this(titan, phase, false);
    }

    TitanMove(TitanKind titan, int phase, boolean sure) {
        this.titan = titan;
        this.phase = phase;
        this.sure = sure;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static List<TitanMove> of(TitanKind titan) {
        return Arrays.stream(values()).filter(move -> move.titan == titan).toList();
    }
}
