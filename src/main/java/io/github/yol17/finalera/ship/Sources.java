package io.github.yol17.finalera.ship;

import net.minecraft.network.chat.Component;
import io.github.yol17.finalera.registry.ModArmor;
import io.github.yol17.finalera.item.SetArmorItem;
import io.github.yol17.finalera.block.entity.RiftCellBlockEntity;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.Source;
import io.github.yol17.finalera.network.CellStormPayload;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

/** Los lugares donde se cargan las celdas: uno por época, cerca de donde cayó la máquina, y siempre el mismo. */
public class Sources extends SavedData {
    private static final Factory<Sources> FACTORY = new Factory<>(Sources::new, Sources::load);
    /** Con uno a esta distancia alcanza. */
    private static final int REACH = 600;
    /** Qué tan cerca del foco tiene que estar la celda. */
    public static final int CLOSE = 11;
    private static final int RADIUS = 15;
    /** Hasta dónde buscan los rayos al que no está protegido. */
    private static final double DEADLY = 18.0;
    /** Con alguien a esta distancia empiezan los rayos, y lo que tarda en caer el primero. */
    public static final double WAKE = 48.0;
    public static final int WARNING = 60;
    private static final Map<ServerLevel, Map<BlockPos, Integer>> AWAKE = new java.util.WeakHashMap<>();
    private static final Map<java.util.UUID, CellStormPayload> TOLD = new HashMap<>();
    private final Map<Era, List<BlockPos>> places = new EnumMap<>(Era.class);
    /** Los que se están por armar, mientras se genera el terreno. */
    private final Map<Era, BlockPos> planned = new HashMap<>();

    public static Sources get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "finalera_sources");
    }

    /** El más cercano a ese lugar, o nulo. */
    public BlockPos near(Era era, BlockPos pos, int reach) {
        BlockPos best = null;
        for (BlockPos place : places.getOrDefault(era, List.of())) {
            double distance = Math.hypot(place.getX() - pos.getX(), place.getZ() - pos.getZ());
            if (distance <= reach && (best == null || distance < Math.hypot(best.getX() - pos.getX(), best.getZ() - pos.getZ()))) {
                best = place;
            }
        }
        return best;
    }

    /** Si hay una fuente al alcance de una celda puesta ahí. */
    public static Source at(ServerLevel level, BlockPos pos) {
        Era era = Era.of(level.dimension());
        BlockPos focus = era == null ? null : get(level.getServer()).near(era, pos, CLOSE);
        return focus == null || Math.abs(focus.getY() - pos.getY()) > 14 ? null : Source.of(era);
    }

    // ---------- elegir el lugar y armarlo ----------

    /** Un lugar seco del mismo bioma, a unos minutos de caminata de la máquina. */
    private static BlockPos plan(ServerLevel level, Era era, BlockPos ship) {
        double first = new Random(ship.asLong() ^ era.millions).nextDouble() * Math.PI * 2.0;
        for (int distance : new int[] {130, 160, 100, 200, 250, 320}) {
            for (int i = 0; i < 12; i++) {
                double angle = first + i * Math.PI / 6.0;
                BlockPos spot = ship.offset((int) (Math.cos(angle) * distance), 0, (int) (Math.sin(angle) * distance));
                if (RiftTravel.isDry(level, spot, era)) {
                    return spot;
                }
            }
        }
        return ship.offset((int) (Math.cos(first) * 120.0), 0, (int) (Math.sin(first) * 120.0));
    }

    /** Se asegura de que haya uno. Falso si todavía falta generar el terreno. */
    public boolean ensure(ServerLevel level, Era era, BlockPos ship) {
        if (near(era, ship, REACH) != null) {
            return true;
        }
        BlockPos spot = planned.computeIfAbsent(era, any -> plan(level, era, ship));
        Landing.load(level, spot);
        if (!Landing.isLoaded(level, spot)) {
            return false;
        }
        planned.remove(era);
        BlockPos base = Landing.find(level, spot, RADIUS - 3, null);
        BlockPos focus = build(level, base, era);
        places.computeIfAbsent(era, any -> new ArrayList<>()).add(focus);
        setDirty();
        return true;
    }

    public BlockPos planned(Era era) {
        return planned.get(era);
    }

    /** Devuelve el foco. */
    private static BlockPos build(ServerLevel level, BlockPos base, Era era) {
        Set<BlockPos> columns = new HashSet<>();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int z = -RADIUS; z <= RADIUS; z++) {
                if (x * x + z * z <= RADIUS * RADIUS) {
                    columns.add(new BlockPos(x, 0, z));
                }
            }
        }
        Landing.shoo(level, new Bubble(base, RADIUS));
        BlockState soil = Landing.level(level, base, columns, 20);
        Random random = new Random(base.asLong());
        Source source = Source.of(era);
        for (BlockPos column : columns) {
            int x = column.getX();
            int z = column.getZ();
            double r = Math.hypot(x, z);
            double angle = Math.atan2(z, x);
            BlockPos foot = base.offset(x, 0, z);
            switch (source) {
                case STORM -> {
                    double top = r < 2.2 ? 9.0 : 9.0 * Math.pow(Math.max(0.0, 1.0 - (r - 2.0) / 12.5), 0.85) + Math.sin(angle * 5.0 + r) * 0.8;
                    pile(level, foot, (int) Math.round(top), () -> pick(random, Blocks.STONE, Blocks.STONE, Blocks.COBBLESTONE, Blocks.DEEPSLATE, Blocks.BLACKSTONE));
                }
                case VOLCANO -> {
                    if (r < 3.6) {
                        pile(level, foot, 8, () -> Blocks.BASALT);
                        put(level, foot.above(8), Blocks.LAVA);
                    } else {
                        double top = 12.0 * (1.0 - (r - 3.6) / 11.6) + Math.sin(angle * 4.0) * 0.6 * Math.min(1.0, r - 3.6);
                        pile(level, foot, Math.max(r < 5.0 ? 10 : 0, (int) Math.round(top)), () -> pick(random, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT, ModBlocks.ASH.get(), r < 7.0 ? Blocks.MAGMA_BLOCK : ModBlocks.ASH.get()));
                    }
                }
                case FISSURE -> {
                    double side = Math.abs(z - 1.6 * Math.sin(x * 0.45));
                    double wide = 2.2 * Math.sqrt(Math.max(0.0, 1.0 - x * x / 150.0));
                    if (side < wide) {
                        put(level, foot.below(3), Blocks.BASALT);
                        put(level, foot.below(2), Blocks.LAVA);
                        put(level, foot.below(1), Blocks.LAVA);
                    } else if (r < 14.0) {
                        put(level, foot.below(3), Blocks.BASALT);
                        put(level, foot.below(2), Blocks.BASALT);
                        put(level, foot.below(1), pick(random, Blocks.BASALT, Blocks.BLACKSTONE, side < wide + 1.5 ? Blocks.MAGMA_BLOCK : Blocks.SMOOTH_BASALT));
                        pile(level, foot, (int) Math.round(2.6 - Math.abs(side - wide - 2.5) * 0.9), () -> pick(random, Blocks.BASALT, Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT));
                    }
                }
                case FIRE -> {
                    if (r < 13.0 + Math.sin(angle * 6.0)) {
                        boolean crack = Math.abs(Math.sin(angle * 2.5 + r * 0.35)) < 0.22 || r < 2.0;
                        Block ground = era == Era.QUEMADO ? pick(random, Blocks.COAL_BLOCK, Blocks.BLACKSTONE, ModBlocks.ASH.get()) : pick(random, Blocks.BROWN_TERRACOTTA, Blocks.BLACKSTONE, Blocks.COARSE_DIRT);
                        put(level, foot.below(), crack ? Blocks.MAGMA_BLOCK : ground);
                        if (!crack && r > 4.0 && random.nextInt(9) == 0) {
                            put(level, foot, ground);
                        }
                    }
                }
                case GEYSER -> {
                    int step = r < 13.0 + Math.sin(angle * 5.0) ? 4 - (int) (r / 3.3) : 0;
                    if (r < 1.6) {
                        pile(level, foot, 3, () -> Blocks.CALCITE);
                        put(level, foot.above(3), Blocks.WATER);
                    } else if (step > 0) {
                        pile(level, foot, step, () -> pick(random, Blocks.CALCITE, Blocks.CALCITE, Blocks.DRIPSTONE_BLOCK, Blocks.WHITE_TERRACOTTA));
                    }
                }
                case AURORA -> {
                    double hill = 5.0 * Math.sin(Math.PI * Math.clamp((r - 7.5) / 7.0, 0.0, 1.0)) + Math.sin(angle * 5.0) * 0.8;
                    // Dos entradas, para no tener que trepar.
                    if (r < 7.5 || Math.abs(z) < 2 && r < 14.0) {
                        put(level, foot.below(), r < 2.5 ? Blocks.SEA_LANTERN : pick(random, Blocks.PACKED_ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE));
                    } else {
                        pile(level, foot, (int) Math.round(hill), () -> pick(random, Blocks.SNOW_BLOCK, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE));
                    }
                }
                case DUST -> {
                    if (r < 3.5) {
                        put(level, foot.below(), Blocks.SMOOTH_RED_SANDSTONE);
                    } else {
                        double dune = (1.0 + Math.sin(angle * 3.0 + r * 0.9)) * 1.4 * Math.min(1.0, (RADIUS - r) / 3.0);
                        pile(level, foot, (int) Math.round(dune), () -> r < 9.0 ? Blocks.RED_SANDSTONE : Blocks.SANDSTONE);
                    }
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            double angle = i * Math.PI / 3.0 + 0.4;
            if (source == Source.AURORA) {
                pile(level, base.offset((int) Math.round(Math.cos(angle) * 6.0), 0, (int) Math.round(Math.sin(angle) * 6.0)), 4 + i % 3, () -> Blocks.BLUE_ICE);
            } else if (source == Source.STORM) {
                // Troncos partidos por los rayos.
                BlockPos foot = base.offset((int) Math.round(Math.cos(angle) * 8.0), 0, (int) Math.round(Math.sin(angle) * 8.0));
                int ground = 0;
                while (ground < 12 && !level.isEmptyBlock(foot.above(ground))) {
                    ground++;
                }
                pile(level, foot.above(ground), 3 + i % 3, () -> ModBlocks.CHARRED_LOG.get());
            }
        }
        if (source == Source.STORM) {
            // La punta, vitrificada de tantos rayos.
            for (int i = 0; i < 9; i++) {
                put(level, base.offset(i % 3 - 1, 8, i / 3 - 1), i % 2 == 0 ? Blocks.TINTED_GLASS : Blocks.BLACKSTONE);
            }
        }
        return base.above(switch (source) {
            case STORM -> 9;
            case VOLCANO -> 9;
            case GEYSER -> 4;
            default -> 0;
        });
    }

    private static Block pick(Random random, Block... blocks) {
        return blocks[random.nextInt(blocks.length)];
    }

    private static void pile(ServerLevel level, BlockPos foot, int height, java.util.function.Supplier<Block> what) {
        for (int y = 0; y < height; y++) {
            put(level, foot.above(y), what.get());
        }
    }

    private static void put(ServerLevel level, BlockPos pos, Block block) {
        level.setBlock(pos, block.defaultBlockState(), Voyage.QUIET);
    }

    // ---------- lo que pasa ahí ----------

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int time = server.getTickCount();
        Sources sources = get(server);
        if (time % 20 == 0) {
            Fleet fleet = Fleet.get(server);
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                GlobalPos ship = fleet.of(player.getUUID());
                Era era = ship == null ? null : Era.of(ship.dimension());
                if (era != null && server.getLevel(ship.dimension()) != null) {
                    sources.ensure(server.getLevel(ship.dimension()), era, ship.pos());
                }
            }
        }
        sources.places.forEach((era, spots) -> {
            ServerLevel level = server.getLevel(era.dimension);
            if (level != null) {
                for (BlockPos focus : spots) {
                    List<ServerPlayer> watchers = level.players().stream().filter(player -> player.distanceToSqr(Vec3.atCenterOf(focus)) < 260.0 * 260.0).toList();
                    if (!watchers.isEmpty()) {
                        stir(level, Source.of(era), focus, time, watchers);
                    }
                }
            }
        });
        if (time % 10 == 0) {
            sources.tell(server, time);
        }
    }

    /** Un paso de la tormenta del cerro. Duerme hasta que llega alguien: entonces se oscurece, truena y a los tres segundos empiezan los rayos. Dice si ahora toca uno. */
    public static boolean storm(ServerLevel level, BlockPos focus, boolean near) {
        Map<BlockPos, Integer> storms = AWAKE.computeIfAbsent(level, any -> new HashMap<>());
        if (!near) {
            storms.remove(focus);
            return false;
        }
        int since = storms.merge(focus, 1, Integer::sum);
        if (since == 1 || since == 34) {
            level.playSound(null, focus.above(20), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, since == 1 ? 3.0F : 4.0F, since == 1 ? 0.5F : 0.65F);
        }
        return since >= WARNING && (since - WARNING) % 70 == 0;
    }

    public static boolean isAwake(ServerLevel level, BlockPos focus) {
        return AWAKE.getOrDefault(level, Map.of()).containsKey(focus);
    }

    /** Le cuenta a cada uno qué cerro tiene a la vista, para que vea la nube. */
    private void tell(MinecraftServer server, int time) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Era era = Era.of(player.level().dimension());
            BlockPos focus = era == null || Source.of(era) != Source.STORM ? null : near(era, player.blockPosition(), 1400);
            CellStormPayload now = new CellStormPayload(focus != null, focus == null ? BlockPos.ZERO : focus, focus != null && isAwake(player.serverLevel(), focus));
            CellStormPayload told = TOLD.get(player.getUUID());
            // Cada tanto se repite, por si cambió de mundo en el medio.
            if ((!now.equals(told) || now.here() && time % 200 == 0) && (told != null || now.here()) && player.connection != null && player.connection.hasChannel(CellStormPayload.TYPE)) {
                PacketDistributor.sendToPlayer(player, now);
                TOLD.put(player.getUUID(), now);
            }
        }
    }

    private static void stir(ServerLevel level, Source source, BlockPos focus, int time, List<ServerPlayer> watchers) {
        RandomSource random = level.random;
        double x = focus.getX() + 0.5;
        double y = focus.getY();
        double z = focus.getZ() + 0.5;
        switch (source) {
            case STORM -> {
                boolean near = watchers.stream().anyMatch(player -> Math.hypot(player.getX() - x, player.getZ() - z) < WAKE);
                if (storm(level, focus, near)) {
                    strike(level, focus);
                }
                if (time % 30 == 0) {
                    for (ServerPlayer player : watchers) {
                        if (!player.isCreative() && !player.isSpectator() && isUnsafe(focus, player)) {
                            punish(level, focus, player);
                        }
                    }
                }
            }
            case VOLCANO, FISSURE -> {
                boolean volcano = source == Source.VOLCANO;
                if (time % 4 == 0) {
                    spray(level, watchers, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, x, y + 1.0, z, 0, (random.nextDouble() - 0.5) * 0.03, 0.12, (random.nextDouble() - 0.5) * 0.03, 1.0);
                }
                if (time % 8 == 0) {
                    spray(level, watchers, ParticleTypes.LAVA, x, y + 0.5, z, 4, volcano ? 2.0 : 8.0, 0.2, 1.0, 0.0);
                }
                if (time % 160 == 0) {
                    level.playSound(null, focus, SoundEvents.LAVA_AMBIENT, SoundSource.BLOCKS, 3.0F, 0.5F);
                }
            }
            case FIRE -> {
                if (time % 3 == 0) {
                    double angle = random.nextDouble() * Math.PI * 2.0;
                    double far = random.nextDouble() * 11.0;
                    double px = x + Math.cos(angle) * far;
                    double pz = z + Math.sin(angle) * far;
                    spray(level, watchers, ParticleTypes.FLAME, px, y + 0.1, pz, 5, 0.2, 0.4, 0.2, 0.01);
                    spray(level, watchers, ParticleTypes.CAMPFIRE_COSY_SMOKE, px, y + 0.8, pz, 0, 0.0, 0.07, 0.0, 1.0);
                }
                if (time % 60 == 0) {
                    level.playSound(null, focus, SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 2.0F, 0.7F);
                }
            }
            case GEYSER -> geyser(level, focus, time, watchers);
            case AURORA -> {
                if (time % 2 == 0) {
                    double t = time * 0.02;
                    double along = random.nextDouble() * 24.0 - 12.0;
                    double height = 5.0 + random.nextDouble() * 9.0;
                    float mix = (float) ((height - 5.0) / 9.0);
                    spray(level, watchers, new DustParticleOptions(new Vector3f(0.25F + 0.45F * mix, 1.0F - 0.6F * mix, 0.6F + 0.3F * mix), 3.0F), x + along, y + height,
                            z + Math.sin(along * 0.4 + t) * 4.0, 2, 0.3, 1.2, 0.3, 0.0);
                    spray(level, watchers, ParticleTypes.END_ROD, x + random.nextDouble() * 12.0 - 6.0, y + 0.3, z + random.nextDouble() * 12.0 - 6.0, 0, 0.0, 0.05, 0.0, 1.0);
                }
                if (time % 90 == 0) {
                    level.playSound(null, focus, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 2.5F, 0.6F);
                }
            }
            case DUST -> {
                ParticleOptions sand = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_SAND.defaultBlockState());
                for (int i = 0; i < 5; i++) {
                    double height = random.nextDouble() * 18.0;
                    double wide = 1.2 + height * 0.28;
                    double angle = time * 0.35 + height * 0.5 + i * 1.3;
                    double px = x + Math.cos(angle) * wide;
                    double pz = z + Math.sin(angle) * wide;
                    spray(level, watchers, sand, px, y + height, pz, 2, 0.2, 0.3, 0.2, 0.0);
                    spray(level, watchers, new DustParticleOptions(new Vector3f(0.84F, 0.62F, 0.4F), 3.0F), px, y + height, pz, 1, 0.3, 0.4, 0.3, 0.0);
                }
                for (LivingEntity caught : level.getEntitiesOfClass(LivingEntity.class, new AABB(focus).inflate(2.0, 8.0, 2.0))) {
                    caught.push(Math.cos(time * 0.35) * 0.06, 0.09, Math.sin(time * 0.35) * 0.06);
                    caught.resetFallDistance();
                    caught.hurtMarked = true;
                }
                if (time % 50 == 0) {
                    level.playSound(null, focus, SoundEvents.ELYTRA_FLYING, SoundSource.BLOCKS, 0.7F, 0.6F);
                }
            }
        }
    }

    /** Ocho segundos quieto y dos de chorro. Quema y levanta por el aire. */
    private static void geyser(ServerLevel level, BlockPos focus, int time, List<ServerPlayer> watchers) {
        int moment = time % 200;
        double x = focus.getX() + 0.5;
        double z = focus.getZ() + 0.5;
        if (moment % 5 == 0) {
            spray(level, watchers, ParticleTypes.CAMPFIRE_COSY_SMOKE, x, focus.getY() + 0.2, z, 0, 0.0, 0.06, 0.0, 1.0);
        }
        if (moment < 160) {
            return;
        }
        if (moment == 160) {
            level.playSound(null, focus, SoundEvents.GENERIC_EXTINGUISH_FIRE, SoundSource.BLOCKS, 3.0F, 0.5F);
        }
        for (int i = 0; i < 6; i++) {
            double height = level.random.nextDouble() * 14.0;
            spray(level, watchers, ParticleTypes.CLOUD, x, focus.getY() + height, z, 2, 0.2 + height * 0.05, 0.4, 0.2 + height * 0.05, 0.02);
            spray(level, watchers, ParticleTypes.SPLASH, x, focus.getY() + height, z, 5, 0.5, 0.4, 0.5, 0.1);
        }
        for (LivingEntity caught : level.getEntitiesOfClass(LivingEntity.class, new AABB(focus).inflate(1.2, 0.0, 1.2).expandTowards(0.0, 8.0, 0.0))) {
            caught.push(0.0, 0.25, 0.0);
            caught.hurtMarked = true;
            if (moment % 10 == 0) {
                caught.hurt(level.damageSources().hotFloor(), 2.0F);
            }
        }
    }

    /** Pisa el cerro sin el juego completo de quitina. La zona es más ancha que el alcance de una celda: no se puede apoyar desde afuera. */
    public static boolean isUnsafe(BlockPos focus, LivingEntity entity) {
        return Math.hypot(entity.getX() - focus.getX() - 0.5, entity.getZ() - focus.getZ() - 0.5) < DEADLY && Math.abs(entity.getY() - focus.getY()) < 30.0
                && !SetArmorItem.wears(entity, ModArmor.CHITIN);
    }

    /** El rayo lo busca a él y lo tira para afuera. Al que insiste, lo mata. */
    public static void punish(ServerLevel level, BlockPos focus, LivingEntity entity) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        bolt.moveTo(entity.position());
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
        entity.hurt(level.damageSources().lightningBolt(), 14.0F);
        Vec3 out = new Vec3(entity.getX() - focus.getX() - 0.5, 0.0, entity.getZ() - focus.getZ() - 0.5).normalize();
        entity.setDeltaMovement(out.x * 1.3, 0.45, out.z * 1.3);
        entity.hurtMarked = true;
        if (entity instanceof ServerPlayer player) {
            player.displayClientMessage(Component.translatable("message.finalera.storm_warning"), true);
        }
    }

    /** Un rayo. Casi siempre busca las celdas que haya puestas, así que conviene no estar al lado. */
    public static void strike(ServerLevel level, BlockPos focus) {
        List<BlockPos> cells = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(focus.offset(-CLOSE, -10, -CLOSE), focus.offset(CLOSE, 6, CLOSE))) {
            if (level.getBlockState(pos).is(ModBlocks.RIFT_CELL.get()) && at(level, pos) == Source.STORM) {
                cells.add(pos.immutable());
            }
        }
        boolean hit = !cells.isEmpty() && level.random.nextInt(4) != 0;
        BlockPos target = hit ? cells.get(level.random.nextInt(cells.size())) : focus.offset(level.random.nextInt(5) - 2, 0, level.random.nextInt(5) - 2);
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        bolt.moveTo(Vec3.atBottomCenterOf(target));
        // Solo la luz y el ruido: el fuego se llevaría puesto el bosque.
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
        for (LivingEntity close : level.getEntitiesOfClass(LivingEntity.class, new AABB(target).inflate(2.5))) {
            close.hurt(level.damageSources().lightningBolt(), 5.0F);
        }
        if (hit && level.getBlockEntity(target) instanceof RiftCellBlockEntity cell) {
            cell.receive(7, Source.STORM.limit);
        }
    }

    /** Se ven desde lejos: así se encuentra el lugar. */
    private static void spray(ServerLevel level, List<ServerPlayer> watchers, ParticleOptions kind, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
        watchers.forEach(player -> level.sendParticles(player, kind, true, x, y, z, count, dx, dy, dz, speed));
    }

    private static Sources load(CompoundTag tag, HolderLookup.Provider registries) {
        Sources sources = new Sources();
        for (Era era : Era.values()) {
            for (long spot : tag.getLongArray(String.valueOf(era.millions))) {
                sources.places.computeIfAbsent(era, any -> new ArrayList<>()).add(BlockPos.of(spot));
            }
        }
        return sources;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        places.forEach((era, spots) -> tag.putLongArray(String.valueOf(era.millions), spots.stream().mapToLong(BlockPos::asLong).toArray()));
        return tag;
    }
}
