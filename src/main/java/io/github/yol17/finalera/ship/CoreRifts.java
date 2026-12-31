package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.block.CoreRiftBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanRifts;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.Period;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Las tres grietas alrededor del núcleo: una por cada titán del período en el que está la base. Se encienden cuando se atrapa la suya. */
public final class CoreRifts {
    /**
     * De quién son, en orden: a la derecha del núcleo mirando la ventana, a la izquierda y atrás. En los períodos que todavía no tienen titanes se
     * siguen viendo las del último que sí.
     */
    private static final Map<Period, List<TitanKind>> TITANS = Map.of(Period.CARBONIFEROUS, List.of(TitanKind.ARTHROPLEURA, TitanKind.MEGANEURA, TitanKind.PHOLIDERPETON));
    /** Cuántas se muestran encendidas a la fuerza, para probar; menos uno es ninguna trampa. */
    private static int preview = -1;

    public static void preview(int many) {
        preview = many;
    }

    static boolean isLit(MinecraftServer server, Era era, int index) {
        if (preview >= 0) {
            return index < preview;
        }
        List<TitanKind> titans = titans(era);
        return index < titans.size() && TitanRifts.get(server).has(titans.get(index));
    }

    private static List<TitanKind> titans(Era era) {
        for (int period = era == null ? 0 : Period.of(era).ordinal(); period >= 0; period--) {
            List<TitanKind> titans = TITANS.get(Period.values()[period]);
            if (titans != null) {
                return titans;
            }
        }
        return List.of();
    }

    /** Las pone al día. Si una se acaba de encender, se nota en toda la sala. */
    public static void show(ServerLevel inside, BlockPos center, Era era) {
        for (int index = 0; index < 3; index++) {
            BlockPos pos = Lobby.rift(center, index);
            BlockState state = inside.getBlockState(pos);
            boolean lit = isLit(inside.getServer(), era, index);
            if (state.is(ModBlocks.CORE_RIFT.get()) && state.getValue(CoreRiftBlock.LIT) != lit) {
                inside.setBlock(pos, state.setValue(CoreRiftBlock.LIT, lit), 3);
                if (lit) {
                    CoreRiftBlock.celebrate(inside, pos);
                }
            }
        }
    }

    private CoreRifts() {
    }
}
