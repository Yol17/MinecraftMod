package io.github.yol17.finalera.event;

import io.github.yol17.finalera.entity.Ophiacodon;
import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.EraWeather;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Último charco. Con la sequía van todos al mismo lugar y toman agua sin pelearse, hasta que llega un cazador grande y se arma el desbande. */
public final class LastPool extends WorldEvent {
    public static final int GATHER = 1500;
    public static final int DRINK = 2600;
    /** Lo que tarda en mostrarse el cazador antes de que escapen, y lo que dura la corrida. */
    public static final int PROWL = 500;
    public static final int STAMPEDE = 700;
    private static final int HERD = 16;
    private static final String HUNTER = "FinalEraHunter";

    private BlockPos pool = BlockPos.ZERO;
    /** Cuándo llegó el cazador y cuándo escaparon, o -1. */
    private int prowl = -1;
    private int panic = -1;

    LastPool() {
        super(EventKind.LAST_POOL);
    }

    @Override
    protected boolean suits(ServerLevel level, Era era) {
        long hour = Math.floorMod(level.getDayTime(), 24000L);
        return hour > 500 && hour < 7000 && !EraWeather.rains(era, level.getGameTime()) && !EraWeather.rains(era, level.getGameTime() + 4000L);
    }

    @Override
    protected boolean prepare(ServerLevel level, BlockPos origin) {
        pool = EventGround.findWater(level, origin, 16, 84, 0.45);
        if (pool == null) {
            return false;
        }
        center = pool;
        return true;
    }

    private static boolean isHunter(PathfinderMob mob) {
        return mob.getPersistentData().getBoolean(HUNTER);
    }

    @Override
    protected void step(ServerLevel level) {
        if (age < GATHER && age % 60 == 1) {
            gather(level);
        }
        if (prowl < 0 && age >= GATHER + DRINK) {
            prowl(level);
        }
        if (prowl >= 0 && panic < 0) {
            Mob hunter = hunter(level);
            // Apenas está cerca de la orilla, o si no pudo llegar.
            if (hunter != null && hunter.distanceToSqr(Vec3.atCenterOf(pool)) < 340.0 || age - prowl > PROWL) {
                scatter(level, hunter);
            }
        }
        if (panic >= 0) {
            if ((age - panic) % 40 == 10) {
                chase(level);
            }
            if (age - panic > STAMPEDE) {
                finish();
            }
        }
    }

    /** Llegan de a poco y de todos lados: el camino se reconoce porque se los ve ir. */
    private void gather(ServerLevel level) {
        List<EntityType<? extends Mob>> kinds = List.of(ModEntities.DESMATODON.get(), ModEntities.IANTHASAURUS.get(), ModEntities.PETROLACOSAURUS.get(), ModEntities.DESMATODON.get(),
                ModEntities.IANTHODON.get(), ModEntities.LIMNOSCELIS.get(), ModEntities.PETROLACOSAURUS.get(), ModEntities.ARTHROPLEURA.get());
        int here = Guests.of(level, number, pool, 96).size();
        Spared spared = Spared.of(level);
        for (int i = 0; i < 2 && here + i < HERD; i++) {
            BlockPos feet = Guests.landing(level, pool, 26, 52);
            if (feet != null && !spared.covers(feet)) {
                Guests.bring(level, kinds.get((here + i) % kinds.size()), feet, number);
            }
        }
    }

    private Mob hunter(ServerLevel level) {
        return Guests.of(level, number, pool, 112).stream().filter(mob -> mob instanceof PathfinderMob path && isHunter(path)).findFirst().orElse(null);
    }

    private void prowl(ServerLevel level) {
        prowl = age;
        for (int i = 0; i < 6; i++) {
            BlockPos feet = Guests.landing(level, pool, 28, 44);
            Ophiacodon hunter = feet == null ? null : Guests.bring(level, ModEntities.OPHIACODON.get(), feet, number);
            if (hunter != null) {
                hunter.makeHuge();
                hunter.getPersistentData().putBoolean(HUNTER, true);
                level.playSound(null, feet, SoundEvents.RAVAGER_AMBIENT, SoundSource.WEATHER, 3.0F, 0.6F);
                return;
            }
        }
    }

    private void scatter(ServerLevel level, Mob hunter) {
        panic = age;
        BlockPos from = hunter == null ? pool : hunter.blockPosition();
        level.playSound(null, from, SoundEvents.RAVAGER_ROAR, SoundSource.WEATHER, 4.0F, 0.7F);
        for (Mob mob : Guests.of(level, number, pool, 64)) {
            mob.playAmbientSound();
        }
        chase(level);
    }

    /** Va al que tenga más cerca, sea animal o jugador. */
    private void chase(ServerLevel level) {
        Mob hunter = hunter(level);
        if (hunter == null || hunter.getTarget() != null) {
            return;
        }
        LivingEntity prey = null;
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(hunter.blockPosition()).inflate(26.0, 8.0, 26.0), LivingEntity::isAlive)) {
            boolean fits = near instanceof Player player ? !player.isCreative() && !player.isSpectator() : near != hunter && near instanceof PathfinderMob mob && HerdGoal.follows(mob);
            if (fits && (prey == null || hunter.distanceToSqr(near) < hunter.distanceToSqr(prey))) {
                prey = near;
            }
        }
        if (prey != null) {
            hunter.setTarget(prey);
        }
    }

    @Override
    protected Herd herd(PathfinderMob mob) {
        if (isHunter(mob)) {
            return panic >= 0 ? null : new Herd(Vec3.atBottomCenterOf(pool), false, 1.25, true, animal -> false);
        }
        if (panic >= 0) {
            return new Herd(Vec3.atBottomCenterOf(pool), true, 1.7, true, animal -> animal.distanceToSqr(Vec3.atCenterOf(pool)) > 2500.0);
        }
        return new Herd(Vec3.atBottomCenterOf(pool.above()), false, 1.1, true, animal -> animal.distanceToSqr(Vec3.atCenterOf(pool)) < 400.0 && EventGround.isNearWater(animal, 1));
    }

    @Override
    public Look look() {
        return Look.DROUGHT;
    }

    public BlockPos pool() {
        return pool;
    }

    public boolean isScattered() {
        return panic >= 0;
    }

    @Override
    protected void write(CompoundTag tag) {
        tag.putLong("Pool", pool.asLong());
        tag.putInt("Prowl", prowl);
        tag.putInt("Panic", panic);
    }

    @Override
    protected void read(CompoundTag tag) {
        pool = BlockPos.of(tag.getLong("Pool"));
        prowl = tag.getInt("Prowl");
        panic = tag.getInt("Panic");
    }
}
