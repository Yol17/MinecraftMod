package io.github.yol17.finalera.titan;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Cómo se lo lastima en cada fase: uno por fase. El cuaderno lo anota cuando se descubre. */
public enum TitanSecret {
    TRUNK(TitanKind.ARTHROPLEURA, 1),
    GAS(TitanKind.ARTHROPLEURA, 2),
    PIT(TitanKind.ARTHROPLEURA, 3),
    MEAT(TitanKind.PHOLIDERPETON, 1),
    STRANDED(TitanKind.PHOLIDERPETON, 2),
    BREATH(TitanKind.PHOLIDERPETON, 3),
    PERCH(TitanKind.MEGANEURA, 1),
    CHARGED(TitanKind.MEGANEURA, 2),
    ROPE(TitanKind.MEGANEURA, 3);

    public final TitanKind titan;
    public final int phase;

    TitanSecret(TitanKind titan, int phase) {
        this.titan = titan;
        this.phase = phase;
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static List<TitanSecret> of(TitanKind titan) {
        return Arrays.stream(values()).filter(secret -> secret.titan == titan).toList();
    }

    public static TitanSecret of(TitanKind titan, int phase) {
        return of(titan).get(phase - 1);
    }
}
