package io.github.yol17.finalera.fire;

import io.github.yol17.finalera.block.AshBlock;
import io.github.yol17.finalera.event.EventGround;
import io.github.yol17.finalera.event.Spared;
import io.github.yol17.finalera.light.HeldLight;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.ship.Interior;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.BlockEvent;

/**
 * Los incendios de un mundo. Toda llama común que toca vegetación del mod, venga de donde venga, pasa a ser parte de uno, y cada uno tiene un
 * centro, un radio y una cantidad de bloques que puede quemar. Cuando se le acaba, las llamas que quedan se apagan solas.
 */
public class Wildfires extends SavedData {
    private static final Factory<Wildfires> FACTORY = new Factory<>(Wildfires::new, Wildfires::load);
    private static final String FILE = "finalera_wildfires";
    public static final int MAX_AT_ONCE = 4;
    /** Cuántos bloques nuevos pueden prenderse en un mismo tick, entre todos los incendios. */
    private static final int MAX_PER_TICK = 8;
    /** Cuánto se recuerda un incendio sin llamas ni brasas, en ticks. */
    private static final int FORGET = 1200;

    /** Un incendio. */
    public static final class Incident {
        public final BlockPos origin;
        public final boolean natural;
        public final int limit;
        public final int radius;
        private int used;
        private long seen;
        /** Hacia dónde lo lleva el viento. Solo los de un evento del mundo: esos, además, no tocan lo construido. Ver event/DryStorm. */
        private Vec3 wind = Vec3.ZERO;
        private Spared spared;
        /** Las últimas llamas que prendieron. */
        private final ArrayDeque<BlockPos> heads = new ArrayDeque<>();

        private Incident(BlockPos origin, boolean natural, int limit, int radius, int used, long seen) {
            this.origin = origin;
            this.natural = natural;
            this.limit = limit;
            this.radius = radius;
            this.used = used;
            this.seen = seen;
        }

        public boolean covers(BlockPos pos) {
            return origin.distSqr(pos) <= radius * radius;
        }

        public boolean isOpen() {
            return used < limit;
        }

        public int used() {
            return used;
        }

        private boolean isDriven() {
            return wind != Vec3.ZERO;
        }

        /** Las últimas llamas, de la más vieja a la más nueva. */
        public List<BlockPos> heads() {
            return List.copyOf(heads);
        }

        private void head(BlockPos pos) {
            heads.addLast(pos.immutable());
            if (heads.size() > 24) {
                heads.removeFirst();
            }
        }

        /** Si a ese lugar no puede llegar. */
        private boolean avoids(ServerLevel level, BlockPos pos) {
            if (!isDriven()) {
                return false;
            }
            if (spared == null) {
                spared = Spared.of(level);
            }
            return spared.covers(pos);
        }

        /** Si eso no lo puede quemar. */
        private boolean keeps(ServerLevel level, BlockPos pos) {
            return isDriven() && EventGround.isBuilt(level, pos);
        }
    }

    private final List<Incident> fires = new ArrayList<>();
    private long lastNatural = Long.MIN_VALUE / 2;
    private long now;
    private int lit;

    public static Wildfires get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    public List<Incident> all() {
        return List.copyOf(fires);
    }

    /** Olvida todo lo que hubo. Lo usan las pruebas. */
    public void clear() {
        fires.clear();
        lit = 0;
        lastNatural = Long.MIN_VALUE / 2;
        setDirty();
    }

    /** El incendio al que pertenece ese lugar, o nulo. Mientras haya llamas o brasas preguntando, no se olvida. */
    public static Incident at(ServerLevel level, BlockPos pos) {
        Incident found = get(level).nearest(pos);
        if (found != null) {
            found.seen = level.getGameTime();
        }
        return found;
    }

    private Incident nearest(BlockPos pos) {
        Incident best = null;
        for (Incident fire : fires) {
            if (fire.covers(pos) && (best == null || fire.origin.distSqr(pos) < best.origin.distSqr(pos))) {
                best = fire;
            }
        }
        return best;
    }

    /** El que hay ahí o uno nuevo. Nulo si ya hay demasiados, o si es de un rayo y todavía no le toca. */
    private static Incident join(ServerLevel level, BlockPos pos) {
        Wildfires all = get(level);
        long time = level.getGameTime();
        all.fires.removeIf(fire -> time - fire.seen > FORGET);
        Incident here = at(level, pos);
        if (here != null) {
            return here;
        }
        if (all.fires.size() >= MAX_AT_ONCE) {
            return null;
        }
        Climate climate = Climate.of(level);
        boolean natural = isNatural(level, pos);
        if (natural && (time - all.lastNatural < climate.rest() || all.fires.stream().anyMatch(fire -> fire.natural))) {
            return null;
        }
        Incident fire = new Incident(pos.immutable(), natural, natural ? climate.natural() : climate.limit(), climate.radius(), 0, time);
        all.fires.add(fire);
        if (natural) {
            all.lastNatural = time;
        }
        all.setDirty();
        return fire;
    }

    /** De un rayo o de la lava de un volcán. */
    private static boolean isNatural(ServerLevel level, BlockPos pos) {
        if (!level.getEntitiesOfClass(LightningBolt.class, new AABB(pos).inflate(6.0)).isEmpty()) {
            return true;
        }
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, -3, -2), pos.offset(2, 1, 2))) {
            if (level.getBlockState(near).is(Blocks.LAVA)) {
                return true;
            }
        }
        return false;
    }

    /** Descuenta un bloque de lo que le queda al incendio. Falso si ya no puede, o si en este tick ya se prendió bastante. */
    static boolean take(ServerLevel level, Incident fire, BlockPos pos) {
        if (fire == null || !fire.isOpen() || !fire.covers(pos) || fire.avoids(level, pos)) {
            return false;
        }
        Wildfires all = get(level);
        if (all.now != level.getGameTime()) {
            all.now = level.getGameTime();
            all.lit = 0;
        }
        if (all.lit >= MAX_PER_TICK) {
            return false;
        }
        all.lit++;
        fire.used++;
        all.setDirty();
        return true;
    }

    // ---------- prender ----------

    /** Con la regla del fuego apagada nada se propaga ni se consume. */
    public static boolean isAllowed(ServerLevel level) {
        return level.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOFIRETICK);
    }

    /** Encendedor, rayo, lava, bola de fuego: todos ponen fuego común, y pasan por acá apenas lo ponen. */
    public static void onFire(BlockEvent.NeighborNotifyEvent event) {
        if (!event.getState().is(Blocks.FIRE) || !(event.getLevel() instanceof ServerLevel level) || !level.getBlockState(event.getPos()).is(Blocks.FIRE)) {
            return;
        }
        BlockPos pos = event.getPos();
        if (level.getBlockState(pos.below()).isFireSource(level, pos.below(), Direction.UP)) {
            return;
        }
        if (level.dimension() == Interior.LEVEL) {
            // La máquina no se quema: adentro solo hay fuego donde alguien hizo un hogar.
            level.removeBlock(pos, false);
        } else if (HeldLight.isRichAir(level) || touchesOurs(level, pos)) {
            light(level, pos);
        }
    }

    private static boolean touchesOurs(ServerLevel level, BlockPos pos) {
        for (Direction side : Direction.values()) {
            BlockState state = level.getBlockState(pos.relative(side));
            if (state.is(ModBlocks.PEAT.get()) || net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace().equals(io.github.yol17.finalera.FinalEra.MOD_ID)
                    && Fuel.of(level, pos.relative(side), side.getOpposite()) != null) {
                return true;
            }
        }
        return false;
    }

    /** Prende una llama ahí y le busca su incendio. Si no le toca ninguno, queda sola y se apaga enseguida. */
    public static boolean light(ServerLevel level, BlockPos pos) {
        BlockState flame = ModBlocks.WILDFIRE.get().at(level, pos);
        if (level.dimension() == Interior.LEVEL || !flame.canSurvive(level, pos)) {
            return false;
        }
        Incident fire = join(level, pos);
        if (fire != null) {
            fire.used++;
            get(level).setDirty();
        }
        return level.setBlock(pos, flame, Block.UPDATE_ALL);
    }

    /** Una llama más de un incendio que ya existe. */
    static boolean grow(ServerLevel level, Incident fire, BlockPos pos) {
        BlockState flame = ModBlocks.WILDFIRE.get().at(level, pos);
        if (flame.canSurvive(level, pos) && take(level, fire, pos) && level.setBlock(pos, flame, Block.UPDATE_ALL)) {
            fire.head(pos);
            return true;
        }
        return false;
    }

    // ---------- con viento: la tormenta seca ----------

    /** Empieza uno que avanza con el viento. Tiene el límite de los naturales, no quema lo construido ni llega a la máquina. Nulo si no se puede. */
    public static Incident blaze(ServerLevel level, BlockPos pos, Vec3 wind) {
        Wildfires all = get(level);
        long time = level.getGameTime();
        all.fires.removeIf(fire -> time - fire.seen > FORGET || fire.origin.equals(pos));
        BlockState flame = ModBlocks.WILDFIRE.get().at(level, pos);
        if (all.fires.size() >= MAX_AT_ONCE || !flame.canSurvive(level, pos)) {
            return null;
        }
        Climate climate = Climate.of(level);
        Incident fire = new Incident(pos.immutable(), true, climate.natural(), climate.radius(), 1, time);
        fire.wind = wind;
        all.fires.add(fire);
        all.lastNatural = time;
        all.setDirty();
        fire.head(pos);
        return level.setBlock(pos, flame, Block.UPDATE_ALL) ? fire : null;
    }

    /** El que empezó justo ahí, o nulo. */
    public Incident started(BlockPos origin) {
        return fires.stream().filter(fire -> fire.origin.equals(origin)).findFirst().orElse(null);
    }

    /** Una pavesa: salta unos bloques a favor del viento y, si cae en algo que arde, prende. */
    public static boolean ember(ServerLevel level, Incident fire, Vec3 wind) {
        if (fire.heads.isEmpty() || !fire.isOpen() || !isAllowed(level)) {
            return false;
        }
        List<BlockPos> heads = fire.heads();
        for (int i = 0; i < 8; i++) {
            BlockPos from = heads.get(level.random.nextInt(heads.size()));
            double far = 2.0 + level.random.nextDouble() * 4.0;
            int x = from.getX() + (int) Math.round(wind.x * far) + level.random.nextInt(3) - 1;
            int z = from.getZ() + (int) Math.round(wind.z * far) + level.random.nextInt(3) - 1;
            for (int y = from.getY() + 4; y >= from.getY() - 4; y--) {
                BlockPos pos = new BlockPos(x, y, z);
                if (level.isLoaded(pos) && level.isEmptyBlock(pos) && catches(level, fire, pos) > 0.3F && grow(level, fire, pos)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Cuánto deja que una llama prenda ahí lo que tiene al lado. */
    private static float catches(ServerLevel level, Incident fire, BlockPos pos) {
        float best = 0.0F;
        for (Direction side : Direction.values()) {
            Fuel fuel = Fuel.of(level, pos.relative(side), side.getOpposite());
            if (fuel != null && fuel.catches > best && !fire.keeps(level, pos.relative(side))) {
                best = fuel.catches;
            }
        }
        return best;
    }

    /** Pone la turba al rojo. */
    public static boolean smolder(ServerLevel level, BlockPos pos) {
        return level.dimension() != Interior.LEVEL && smolder(level, join(level, pos), pos);
    }

    static boolean smolder(ServerLevel level, Incident fire, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.PEAT.get()) && take(level, fire, pos)
                && level.setBlock(pos, ModBlocks.SMOLDERING_PEAT.get().defaultBlockState(), Block.UPDATE_ALL);
    }

    /** A veces el suelo que se quemó queda cubierto de ceniza, donde después vuelve a crecer algo. */
    static void scorch(ServerLevel level, BlockPos ground, float chance) {
        BlockState soil = level.getBlockState(ground);
        if (level.random.nextFloat() < chance && soil.is(BlockTags.DIRT) && !soil.is(ModBlocks.PEAT.get()) && !soil.is(ModBlocks.ASH.get())) {
            level.setBlock(ground, ModBlocks.ASH.get().defaultBlockState().setValue(AshBlock.FRESH, true), Block.UPDATE_ALL);
        }
    }

    // ---------- los turnos ----------

    /** El turno de una llama. Mira pocos lugares y siempre los mismos: lo que tarda no depende del tamaño del incendio. */
    public static void burn(ServerLevel level, BlockPos pos, int age, boolean open) {
        Climate climate = Climate.of(level);
        Incident fire = at(level, pos);
        boolean raining = level.isRaining();
        boolean source = level.getBlockState(pos.below()).isFireSource(level, pos.below(), Direction.UP);
        if (!source && raining && level.random.nextFloat() < (open ? climate.rainOut() : climate.rainOut() * 0.25F)) {
            level.removeBlock(pos, false);
            return;
        }
        boolean fed = false;
        for (Direction side : Direction.values()) {
            BlockPos beside = pos.relative(side);
            Fuel fuel = Fuel.of(level, beside, side.getOpposite());
            if (fuel == null || fire != null && fire.keeps(level, beside)) {
                continue;
            }
            fed |= fuel != Fuel.PEAT;
            float chance = fuel.burns * (0.5F + climate.speed()) * (raining ? climate.damp() : 1.0F);
            if (fire != null && fire.isOpen() && level.random.nextFloat() < chance) {
                consume(level, fire, beside, fuel);
            }
        }
        if (!level.getBlockState(pos).is(ModBlocks.WILDFIRE.get())) {
            return;
        }
        boolean spent = fire == null ? age > 4 : !fed ? age > 3 : age >= 15 && (!fire.isOpen() || level.random.nextInt(3) == 0);
        if (!source && spent) {
            level.removeBlock(pos, false);
            scorch(level, pos.below(), 0.35F);
            return;
        }
        if (fire != null && fire.isOpen()) {
            spread(level, pos, fire, climate, raining);
        }
    }

    private static void consume(ServerLevel level, Incident fire, BlockPos pos, Fuel fuel) {
        BlockState state = level.getBlockState(pos);
        switch (fuel) {
            case PEAT -> smolder(level, fire, pos);
            case LOG -> {
                if (take(level, fire, pos)) {
                    var axis = net.minecraft.world.level.block.RotatedPillarBlock.AXIS;
                    level.setBlock(pos, ModBlocks.CHARRED_LOG.get().defaultBlockState().setValue(axis, state.getValue(axis)), Block.UPDATE_ALL);
                }
            }
            default -> {
                if (!take(level, fire, pos)) {
                    return;
                }
                level.removeBlock(pos, false);
                if (fuel == Fuel.TINDER) {
                    scorch(level, pos.below(), 0.35F);
                }
                // Ya está descontado: la llama ocupa el lugar de lo que ardió.
                BlockState flame = ModBlocks.WILDFIRE.get().at(level, pos);
                if (level.random.nextInt(3) > 0 && level.isEmptyBlock(pos) && flame.canSurvive(level, pos)) {
                    level.setBlock(pos, flame, Block.UPDATE_ALL);
                }
            }
        }
    }

    private static void spread(ServerLevel level, BlockPos pos, Incident fire, Climate climate, boolean raining) {
        int wide = climate.reach() * 2 + 1;
        for (int i = 0; i < climate.tries(); i++) {
            BlockPos next = pos.offset(level.random.nextInt(wide) - climate.reach(), level.random.nextInt(4 + climate.reach()) - 1, level.random.nextInt(wide) - climate.reach());
            // Contra el viento casi no avanza.
            if (fire.isDriven() && (next.getX() - pos.getX()) * fire.wind.x + (next.getZ() - pos.getZ()) * fire.wind.z < 0.0 && level.random.nextInt(6) != 0) {
                continue;
            }
            if (!level.isLoaded(next) || !level.isEmptyBlock(next)) {
                continue;
            }
            float best = catches(level, fire, next);
            if (level.random.nextFloat() < best * climate.speed() * (raining ? climate.damp() : 1.0F)) {
                grow(level, fire, next);
            }
        }
    }

    // ---------- para los animales ----------

    /** Si hay un incendio cerca, sin buscar las llamas: casi siempre alcanza con esto para decir que no. */
    public static boolean isClose(ServerLevel level, BlockPos pos, int reach) {
        for (Incident fire : get(level).fires) {
            int far = fire.radius + reach;
            if (level.getGameTime() - fire.seen < 100 && fire.origin.distSqr(pos) < far * far) {
                return true;
            }
        }
        return false;
    }

    // ---------- guardar ----------

    private static Wildfires load(CompoundTag tag, HolderLookup.Provider registries) {
        Wildfires all = new Wildfires();
        all.lastNatural = tag.getLong("last_natural");
        for (Tag entry : tag.getList("fires", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) entry;
            Incident fire = new Incident(BlockPos.of(one.getLong("origin")), one.getBoolean("natural"), one.getInt("limit"), one.getInt("radius"), one.getInt("used"), one.getLong("seen"));
            if (one.contains("wind_x")) {
                fire.wind = new Vec3(one.getDouble("wind_x"), 0.0, one.getDouble("wind_z"));
            }
            for (long head : one.getLongArray("heads")) {
                fire.heads.add(BlockPos.of(head));
            }
            all.fires.add(fire);
        }
        return all;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLong("last_natural", lastNatural);
        ListTag list = new ListTag();
        for (Incident fire : fires) {
            CompoundTag one = new CompoundTag();
            one.putLong("origin", fire.origin.asLong());
            one.putBoolean("natural", fire.natural);
            one.putInt("limit", fire.limit);
            one.putInt("radius", fire.radius);
            one.putInt("used", fire.used);
            one.putLong("seen", fire.seen);
            if (fire.isDriven()) {
                one.putDouble("wind_x", fire.wind.x);
                one.putDouble("wind_z", fire.wind.z);
                one.putLongArray("heads", fire.heads.stream().mapToLong(BlockPos::asLong).toArray());
            }
            list.add(one);
        }
        tag.put("fires", list);
        return tag;
    }
}
