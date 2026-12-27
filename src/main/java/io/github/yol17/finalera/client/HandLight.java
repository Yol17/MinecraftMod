package io.github.yol17.finalera.client;

import io.github.yol17.finalera.light.HeldLight;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * La luz que se mueve con quien lleva el farol o la antorcha.
 *
 * <p>Cada pantalla pone, solo para sí misma, un bloque de luz invisible donde está la cabeza de cada portador. El servidor no se entera
 * y nada se guarda, así que en el mundo no puede quedar ninguna. La luz la calcula el juego de siempre, y por eso anda igual con Sodium.
 */
public final class HandLight {
    /** Sin volver a dibujar ni avisar a los vecinos: lo que cambia es la luz, y eso ya redibuja lo que haga falta. */
    private static final int SILENT = Block.UPDATE_INVISIBLE | Block.UPDATE_KNOWN_SHAPE;
    private static final int REACH = 3;
    /** Cuánto se vigila un lugar ya apagado, en ticks. Si el servidor rechaza un bloque puesto ahí, el juego repone lo que creía que había. */
    private static final int WATCH = 100;

    private record Fake(BlockState original, BlockState light) {
    }

    private record Old(BlockState original, int until) {
    }

    private static final Map<BlockPos, Fake> PLACED = new HashMap<>();
    private static final Map<BlockPos, Old> LEFT = new HashMap<>();
    private static final Map<UUID, BlockPos> SPOTS = new HashMap<>();
    private static ClientLevel world;
    private static int time;

    public static void onTick(ClientTickEvent.Post event) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != world) {
            // El mundo anterior ya no existe, y sus luces tampoco.
            PLACED.clear();
            LEFT.clear();
            SPOTS.clear();
            world = level;
        }
        if (level != null) {
            time++;
            update(level);
        }
    }

    /** Cuántas luces hay puestas ahora. */
    public static int count() {
        return PLACED.size();
    }

    private static void update(ClientLevel level) {
        Map<BlockPos, Integer> wanted = new HashMap<>();
        Set<UUID> carriers = new HashSet<>();
        if (ClientConfig.movingLight()) {
            Player self = Minecraft.getInstance().player;
            double far = ClientConfig.OTHERS_DISTANCE.get();
            for (Player player : level.players()) {
                int light = HeldLight.of(player);
                if (light == 0 || self != null && player != self && (player.isInvisible() || player.distanceToSqr(self) > far * far)) {
                    continue;
                }
                BlockPos spot = spot(level, player);
                if (spot != null) {
                    carriers.add(player.getUUID());
                    SPOTS.put(player.getUUID(), spot);
                    wanted.merge(spot, light, Math::max);
                }
            }
        }
        SPOTS.keySet().retainAll(carriers);
        // Primero se prende la nueva y después se apaga la anterior: la luz se calcula una sola vez y no parpadea.
        wanted.forEach((pos, light) -> place(level, pos, light));
        for (Iterator<Map.Entry<BlockPos, Fake>> all = PLACED.entrySet().iterator(); all.hasNext(); ) {
            Map.Entry<BlockPos, Fake> entry = all.next();
            if (!wanted.containsKey(entry.getKey())) {
                all.remove();
                Fake fake = entry.getValue();
                if (level.getBlockState(entry.getKey()) == fake.light) {
                    level.setBlock(entry.getKey(), fake.original, SILENT);
                }
                LEFT.put(entry.getKey(), new Old(fake.original, time + WATCH));
            }
        }
        sweep(level);
    }

    private static void place(ClientLevel level, BlockPos pos, int light) {
        Fake now = PLACED.get(pos);
        BlockState here = level.getBlockState(pos);
        BlockState original = now != null && here == now.light ? now.original : here;
        BlockState wanted = lightIn(original, light);
        if (wanted != null && here != wanted) {
            level.setBlock(pos, wanted, SILENT);
        }
        if (wanted != null) {
            PLACED.put(pos, new Fake(original, wanted));
            LEFT.remove(pos);
        }
    }

    private static void sweep(ClientLevel level) {
        LEFT.entrySet().removeIf(entry -> {
            if (level.getBlockState(entry.getKey()).is(Blocks.LIGHT)) {
                level.setBlock(entry.getKey(), entry.getValue().original, SILENT);
            }
            return time > entry.getValue().until;
        });
    }

    /** Solo ocupa aire o agua quieta: ahí no se nota. Nulo en cualquier otra cosa. */
    private static BlockState lightIn(BlockState state, int light) {
        boolean water = state.is(Blocks.WATER) && state.getFluidState().isSource();
        return water || state.isAir() ? Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, light).setValue(LightBlock.WATERLOGGED, water) : null;
    }

    private static boolean isFree(ClientLevel level, BlockPos pos) {
        Fake fake = PLACED.get(pos);
        BlockState state = level.getBlockState(pos);
        return level.isLoaded(pos) && (fake != null && state == fake.light || lightIn(state, 1) != null);
    }

    /** El lugar de antes mientras siga cerca, o el libre más próximo a los ojos. */
    private static BlockPos spot(ClientLevel level, Player player) {
        Vec3 eye = player.getEyePosition();
        BlockPos last = SPOTS.get(player.getUUID());
        boolean free = last != null && isFree(level, last);
        if (free) {
            Vec3 off = eye.subtract(Vec3.atCenterOf(last));
            // Un margen, para que un salto o caminar por el borde de un bloque no la muevan a cada rato.
            if (Math.abs(off.x) < 0.75 && Math.abs(off.z) < 0.75 && Math.abs(off.y) < 1.4) {
                return last;
            }
        }
        BlockPos start = BlockPos.containing(eye);
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        next.add(start);
        seen.add(start);
        while (!next.isEmpty()) {
            BlockPos pos = next.poll();
            if (isFree(level, pos)) {
                return pos;
            }
            for (Direction side : Direction.values()) {
                BlockPos beside = pos.relative(side);
                // Pasa entre plantas y agua que corre, pero no a través de las paredes.
                if (beside.distManhattan(start) <= REACH && !level.getBlockState(beside).isSolidRender(level, beside) && seen.add(beside)) {
                    next.add(beside);
                }
            }
        }
        return free && last.closerToCenterThan(eye, REACH + 1.0) ? last : null;
    }

    private HandLight() {
    }
}
