package io.github.yol17.finalera.event;

import io.github.yol17.finalera.block.AshBlock;
import io.github.yol17.finalera.fire.Fuel;
import io.github.yol17.finalera.fire.Wildfires;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.EraWeather;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/**
 * Tormenta seca e incendio. Rayos sin lluvia, y uno prende el monte del lado de donde viene el viento. El fuego es el de {@link Wildfires}, con su límite;
 * el evento solo le dice hacia dónde sopla. Todos los animales corren juntos al agua, y seguirlos es la forma de salvarse.
 */
public final class DryStorm extends WorldEvent {
    public static final int GLOOM = 500;
    /** Lo más que dura el fuego antes de dejarlo solo. */
    public static final int BLAZE = 3600;
    private static final int HERD = 12;

    private final Sky sky = new Sky();
    private Spared spared;
    private BlockPos water = BlockPos.ZERO;
    private BlockPos tinder = BlockPos.ZERO;
    /** Cuándo prendió, o -1. */
    private int lit = -1;
    private int cold;

    DryStorm() {
        super(EventKind.DRY_STORM);
    }

    /** Que no llueva ni vaya a llover. */
    @Override
    protected boolean suits(ServerLevel level, Era era) {
        long time = level.getGameTime();
        return !EraWeather.rains(era, time) && !EraWeather.rains(era, time + 2000L) && !EraWeather.rains(era, time + GLOOM + BLAZE);
    }

    @Override
    protected boolean prepare(ServerLevel level, BlockPos origin) {
        spared = Spared.of(level);
        water = EventGround.findWater(level, origin, 14, 84, 0.3);
        if (water == null) {
            return false;
        }
        Vec3 toWater = new Vec3(water.getX() - origin.getX(), 0.0, water.getZ() - origin.getZ()).normalize();
        // Un poco corrido: los animales cruzan delante del fuego, no escapan en línea con él.
        wind = toWater.yRot((level.random.nextFloat() - 0.5F) * 0.7F);
        tinder = tinder(level, origin);
        return tinder != null;
    }

    /** Un lugar donde prenda bien, a favor del viento respecto del jugador; o nulo. */
    private BlockPos tinder(ServerLevel level, BlockPos origin) {
        BlockPos best = null;
        int most = 3;
        for (int i = 0; i < 260; i++) {
            double far = 20.0 + level.random.nextDouble() * 14.0;
            double side = (level.random.nextDouble() - 0.5) * 30.0;
            BlockPos ground = EventGround.ground(level, origin.getX() - Mth.floor(wind.x * far - wind.z * side), origin.getZ() - Mth.floor(wind.z * far + wind.x * side));
            if (ground == null || Math.abs(ground.getY() - origin.getY()) > 14 || spared.covers(ground.getX(), ground.getZ(), 6.0)) {
                continue;
            }
            BlockPos flame = flame(level, ground);
            if (flame == null || EventGround.isBuiltNear(level, flame, 10, 20)) {
                continue;
            }
            int fuel = 0;
            for (BlockPos near : BlockPos.betweenClosed(flame.offset(-4, -2, -4), flame.offset(4, 3, 4))) {
                fuel += Fuel.of(level, near, Direction.UP) != null ? 1 : 0;
            }
            if (fuel > most) {
                most = fuel;
                best = flame;
            }
        }
        return best;
    }

    /** Un lugar vacío pegado a algo que arde, sobre ese suelo; o nulo. */
    private static BlockPos flame(ServerLevel level, BlockPos ground) {
        for (int y = 1; y <= 3; y++) {
            BlockPos pos = ground.above(y);
            if (level.isEmptyBlock(pos)) {
                for (Direction side : Direction.values()) {
                    Fuel fuel = Fuel.of(level, pos.relative(side), side.getOpposite());
                    if (fuel != null && fuel != Fuel.PEAT) {
                        return pos;
                    }
                }
            }
        }
        return null;
    }

    @Override
    protected void step(ServerLevel level) {
        if (spared == null || age % 100 == 0) {
            spared = Spared.of(level);
        }
        sky.tick(level);
        if (age == 1) {
            herdUp(level);
        }
        // Rayos sueltos, sin una gota.
        if (age > 120 && age < GLOOM + 1200 && level.random.nextInt(85) == 0) {
            sky.bolt(level, center, 16.0, 60.0, spared);
        }
        if (age == GLOOM && !sky.aim(level, tinder, null, spared, true)) {
            finish();
            return;
        }
        if (lit < 0) {
            BlockPos at = sky.takeFire();
            if (at != null) {
                ignite(level);
            } else if (age > GLOOM + 100) {
                finish();
            }
            return;
        }
        burn(level);
    }

    private void ignite(ServerLevel level) {
        BlockPos flame = level.isEmptyBlock(tinder) ? tinder : flame(level, tinder.below());
        if (flame == null || Wildfires.blaze(level, flame, wind) == null) {
            finish();
            return;
        }
        lit = age;
        tinder = flame;
        level.playSound(null, flame, SoundEvents.FIRECHARGE_USE, SoundSource.WEATHER, 4.0F, 0.6F);
    }

    private void burn(ServerLevel level) {
        int burning = age - lit;
        Wildfires.Incident fire = Wildfires.get(level).started(tinder);
        List<BlockPos> heads = fire == null ? List.of() : fire.heads().stream().filter(pos -> level.isLoaded(pos) && level.getBlockState(pos).is(ModBlocks.WILDFIRE.get())).toList();
        cold = heads.isEmpty() ? cold + 1 : 0;
        if (!heads.isEmpty()) {
            if (burning % 16 == 0) {
                Wildfires.ember(level, fire, wind);
            }
            // La columna de humo se acuesta con el viento: de lejos se ve de dónde viene.
            if (burning % 4 == 0) {
                BlockPos head = heads.get(level.random.nextInt(heads.size()));
                for (ServerPlayer player : around(level, REACH)) {
                    level.sendParticles(player, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, head.getX() + level.random.nextDouble(), head.getY() + 1.5 + level.random.nextDouble() * 3.0, head.getZ() + level.random.nextDouble(),
                            0, wind.x * 0.14, 0.1, wind.z * 0.14, 1.0);
                }
            }
            if (burning % 50 == 0) {
                level.playSound(null, heads.getFirst(), SoundEvents.FIRE_AMBIENT, SoundSource.WEATHER, 5.0F, 0.6F);
            }
        }
        if (cold > 160 || burning > BLAZE) {
            reward(level);
            finish();
        }
    }

    /** Si hay pocos animales, aparecen algunos más, lejos de la vista: la corrida se tiene que ver. */
    private void herdUp(ServerLevel level) {
        List<EntityType<? extends Mob>> kinds = List.of(ModEntities.DESMATODON.get(), ModEntities.IANTHASAURUS.get(), ModEntities.IANTHODON.get(), ModEntities.PETROLACOSAURUS.get(), ModEntities.OPHIACODON.get(), ModEntities.DESMATODON.get());
        int here = level.getEntitiesOfClass(PathfinderMob.class, new net.minecraft.world.phys.AABB(center).inflate(44.0, 20.0, 44.0), HerdGoal::follows).size();
        // Nacen del lado del fuego, así pasan por donde está el jugador.
        BlockPos from = center.offset(Mth.floor(-wind.x * 14.0), 0, Mth.floor(-wind.z * 14.0));
        for (int i = here; i < HERD; i++) {
            BlockPos feet = Guests.landing(level, from, 4, 24);
            if (feet != null && !spared.covers(feet)) {
                Guests.bring(level, kinds.get(i % kinds.size()), feet, number);
            }
        }
    }

    /** Brotes en la ceniza, y las bochas que tapaban las plantas a la vista. El carbón sale de los troncos quemados. */
    private void reward(ServerLevel level) {
        List<BlockPos> ash = new ArrayList<>();
        int reach = 34;
        for (int dx = -reach; dx <= reach; dx++) {
            for (int dz = -reach; dz <= reach; dz++) {
                BlockPos ground = EventGround.ground(level, tinder.getX() + dx, tinder.getZ() + dz);
                if (ground != null && level.getBlockState(ground).is(ModBlocks.ASH.get()) && level.getBlockState(ground).getValue(AshBlock.FRESH) && level.isEmptyBlock(ground.above())) {
                    ash.add(ground);
                }
            }
        }
        Collections.shuffle(ash, new java.util.Random(level.random.nextLong()));
        int fossils = Math.min(4, ash.size() / 4);
        for (int i = 0; i < ash.size(); i++) {
            BlockPos pos = ash.get(i);
            if (i < fossils) {
                level.setBlock(pos, ModBlocks.FOSSIL_NODULE.get().defaultBlockState(), Block.UPDATE_ALL);
            } else if (i % 3 == 0) {
                AshBlock.sprout(level, pos, level.random);
            }
        }
    }

    /** Todos al agua, también los cazadores, desde que huelen el humo. */
    @Override
    protected Herd herd(PathfinderMob mob) {
        if (age < GLOOM - 60 || lit >= 0 && cold > 60) {
            return null;
        }
        return new Herd(Vec3.atBottomCenterOf(water.above()), false, 1.55, true, animal -> animal.distanceToSqr(Vec3.atCenterOf(water)) < 256.0 && EventGround.isNearWater(animal, 2));
    }

    @Override
    public Look look() {
        return lit < 0 ? Look.GLOOM : Look.BLAZE;
    }

    public BlockPos refuge() {
        return water;
    }

    public BlockPos origin() {
        return tinder;
    }

    @Override
    protected void write(CompoundTag tag) {
        tag.putLong("Water", water.asLong());
        tag.putLong("Tinder", tinder.asLong());
        tag.putInt("Lit", lit);
        tag.putInt("Cold", cold);
    }

    @Override
    protected void read(CompoundTag tag) {
        water = BlockPos.of(tag.getLong("Water"));
        tinder = BlockPos.of(tag.getLong("Tinder"));
        lit = tag.getInt("Lit");
        cold = tag.getInt("Cold");
        if (lit < 0 && age >= GLOOM) {
            // Se cerró con el rayo en camino: que vuelva a avisar.
            age = GLOOM - 1;
        }
    }
}
