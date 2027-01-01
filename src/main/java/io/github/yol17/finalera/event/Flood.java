package io.github.yol17.finalera.event;

import io.github.yol17.finalera.block.FloodFindBlock;
import io.github.yol17.finalera.block.FloodWaterBlock;
import io.github.yol17.finalera.block.GroundLayerBlock;
import io.github.yol17.finalera.gas.PlayerBuilt;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/**
 * Crecida. El agua sube dos bloques, despacio, se queda y baja.
 *
 * <p>El agua que pone no corre: cada columna tiene su altura, calculada de antes. Cerca de cualquier borde (el límite de la zona, una boca de cueva, algo
 * construido) la altura va bajando de a un octavo por bloque hasta nada, y por eso no quedan paredes de agua en ningún lado.
 */
public final class Flood extends WorldEvent {
    public static final int RADIUS = 46;
    /** Lo más que sube, en octavos de bloque. */
    public static final int FULL = 16;
    /** Cuánto cambia de una vez: un cuarto de bloque. */
    public static final int STEP = 2;
    /** Cada cuánto cambia, en ticks: sube en un minuto y medio, más o menos. */
    public static final int PACE = 220;
    public static final int STAY = 4200;
    /** Lo más que cambia en un tick. */
    public static final int PER_TICK = 40;
    /** Una columna que se inunda: hasta dónde llega el piso, y cuánto sube el agua ahí, en octavos. */
    private record Column(int x, int z, int floor, int limit, boolean lake) {
    }

    private enum Act { RISE, STAY, FALL }

    private List<Column> columns = new ArrayList<>();
    private Patch patch = new Patch();
    /** La superficie del agua de siempre. */
    private int surface;
    private Act act = Act.RISE;
    /** A qué altura se está llevando el agua, y por qué columna va. */
    private int level8 = STEP;
    private int cursor;
    private int clock;

    Flood() {
        super(EventKind.FLOOD);
    }

    // ---------- el mapa ----------

    @Override
    protected boolean prepare(ServerLevel level, BlockPos origin) {
        BlockPos water = EventGround.surfaceWater(level, origin.getX(), origin.getZ());
        if (water == null) {
            water = EventGround.findWater(level, origin, 2, 30, 0.35);
        }
        if (water == null) {
            return false;
        }
        surface = water.getY();
        center = origin.atY(surface);
        columns = map(level, water);
        // Si casi todo es agua o barranco, no se nota.
        return columns.stream().filter(column -> !column.lake && column.limit >= 6).count() >= 60;
    }

    private static final int SIZE = RADIUS * 2 + 3;
    private static final byte WALL = 0;
    private static final byte OPEN = 1;
    private static final byte EDGE = 2;

    private List<Column> map(ServerLevel level, BlockPos water) {
        int left = center.getX() - RADIUS - 1;
        int back = center.getZ() - RADIUS - 1;
        byte[] kind = new byte[SIZE * SIZE];
        int[] floor = new int[SIZE * SIZE];
        boolean[] lake = new boolean[SIZE * SIZE];
        // Con ramas bajas arriba entra un solo bloque de agua.
        boolean[] low = new boolean[SIZE * SIZE];
        Spared spared = Spared.of(level);
        for (int i = 0; i < kind.length; i++) {
            int x = left + i / SIZE;
            int z = back + i % SIZE;
            double far = Math.hypot(x - center.getX(), z - center.getZ());
            if (far > RADIUS || !EventGround.isLoaded(level, x, z) || spared.covers(x + 0.5, z + 0.5)) {
                kind[i] = EDGE;
                continue;
            }
            floor[i] = floor(level, x, z);
            low[i] = !isPassable(level, new BlockPos(x, surface + 2, z));
            kind[i] = floor[i] == SOLID ? WALL : floor[i] == HOLE ? EDGE : OPEN;
            lake[i] = kind[i] == OPEN && floor[i] == surface && level.getFluidState(new BlockPos(x, surface, z)).is(FluidTags.WATER);
        }
        fence(level, kind, left, back);
        // Cuánto falta hasta el borde más cercano, caminando por donde puede haber agua.
        int[] away = new int[kind.length];
        Arrays.fill(away, Integer.MAX_VALUE);
        ArrayDeque<Integer> next = new ArrayDeque<>();
        for (int i = 0; i < kind.length; i++) {
            if (kind[i] == EDGE) {
                away[i] = 0;
                next.add(i);
            }
        }
        spread(kind, away, next);
        // Solo lo que está unido al agua de siempre.
        int[] order = new int[kind.length];
        Arrays.fill(order, Integer.MAX_VALUE);
        int start = (water.getX() - left) * SIZE + water.getZ() - back;
        if (water.getX() < left || water.getX() >= left + SIZE || water.getZ() < back || water.getZ() >= back + SIZE || kind[start] != OPEN) {
            return new ArrayList<>();
        }
        order[start] = 0;
        next.add(start);
        List<Integer> reached = spread(kind, order, next);
        List<Column> found = new ArrayList<>();
        for (int i : reached) {
            int limit = Math.min(low[i] ? 8 : FULL, away[i] == Integer.MAX_VALUE ? FULL : away[i] - 1);
            if (kind[i] == OPEN && limit > 0) {
                found.add(new Column(left + i / SIZE, back + i % SIZE, floor[i], limit, lake[i]));
            }
        }
        return found;
    }

    /** Avanza en las cuatro direcciones por lo abierto. Devuelve los lugares en orden. */
    private static List<Integer> spread(byte[] kind, int[] steps, ArrayDeque<Integer> next) {
        List<Integer> order = new ArrayList<>();
        while (!next.isEmpty()) {
            int at = next.poll();
            order.add(at);
            int x = at / SIZE;
            int z = at % SIZE;
            for (int side = 0; side < 4; side++) {
                int nx = x + (side == 0 ? 1 : side == 1 ? -1 : 0);
                int nz = z + (side == 2 ? 1 : side == 3 ? -1 : 0);
                int to = nx * SIZE + nz;
                if (nx >= 0 && nx < SIZE && nz >= 0 && nz < SIZE && kind[to] == OPEN && steps[to] == Integer.MAX_VALUE) {
                    steps[to] = steps[at] + 1;
                    next.add(to);
                }
            }
        }
        return order;
    }

    private static final int SOLID = Integer.MAX_VALUE;
    private static final int HOLE = Integer.MIN_VALUE;

    /** El bloque de más arriba que no se inunda en esa columna; SOLID si es tierra alta, HOLE si da a una cueva o está más abajo que el agua. */
    private int floor(ServerLevel level, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, surface + 2, z);
        if (!isPassable(level, pos)) {
            boolean tree = EventGround.isTree(level.getBlockState(pos));
            if (!isPassable(level, pos.setY(surface + 1))) {
                return SOLID;
            }
            // Un alero con aire abajo es la boca de una cueva.
            if (!tree) {
                return HOLE;
            }
        }
        if (isRoofed(level, x, z)) {
            return HOLE;
        }
        for (int y = surface + 1; y >= surface; y--) {
            pos.setY(y);
            if (!isPassable(level, pos) || level.getFluidState(pos).isSource() && y <= surface) {
                return y;
            }
        }
        return HOLE;
    }

    /** Aire, plantas, hojarasca suelta y agua que corre. Nada que alguien haya puesto. */
    private static boolean isPassable(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.getBlock() instanceof GroundLayerBlock || !state.hasBlockEntity() && state.getCollisionShape(level, pos).isEmpty() && (state.getFluidState().isEmpty() || state.getFluidState().is(FluidTags.WATER))
                && !state.is(BlockTags.FIRE);
    }

    /** Si tiene algo arriba que no sea un árbol. */
    private boolean isRoofed(ServerLevel level, int x, int z) {
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
        for (int y = surface + 3; y < top; y++) {
            BlockState state = level.getBlockState(pos.setY(y));
            if (state.blocksMotion() && !EventGround.isTree(state)) {
                return true;
            }
        }
        return false;
    }

    /** Lo construido, y todo lo que tiene al lado, es borde: el agua no lo toca. */
    private void fence(ServerLevel level, byte[] kind, int left, int back) {
        for (int i = 0; i < kind.length; i++) {
            int x = left + i / SIZE;
            int z = back + i % SIZE;
            if (!EventGround.isLoaded(level, x, z)) {
                continue;
            }
            boolean built = false;
            if (level.getChunk(x >> 4, z >> 4).hasData(ModAttachments.PLAYER_BUILT)) {
                for (int y = surface - 2; y <= surface + 4 && !built; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    built = PlayerBuilt.isBuilt(level, pos) && !level.getBlockState(pos).isAir();
                }
            }
            for (int y = surface; y <= surface + 3 && !built; y++) {
                built = EventGround.isCrafted(level.getBlockState(new BlockPos(x, y, z)));
            }
            if (!built) {
                continue;
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int nx = i / SIZE + dx;
                    int nz = i % SIZE + dz;
                    if (nx >= 0 && nx < SIZE && nz >= 0 && nz < SIZE) {
                        kind[nx * SIZE + nz] = EDGE;
                    }
                }
            }
        }
    }

    // ---------- el agua ----------

    /** Lleva esa columna a esa altura. Devuelve cuántos bloques cambió. */
    private int fill(ServerLevel level, Column column, int height) {
        int depth = Math.min(height, column.limit);
        int changed = 0;
        for (int y = column.floor + 1; y <= surface + 2; y++) {
            int amount = Math.clamp(depth - (y - surface - 1) * 8, 0, 8);
            BlockPos pos = new BlockPos(column.x, y, column.z);
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockState now = level.getBlockState(pos);
            boolean ours = now.is(ModBlocks.FLOOD_WATER.get());
            if (amount == 0) {
                if (patch.has(pos) && patch.heal(level, pos)) {
                    changed++;
                }
                continue;
            }
            BlockState wanted = FloodWaterBlock.of(amount);
            // Lo que alguien haya puesto mientras tanto se queda.
            if (now.equals(wanted) || !ours && (patch.has(pos) && !now.isAir() || !isPassable(level, pos) || PlayerBuilt.isBuilt(level, pos) && !now.isAir())) {
                continue;
            }
            patch.set(level, pos, wanted);
            changed++;
        }
        return changed;
    }

    @Override
    protected void step(ServerLevel level) {
        clock++;
        switch (act) {
            case RISE -> {
                if (flow(level) && clock >= PACE) {
                    clock = 0;
                    cursor = 0;
                    level8 += STEP;
                    if (level8 > FULL) {
                        act = Act.STAY;
                        level8 = FULL;
                        visitors(level);
                    }
                }
            }
            case STAY -> {
                if (clock >= STAY) {
                    act = Act.FALL;
                    clock = 0;
                    cursor = 0;
                    level8 = FULL - STEP;
                }
            }
            case FALL -> {
                if (flow(level) && clock >= PACE) {
                    clock = 0;
                    cursor = 0;
                    if (level8 == 0) {
                        finds(level);
                        finish();
                    }
                    level8 = Math.max(0, level8 - STEP);
                }
            }
        }
        if (act == Act.FALL && age % 60 == 0) {
            retreat(level);
        }
        if (age % 50 == 0 && act != Act.STAY) {
            murmur(level);
        }
    }

    /** Sigue con la altura de ahora. Verdadero si ya recorrió todas las columnas. */
    private boolean flow(ServerLevel level) {
        int changed = 0;
        int looked = 0;
        // Al bajar va de lo más lejano al agua a lo más cercano.
        while (cursor < columns.size() && changed < PER_TICK && looked++ < 600) {
            changed += fill(level, columns.get(act == Act.FALL ? columns.size() - 1 - cursor : cursor), level8);
            cursor++;
        }
        return cursor >= columns.size();
    }

    /** Se oye correr el agua, cada vez más fuerte al principio: es el aviso. */
    private void murmur(ServerLevel level) {
        for (int i = 0; i < 3 && !columns.isEmpty(); i++) {
            Column column = columns.get(level.random.nextInt(columns.size()));
            BlockPos pos = new BlockPos(column.x, surface + 1, column.z);
            level.playSound(null, pos, SoundEvents.WATER_AMBIENT, SoundSource.WEATHER, 2.0F, 0.6F + level.random.nextFloat() * 0.3F);
            if (!column.lake && EventGround.isWater(level, pos)) {
                level.sendParticles(ParticleTypes.BUBBLE_POP, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 6, 0.6, 0.0, 0.6, 0.02);
            }
        }
    }

    // ---------- los que entran y lo que queda ----------

    /** Los grandes del agua, donde antes se caminaba. */
    private void visitors(ServerLevel level) {
        List<Column> deep = new ArrayList<>(columns.stream().filter(column -> !column.lake && column.limit == FULL && column.floor <= surface).toList());
        Collections.shuffle(deep, new java.util.Random(level.random.nextLong()));
        List<EntityType<? extends Mob>> kinds = List.of(ModEntities.MEGALICHTHYS.get(), ModEntities.PHOLIDERPETON.get(), ModEntities.ORTHACANTHUS.get(), ModEntities.STREPSODUS.get());
        int brought = 0;
        for (Column column : deep) {
            BlockPos pos = new BlockPos(column.x, column.floor + 1, column.z);
            if (level.getNearestPlayer(pos.getX(), pos.getY(), pos.getZ(), 12.0, false) == null && Guests.bring(level, kinds.get(brought % kinds.size()), pos, number) != null && ++brought >= 5) {
                return;
            }
        }
    }

    /** Cuando el agua empieza a bajar, los grandes se vuelven a lo hondo. */
    private void retreat(ServerLevel level) {
        List<Column> lake = columns.stream().filter(Column::lake).toList();
        if (lake.isEmpty()) {
            return;
        }
        for (Mob mob : Guests.of(level, number, center, RADIUS + 16)) {
            Column home = lake.stream().min(java.util.Comparator.comparingDouble(column -> mob.distanceToSqr(column.x, surface, column.z))).orElseThrow();
            if (mob.isInWater() && mob.distanceToSqr(home.x + 0.5, surface, home.z + 0.5) > 9.0) {
                mob.setTarget(null);
                mob.getNavigation().moveTo(home.x + 0.5, surface, home.z + 0.5, 1.8);
            } else if (!mob.isInWater() && mob.onGround()) {
                // Quedó en seco: se arrastra a los saltos para ese lado.
                Vec3 way = new Vec3(home.x - mob.getX(), 0.0, home.z - mob.getZ()).normalize();
                mob.setDeltaMovement(way.x * 0.35, 0.3, way.z * 0.35);
                mob.hurtMarked = true;
            }
        }
    }

    /** En el barro quedan cosas: fósiles, ámbar y peces que no llegaron a volver. */
    private void finds(ServerLevel level) {
        List<Column> dry = new ArrayList<>(columns.stream().filter(column -> !column.lake && column.limit >= 6 && column.floor >= surface).toList());
        Collections.shuffle(dry, new java.util.Random(level.random.nextLong()));
        int left = 10 + level.random.nextInt(5);
        for (Column column : dry) {
            BlockPos pos = new BlockPos(column.x, column.floor + 1, column.z);
            BlockState state = ModBlocks.FLOOD_FIND.get().defaultBlockState().setValue(FloodFindBlock.FIND, FloodFindBlock.Find.values()[left % 3]);
            if (level.isLoaded(pos) && (level.isEmptyBlock(pos) || level.getBlockState(pos).getBlock() instanceof GroundLayerBlock) && EventGround.isNatural(level, pos.below()) && state.canSurvive(level, pos)) {
                level.setBlockAndUpdate(pos, state);
                if (--left <= 0) {
                    return;
                }
            }
        }
    }

    /** Si se corta a la mitad, los que quedaron en seco no se quedan coleteando. */
    @Override
    protected void hurry() {
        if (act != Act.FALL) {
            act = Act.FALL;
            clock = PACE;
            cursor = 0;
            level8 = 0;
        }
    }

    @Override
    protected Patch leftovers() {
        return patch;
    }

    @Override
    public Look look() {
        return Look.NONE;
    }

    /** Para las pruebas. */
    public boolean isHigh() {
        return act == Act.STAY;
    }

    public int size() {
        return columns.size();
    }

    // ---------- guardar ----------

    @Override
    protected void write(CompoundTag tag) {
        int[] all = new int[columns.size() * 5];
        int i = 0;
        for (Column column : columns) {
            all[i++] = column.x;
            all[i++] = column.z;
            all[i++] = column.floor;
            all[i++] = column.limit;
            all[i++] = column.lake ? 1 : 0;
        }
        tag.putIntArray("Columns", all);
        tag.putInt("Surface", surface);
        tag.putInt("Act", act.ordinal());
        tag.putInt("Level", level8);
        tag.putInt("Cursor", cursor);
        tag.putInt("Clock", clock);
        tag.put("Patch", patch.save());
    }

    @Override
    protected void read(CompoundTag tag) {
        int[] all = tag.getIntArray("Columns");
        columns = new ArrayList<>();
        for (int i = 0; i + 4 < all.length; i += 5) {
            columns.add(new Column(all[i], all[i + 1], all[i + 2], all[i + 3], all[i + 4] == 1));
        }
        surface = tag.getInt("Surface");
        act = Act.values()[Math.clamp(tag.getInt("Act"), 0, 2)];
        level8 = tag.getInt("Level");
        cursor = tag.getInt("Cursor");
        clock = tag.getInt("Clock");
        patch = Patch.load(tag.getCompound("Patch"));
    }
}
