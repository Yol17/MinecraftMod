package io.github.yol17.finalera.event;

import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.EraWeather;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Noche de los anfibios. Un coro que crece al atardecer; de noche bajan de la selva a una laguna, con los cazadores atrás, y dejan huevas en el agua. */
public final class AmphibianNight extends WorldEvent {
    public static final int CHORUS = 900;
    /** Si se larga de día con el comando, dura esto. */
    public static final int SHORT = 6000;
    public static final int MOST = 30;
    private static final int HUNTERS = 4;
    private static final int CLUMPS = 18;
    private static final String HUNTER = "FinalEraHunter";

    /** Cuánto se abre el lado de la selva del que bajan, en radianes. */
    private static final double WIDE = 1.1;

    private BlockPos pool = BlockPos.ZERO;
    /** De qué lado bajan. */
    private double way;
    private int clumps;
    private boolean dark;

    AmphibianNight() {
        super(EventKind.AMPHIBIANS);
    }

    private static int hour(ServerLevel level) {
        return (int) Math.floorMod(level.getDayTime(), 24000L);
    }

    private static boolean isNight(ServerLevel level) {
        return hour(level) > 12800 && hour(level) < 23000;
    }

    /** Al atardecer, y después de que haya llovido. */
    @Override
    protected boolean suits(ServerLevel level, Era era) {
        int hour = hour(level);
        long time = level.getGameTime();
        return hour > 11300 && hour < 12700 && (EraWeather.rains(era, time) || EraWeather.rains(era, time - 3000L) || EraWeather.rains(era, time - 6000L));
    }

    @Override
    protected boolean prepare(ServerLevel level, BlockPos origin) {
        pool = EventGround.findPool(level, origin, 10, 72, 0.6);
        if (pool == null) {
            return false;
        }
        center = pool;
        // Del lado donde haya más tierra para llegar caminando.
        int best = -1;
        double first = level.random.nextDouble() * Math.PI * 2.0;
        for (int i = 0; i < 8; i++) {
            double angle = first + i * Math.PI / 4.0;
            int dry = 0;
            for (int j = 0; j < 6; j++) {
                dry += Guests.landing(level, pool, 20, 40, angle, WIDE) != null ? 1 : 0;
            }
            if (dry > best) {
                best = dry;
                way = angle;
            }
        }
        return best > 0;
    }

    @Override
    protected void step(ServerLevel level) {
        dark |= isNight(level);
        sing(level);
        if (age < CHORUS) {
            return;
        }
        // Amanece, o se cumplió el rato si se largó de día.
        if (dark ? !isNight(level) : age > SHORT) {
            finish();
            return;
        }
        if (age % 40 == 0) {
            arrive(level);
        }
        if (age % 30 == 0) {
            spawn(level);
        }
        if (age % 100 == 50) {
            hunt(level);
        }
    }

    /** El coro: pocas voces al principio, y de noche una pared de sonido alrededor de la laguna. */
    private void sing(ServerLevel level) {
        float loud = Math.min(1.0F, age / (float) CHORUS);
        int voices = 1 + (int) (loud * 4.0F);
        if (level.random.nextInt(Math.max(2, (int) (26.0F - loud * 22.0F))) != 0) {
            return;
        }
        for (int i = 0; i < voices; i++) {
            BlockPos from = pool.offset(level.random.nextInt(37) - 18, 1, level.random.nextInt(37) - 18);
            boolean low = level.random.nextInt(4) == 0;
            level.playSound(null, from, low ? SoundEvents.FROG_LONG_JUMP : SoundEvents.FROG_AMBIENT, SoundSource.WEATHER, 1.0F + loud * 3.5F, low ? 0.5F + level.random.nextFloat() * 0.15F : 0.75F + level.random.nextFloat() * 0.75F);
        }
    }

    private List<Mob> guests(ServerLevel level) {
        return Guests.of(level, number, pool, 128);
    }

    private static boolean isHunter(Mob mob) {
        return mob.getPersistentData().getBoolean(HUNTER);
    }

    private void arrive(ServerLevel level) {
        List<Mob> guests = guests(level);
        Spared spared = Spared.of(level);
        // Siguen bajando toda la noche: cuando ya no entra ninguno más, el que lleva un rato abajo del agua, sin nadie cerca, deja su lugar.
        if (guests.size() >= MOST && clumps > 3) {
            guests.stream().filter(mob -> !isHunter(mob) && mob.isUnderWater() && !mob.hasCustomName() && level.getNearestPlayer(mob, 12.0) == null).findFirst().ifPresent(Mob::discard);
            return;
        }
        long hunters = guests.stream().filter(AmphibianNight::isHunter).count();
        // Los cazadores vienen atrás: recién cuando ya hay a quién seguir.
        boolean hunter = hunters < HUNTERS && guests.size() > 9 && age % 400 == 0;
        BlockPos from = Guests.landing(level, pool, hunter ? 30 : 20, 40, way, WIDE);
        if (from == null || spared.covers(from)) {
            return;
        }
        // En grupos, y todos de la misma parte de la selva: así se ve la procesión.
        int group = hunter ? 1 : Math.min(MOST - guests.size(), 3 + level.random.nextInt(3));
        List<EntityType<? extends Mob>> kinds = hunter ? List.of(ModEntities.CARBONODRACO.get(), ModEntities.CARBONODRACO.get(), ModEntities.PHOLIDERPETON.get())
                : List.of(ModEntities.AMPHIBAMUS.get(), ModEntities.AMPHIBAMUS.get(), ModEntities.PHLEGETHONTIA.get());
        for (int i = 0; i < group; i++) {
            BlockPos ground = i == 0 ? from.below() : EventGround.ground(level, from.getX() + level.random.nextInt(7) - 3, from.getZ() + level.random.nextInt(7) - 3);
            if (ground == null || Math.abs(ground.getY() - from.getY()) > 4 || !level.getFluidState(ground.above()).isEmpty()) {
                continue;
            }
            Mob mob = Guests.bring(level, kinds.get(level.random.nextInt(kinds.size())), ground.above(), number);
            if (mob != null && hunter) {
                mob.getPersistentData().putBoolean(HUNTER, true);
            }
        }
    }

    /** El que llegó al agua deja huevas cerca de la orilla. */
    private void spawn(ServerLevel level) {
        if (clumps >= CLUMPS) {
            return;
        }
        for (Mob mob : guests(level)) {
            if (isHunter(mob) || !mob.isInWater() || level.random.nextInt(3) != 0) {
                continue;
            }
            BlockPos water = EventGround.surfaceWater(level, mob.getBlockX() + level.random.nextInt(5) - 2, mob.getBlockZ() + level.random.nextInt(5) - 2);
            if (water != null && level.getBlockState(water).is(Blocks.WATER) && level.isEmptyBlock(water.above()) && !EventGround.isBuilt(level, water)
                    && BlockPos.findClosestMatch(water, 1, 0, near -> level.getBlockState(near).is(ModBlocks.AMPHIBIAN_EGGS.get())).isEmpty()) {
                level.setBlock(water, ModBlocks.AMPHIBIAN_EGGS.get().defaultBlockState(), Block.UPDATE_ALL);
                level.playSound(null, water, SoundEvents.FROG_LAY_SPAWN, SoundSource.WEATHER, 1.2F, 0.9F);
                clumps++;
                return;
            }
        }
    }

    private void hunt(ServerLevel level) {
        List<Mob> guests = guests(level);
        for (Mob hunter : guests) {
            if (isHunter(hunter) && hunter.getTarget() == null) {
                guests.stream().filter(prey -> !isHunter(prey) && hunter.distanceToSqr(prey) < 400.0).min(Comparator.comparingDouble(hunter::distanceToSqr)).ifPresent(hunter::setTarget);
            }
        }
    }

    /** Los que trajo el evento bajan al agua; los cazadores, cuando no persiguen a nadie. */
    @Override
    protected Herd herd(PathfinderMob mob) {
        if (!Guests.isGuest(mob, number) || mob.isInWater() && mob.distanceToSqr(Vec3.atCenterOf(pool)) < 200.0 || isHunter(mob) && mob.getTarget() != null || mob.hurtTime > 0) {
            return null;
        }
        return new Herd(Vec3.atBottomCenterOf(pool), false, isHunter(mob) ? 1.2 : 1.8, false, animal -> animal.isInWater() && animal.distanceToSqr(Vec3.atCenterOf(pool)) < 200.0 || isHunter(animal) && EventGround.isNearWater(animal, 2));
    }

    @Override
    public Look look() {
        return Look.NONE;
    }

    /** De qué lado bajan. */
    public double way() {
        return way;
    }

    public BlockPos pool() {
        return pool;
    }

    public int clumps() {
        return clumps;
    }

    @Override
    protected void write(CompoundTag tag) {
        tag.putLong("Pool", pool.asLong());
        tag.putDouble("Way", way);
        tag.putInt("Clumps", clumps);
        tag.putBoolean("Dark", dark);
    }

    @Override
    protected void read(CompoundTag tag) {
        pool = BlockPos.of(tag.getLong("Pool"));
        way = tag.getDouble("Way");
        clumps = tag.getInt("Clumps");
        dark = tag.getBoolean("Dark");
    }
}
