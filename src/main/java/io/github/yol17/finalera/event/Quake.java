package io.github.yol17.finalera.event;

import io.github.yol17.finalera.block.GroundLayerBlock;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModSounds;
import io.github.yol17.finalera.world.Era;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Temblor: inquietud, sacudón con piedras que caen, y una grieta con minerales que dura cuatro minutos. Al cerrarse levanta al que esté adentro. */
public final class Quake extends WorldEvent {
    public static final int UNEASE = 200;
    public static final int SHAKE = 360;
    /** Cuándo empieza a abrirse. */
    public static final int OPENS = UNEASE + 120;
    public static final int OPEN = 4800;
    public static final int CREAK = 240;
    /** Cada cuánto sube el fondo un bloque, al cerrarse. */
    private static final int LAYER = 5;
    private static final int PER_TICK = 40;
    /** A cuánto de algo construido, como mínimo. */
    public static final int FAR_FROM_HOME = 24;
    private static final int HALF = 15;
    private static final int DEEP = 14;

    public static final Map<String, Integer> WHY = new java.util.TreeMap<>();
    private final Sky sky = new Sky();
    private Patch patch = new Patch();
    /** Las columnas de la grieta: del fondo a la superficie. No se guardan los minerales: están en patch. */
    private final Map<Long, int[]> columns = new LinkedHashMap<>();
    /** Lo que falta abrir, de lo más cercano al medio a lo más lejano. */
    private List<BlockPos> digging = new ArrayList<>();
    private int dug;
    private int filling = Integer.MIN_VALUE;
    private int highest;
    private Spared spared;

    Quake() {
        super(EventKind.QUAKE);
    }

    // ---------- el lugar ----------

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }

    @Override
    protected boolean prepare(ServerLevel level, BlockPos origin) {
        spared = Spared.of(level);
        ServerPlayer watcher = level.players().stream().filter(player -> player.blockPosition().closerThan(origin, 8.0)).findFirst().orElse(null);
        Vec3 eye = watcher == null ? Vec3.atCenterOf(origin.above()) : watcher.getEyePosition();
        Map<Long, int[]> best = null;
        BlockPos spot = null;
        for (int i = 0; i < 90; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double far = 18.0 + level.random.nextDouble() * (i < 45 ? 14.0 : 26.0);
            BlockPos ground = EventGround.ground(level, origin.getX() + Mth.floor(Math.cos(angle) * far), origin.getZ() + Mth.floor(Math.sin(angle) * far));
            if (ground == null || Math.abs(ground.getY() - origin.getY()) > 16 || best != null && !isSeen(level, eye, ground)) {
                continue;
            }
            Map<Long, int[]> found = trace(level, ground, level.random.nextDouble() * Math.PI);
            if (found != null) {
                best = found;
                spot = ground;
                // Lo mejor es que se vea cómo se abre.
                if (isSeen(level, eye, ground)) {
                    break;
                }
            }
        }
        if (best == null) {
            return false;
        }
        columns.putAll(best);
        center = spot;
        plan();
        return true;
    }

    private static boolean isSeen(ServerLevel level, Vec3 eye, BlockPos ground) {
        return level.clip(new ClipContext(eye, Vec3.atCenterOf(ground.above()), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == HitResult.Type.MISS;
    }

    /** La forma de la grieta en ese lugar, o nulo si no entra. Las puntas bajan en escalones: se puede entrar y salir caminando. */
    private Map<Long, int[]> trace(ServerLevel level, BlockPos middle, double angle) {
        if (spared.covers(middle.getX(), middle.getZ(), HALF + 6.0)) {
            WHY.merge("cubierto", 1, Integer::sum);
            return null;
        }
        if (EventGround.isBuiltNear(level, middle, HALF + FAR_FROM_HOME + 3, 24)) {
            WHY.merge("construido", 1, Integer::sum);
            return null;
        }
        Vec3 way = heading(angle);
        double shift = level.random.nextDouble() * 9.0;
        Map<Long, int[]> found = new LinkedHashMap<>();
        int all = 0;
        int most = 0;
        for (int dx = -HALF - 2; dx <= HALF + 2; dx++) {
            for (int dz = -HALF - 2; dz <= HALF + 2; dz++) {
                double along = dx * way.x + dz * way.z;
                double t = Math.abs(along) / HALF;
                if (t >= 1.0) {
                    continue;
                }
                double side = Math.abs(dz * way.x - dx * way.z - Math.sin(along * 0.55 + shift) * 1.3 * (1.0 - t * 0.5));
                double wide = 1.0 + 1.9 * (1.0 - t * t);
                if (side > wide) {
                    continue;
                }
                // En el medio es honda; hacia los costados y las puntas, menos.
                int deep = (int) Math.round(DEEP * (1.0 - t) * (1.0 - 0.45 * Math.pow(side / wide, 2.0)) + 1.0);
                int x = middle.getX() + dx;
                int z = middle.getZ() + dz;
                BlockPos top = EventGround.ground(level, x, z);
                all++;
                if (top == null || Math.abs(top.getY() - middle.getY()) > 7) {
                    WHY.merge("desnivel", 1, Integer::sum);
                    return null;
                }
                // Donde hay un árbol, agua o una cueva abajo queda más playa, o no se abre: por eso los bordes salen quebrados.
                deep = firm(level, top, deep);
                if (deep < 2) {
                    continue;
                }
                most = Math.max(most, deep);
                found.put(key(x, z), new int[] {top.getY() - deep + 1, top.getY()});
            }
        }
        WHY.merge(found.size() < all * 0.72 ? "roto" + found.size() * 10 / all : most < 9 ? "playo" + most : "bien", 1, Integer::sum);
        return found.size() < all * 0.72 || most < 9 ? null : found;
    }

    /** Hasta dónde se puede cavar esa columna, de arriba para abajo, sin tocar árboles, agua ni lava, y dejando piso. */
    private static int firm(ServerLevel level, BlockPos top, int deep) {
        for (int up = 1; up <= 3; up++) {
            BlockState above = level.getBlockState(top.above(up));
            if (above.blocksMotion() && !above.is(BlockTags.LEAVES) && !(above.getBlock() instanceof GroundLayerBlock) || !above.getFluidState().isEmpty()) {
                WHY.merge("arriba " + above.getBlock().getDescriptionId(), 1, Integer::sum);
                return 0;
            }
        }
        int safe = 0;
        for (int y = 0; y < deep; y++) {
            BlockPos pos = top.below(y);
            BlockState state = level.getBlockState(pos);
            if (state.hasBlockEntity() || state.is(Blocks.BEDROCK) || !state.blocksMotion() || y < 2 && !EventGround.isNatural(level, pos)) {
                WHY.merge("bloque" + Math.min(y, 2) + " " + state.getBlock().getDescriptionId(), 1, Integer::sum);
                break;
            }
            boolean wet = false;
            for (Direction side : Direction.values()) {
                wet |= !level.getFluidState(pos.relative(side)).isEmpty();
            }
            if (wet) {
                WHY.merge("agua" + y, 1, Integer::sum);
                break;
            }
            if (level.getBlockState(pos.below()).blocksMotion()) {
                safe = y + 1;
            }
        }
        return safe;
    }

    private void plan() {
        digging = new ArrayList<>();
        highest = Integer.MIN_VALUE;
        columns.forEach((at, span) -> {
            int x = (int) (at >> 32);
            int z = at.intValue();
            highest = Math.max(highest, span[1]);
            // Tres más arriba: lo que crece encima.
            for (int y = span[1] + 3; y >= span[0]; y--) {
                digging.add(new BlockPos(x, y, z));
            }
        });
        digging.sort(Comparator.comparingDouble(pos -> flat(pos) * 2.0 + (center.getY() - pos.getY())));
    }

    private boolean isInside(BlockPos pos) {
        int[] span = columns.get(key(pos.getX(), pos.getZ()));
        return span != null && pos.getY() >= span[0] && pos.getY() <= span[1];
    }

    // ---------- lo que pasa ----------

    @Override
    protected void step(ServerLevel level) {
        sky.tick(level);
        if (age < UNEASE) {
            unease(level);
            return;
        }
        int shaking = age - UNEASE;
        if (shaking == 0) {
            rumble(level, 4.0F, 0.5F);
        }
        if (shaking < SHAKE) {
            shake(level);
        }
        if (age >= OPENS && dug < digging.size()) {
            open(level);
        }
        int closing = age - OPENS - OPEN;
        if (closing >= 0 && closing < CREAK) {
            creak(level, closing);
        } else if (closing >= CREAK) {
            shut(level);
        }
    }

    private void rumble(ServerLevel level, float volume, float pitch) {
        for (ServerPlayer player : around(level, REACH)) {
            level.playSound(null, player.blockPosition(), ModSounds.CAVERN_RUMBLE.get(), SoundSource.WEATHER, volume, pitch);
        }
    }

    /** Los animales van y vienen sin rumbo, y de abajo sube un ruido grave. */
    private void unease(ServerLevel level) {
        if (age % 50 == 1) {
            rumble(level, 1.0F + age / 90.0F, 0.5F);
        }
        if (age % 25 == 5) {
            for (PathfinderMob mob : level.getEntitiesOfClass(PathfinderMob.class, new AABB(center).inflate(56.0, 24.0, 56.0), HerdGoal::follows)) {
                if (level.random.nextInt(2) == 0) {
                    mob.getNavigation().moveTo(mob.getX() + level.random.nextInt(13) - 6, mob.getY(), mob.getZ() + level.random.nextInt(13) - 6, 1.5);
                    mob.playAmbientSound();
                }
            }
        }
    }

    private void shake(ServerLevel level) {
        if (age % 60 == 0) {
            rumble(level, 3.5F, 0.55F + level.random.nextFloat() * 0.15F);
        }
        if (age % 10 == 0) {
            if (spared == null) {
                spared = Spared.of(level);
            }
            for (ServerPlayer player : around(level, 72.0)) {
                if (!spared.covers(player.blockPosition())) {
                    sky.rock(level, player.blockPosition());
                }
            }
        }
    }

    /** Las vetas que corta la grieta, según la época. En la cordillera hay más antracita. */
    private static BlockState ore(Era era, RandomSource random) {
        int roll = random.nextInt(100);
        Block block = era == Era.QUEMADO
                ? roll < 34 ? ModBlocks.SIDERITE_NODULE.get() : roll < 56 ? ModBlocks.PYRITE_ORE.get() : roll < 74 ? Blocks.COPPER_ORE : roll < 92 ? ModBlocks.ROASTED_SIDERITE_NODULE.get() : ModBlocks.FOSSIL_NODULE.get()
                : roll < 42 ? ModBlocks.SIDERITE_NODULE.get() : roll < 66 ? ModBlocks.PYRITE_ORE.get() : roll < 82 ? Blocks.COAL_ORE : roll < 93 ? ModBlocks.ANTHRACITE_ORE.get() : ModBlocks.FOSSIL_NODULE.get();
        return block.defaultBlockState();
    }

    private void open(ServerLevel level) {
        Era era = Era.of(level.dimension());
        for (int i = 0; i < PER_TICK && dug < digging.size(); i++) {
            BlockPos pos = digging.get(dug++);
            BlockState state = level.getBlockState(pos);
            if (!state.isAir()) {
                if (dug % 9 == 0) {
                    Sky.show(level, new BlockParticleOption(ParticleTypes.BLOCK, state), Vec3.atCenterOf(pos), 6, 0.5, 0.1);
                }
                patch.set(level, pos, Blocks.AIR.defaultBlockState());
            }
            int[] span = columns.get(key(pos.getX(), pos.getZ()));
            if (pos.getY() > span[1] - 2) {
                continue;
            }
            for (Direction side : Direction.values()) {
                BlockPos wall = pos.relative(side);
                if (level.random.nextInt(7) == 0 && !isInside(wall) && !patch.has(wall) && EventGround.isNatural(level, wall) && level.getBlockState(wall).isCollisionShapeFullBlock(level, wall)) {
                    patch.set(level, wall, ore(era, level.random));
                }
            }
        }
        if (age % 12 == 0) {
            level.playSound(null, center, SoundEvents.DEEPSLATE_BREAK, SoundSource.WEATHER, 4.0F, 0.4F);
        }
    }

    private void creak(ServerLevel level, int time) {
        // Cada vez más seguido.
        if (time % Math.max(8, 40 - time / 8) == 0) {
            level.playSound(null, center, SoundEvents.DEEPSLATE_STEP, SoundSource.WEATHER, 4.0F, 0.4F);
            level.playSound(null, center, ModSounds.CAVERN_RUMBLE.get(), SoundSource.WEATHER, 2.5F, 0.8F);
        }
        if (time % 4 == 0 && !digging.isEmpty()) {
            BlockPos pos = digging.get(level.random.nextInt(digging.size()));
            Sky.show(level, new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.GRAVEL.defaultBlockState()), Vec3.atCenterOf(pos), 5, 0.6, 0.0);
        }
    }

    /** El piso sube de a un bloque y lleva arriba al que esté parado. */
    private void shut(ServerLevel level) {
        if (filling == Integer.MIN_VALUE) {
            filling = columns.values().stream().mapToInt(span -> span[0]).min().orElse(center.getY());
            level.playSound(null, center, ModSounds.CAVERN_RUMBLE.get(), SoundSource.WEATHER, 4.0F, 0.6F);
        }
        if (age % LAYER != 0) {
            return;
        }
        lift(level, filling);
        for (BlockPos pos : patch.spots()) {
            // La capa de ahora, y lo que haya quedado más abajo porque había alguien.
            if (pos.getY() <= filling) {
                patch.heal(level, pos);
            }
        }
        level.playSound(null, center.atY(filling), SoundEvents.DEEPSLATE_PLACE, SoundSource.WEATHER, 2.5F, 0.5F);
        if (++filling > highest + 4) {
            finish();
        }
    }

    /** Los que estén en la grieta con las patas más abajo de ese piso pasan a estar parados encima. */
    private void lift(ServerLevel level, int floor) {
        AABB all = new AABB(center).inflate(HALF + 3.0, 0.0, HALF + 3.0).setMinY(center.getY() - DEEP - 10.0).setMaxY(highest + 2.0);
        for (Entity entity : level.getEntitiesOfClass(Entity.class, all)) {
            int[] span = columns.get(key(entity.getBlockX(), entity.getBlockZ()));
            if (span == null || entity.getY() >= floor + 1.0 || entity.getY() < span[0] - 0.5 || floor > span[1]) {
                continue;
            }
            double y = floor + 1.02;
            AABB there = entity.getBoundingBox().move(0.0, y - entity.getY(), 0.0);
            // Si arriba puso algo, o la pared se inclina, sale directo a la superficie.
            if (entity instanceof LivingEntity && !level.noCollision(entity, there)) {
                y = span[1] + 1.02;
            }
            entity.teleportTo(entity.getX(), y, entity.getZ());
            entity.resetFallDistance();
            if (entity instanceof LivingEntity) {
                entity.setDeltaMovement(entity.getDeltaMovement().x, 0.12, entity.getDeltaMovement().z);
                entity.hurtMarked = true;
            }
        }
    }

    /** Si se corta con alguien adentro, primero lo saca. */
    @Override
    protected void close(ServerLevel level) {
        for (int y = patch.isEmpty() ? highest + 1 : center.getY() - DEEP - 8; y <= highest; y++) {
            lift(level, y);
        }
    }

    /** No desaparece de golpe con gente cerca: se cierra como siempre, pero ya. */
    @Override
    protected void hurry() {
        finish();
    }

    @Override
    protected Patch leftovers() {
        return patch;
    }

    @Override
    public Look look() {
        return age < UNEASE ? Look.UNEASE : age < UNEASE + SHAKE ? Look.SHAKE : age >= OPENS + OPEN ? Look.CREAK : Look.NONE;
    }

    /** Para las pruebas: los lugares vacíos de la grieta. */
    public Set<BlockPos> hole() {
        Set<BlockPos> hole = new HashSet<>();
        digging.stream().filter(this::isInside).forEach(hole::add);
        return hole;
    }

    // ---------- guardar ----------

    @Override
    protected void write(CompoundTag tag) {
        int[] all = new int[columns.size() * 4];
        int i = 0;
        for (Map.Entry<Long, int[]> column : columns.entrySet()) {
            all[i++] = (int) (column.getKey() >> 32);
            all[i++] = column.getKey().intValue();
            all[i++] = column.getValue()[0];
            all[i++] = column.getValue()[1];
        }
        tag.putIntArray("Columns", all);
        tag.putInt("Dug", dug);
        tag.putInt("Filling", filling);
        tag.put("Patch", patch.save());
    }

    @Override
    protected void read(CompoundTag tag) {
        int[] all = tag.getIntArray("Columns");
        for (int i = 0; i + 3 < all.length; i += 4) {
            columns.put(key(all[i], all[i + 1]), new int[] {all[i + 2], all[i + 3]});
        }
        dug = tag.getInt("Dug");
        filling = tag.getInt("Filling");
        patch = Patch.load(tag.getCompound("Patch"));
        plan();
    }
}
