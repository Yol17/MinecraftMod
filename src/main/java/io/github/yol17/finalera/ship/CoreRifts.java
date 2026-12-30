package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.block.CoreRiftBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.Period;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Las tres grietas alrededor del núcleo: una por cada titán del período en el que está la base. Se encienden cuando se atrapa la suya. */
public final class CoreRifts {
    /**
     * De quién son, en orden: a la derecha del núcleo mirando la ventana, a la izquierda y atrás. Los nombres son los de los titanes.
     * Los períodos que no figuran todavía no tienen titanes.
     */
    private static final Map<Period, List<String>> TITANS = Map.of(Period.CARBONIFEROUS, List.of("arthropleura", "meganeura", "pholiderpeton"));
    /** Qué titanes ya cayeron, por nombre. La enchufa el código de los titanes. */
    private static Function<MinecraftServer, Set<String>> beaten = server -> Set.of();
    /** Cuántas se muestran encendidas a la fuerza, para probar; menos uno es ninguna trampa. */
    private static int preview = -1;

    public static void listen(Function<MinecraftServer, Set<String>> source) {
        beaten = source;
    }

    public static void preview(int many) {
        preview = many;
    }

    static boolean isLit(MinecraftServer server, Era era, int index) {
        if (preview >= 0) {
            return index < preview;
        }
        List<String> names = era == null ? List.of() : TITANS.getOrDefault(Period.of(era), List.of());
        return index < names.size() && beaten.apply(server).contains(names.get(index));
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
