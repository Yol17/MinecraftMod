package io.github.yol17.finalera.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Busca un tronco, se agarra y se queda un rato arriba. Sirve para los que trepan y para los que se posan volando. */
public class TrunkGoal extends Goal {
    private static final int REST = 260;

    private final WildAnimal animal;
    private final boolean flies;
    private final int chance;
    private BlockPos trunk;
    private Direction side;
    private double height;
    private int ticks;
    private int resting;
    private boolean down;
    /** Cuánto falta para volver a mirar si hay alguien cerca. */
    private int look;

    /** chance: uno de cada tantos ticks se le ocurre solo; si lo asustan, trepa enseguida. */
    public TrunkGoal(WildAnimal animal, boolean flies, int chance) {
        this.animal = animal;
        this.flies = flies;
        this.chance = chance;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    private boolean threatened(double reach) {
        return animal.level().getNearestPlayer(animal.getX(), animal.getY(), animal.getZ(), reach, entity -> entity instanceof LivingEntity living && WildAnimal.scary(living)) != null;
    }

    @Override
    public boolean canUse() {
        if (animal.getRandom().nextInt(reducedTickDelay(chance)) != 0 && (flies || --look > 0 || !threatened(7.0))) {
            return false;
        }
        look = 5;
        Level level = animal.level();
        double best = Double.MAX_VALUE;
        trunk = null;
        int up = flies ? 5 : 1;
        for (BlockPos pos : BlockPos.betweenClosed(animal.blockPosition().offset(-8, -1, -8), animal.blockPosition().offset(8, up, 8))) {
            double distance = pos.distToCenterSqr(animal.position());
            if (distance >= best || !level.getBlockState(pos).is(BlockTags.LOGS)) {
                continue;
            }
            for (Direction way : Direction.Plane.HORIZONTAL) {
                int free = 0;
                while (free < 7 && level.getBlockState(pos.above(free)).is(BlockTags.LOGS) && level.isEmptyBlock(pos.above(free).relative(way))) {
                    free++;
                }
                if (free >= 3) {
                    best = distance;
                    trunk = pos.immutable();
                    side = way;
                    height = pos.getY() + (flies ? 1.0 : free - 1.3);
                }
            }
        }
        return trunk != null;
    }

    @Override
    public boolean canContinueToUse() {
        return trunk != null && animal.hurtTime == 0 && ticks < 900 && animal.level().getBlockState(BlockPos.containing(trunk.getX(), animal.isClinging() ? animal.getY() + 0.1 : trunk.getY(), trunk.getZ())).is(BlockTags.LOGS);
    }

    @Override
    public void start() {
        ticks = 0;
        down = false;
        resting = REST + animal.getRandom().nextInt(REST);
        approach();
    }

    private Vec3 spot() {
        double gap = 0.52 + animal.getBbWidth() / 2.0;
        return new Vec3(trunk.getX() + 0.5 + side.getStepX() * gap, flies ? height : trunk.getY(), trunk.getZ() + 0.5 + side.getStepZ() * gap);
    }

    private void approach() {
        Vec3 spot = spot();
        animal.getNavigation().moveTo(spot.x, spot.y, spot.z, flies ? 1.0 : threatened(8.0) ? 1.9 : 1.0);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        // Entre que lo deja y que el juego se entera puede pasar un tick.
        if (trunk == null) {
            return;
        }
        ticks++;
        Vec3 spot = spot();
        double x = spot.x - animal.getX();
        double z = spot.z - animal.getZ();
        if (!animal.isClinging()) {
            boolean level = Math.abs(animal.getY() - spot.y) < (flies ? 1.0 : 0.8);
            if (x * x + z * z < (flies ? 1.0 : 0.5) && level) {
                animal.getNavigation().stop();
                animal.setClinging(true);
            } else if (x * x + z * z < 6.0 && animal.getNavigation().isDone() && Math.abs(animal.getY() - spot.y) < 2.0) {
                // El camino termina a un bloque del tronco: los últimos pasos van derecho.
                animal.getMoveControl().setWantedPosition(spot.x, spot.y, spot.z, 1.2);
                if (ticks > 300) {
                    trunk = null;
                }
            } else if (animal.getNavigation().isDone()) {
                // No llegó por su cuenta: un par de intentos y lo deja.
                if (ticks % 20 == 0) {
                    approach();
                }
                if (ticks > 200) {
                    trunk = null;
                }
            }
            return;
        }
        float yaw = side.getOpposite().toYRot();
        animal.setYRot(yaw);
        animal.yBodyRot = yaw;
        animal.setYHeadRot(yaw);
        double y = 0.0;
        if (down) {
            y = -0.1;
            if (animal.onGround() || animal.getY() < trunk.getY() - 0.4) {
                trunk = null;
                return;
            }
        } else if (animal.getY() < height - 0.05) {
            y = threatened(8.0) ? 0.2 : 0.1;
        } else if (--resting <= 0 && !threatened(8.0)) {
            if (flies) {
                trunk = null;
                return;
            }
            down = true;
        } else if (flies && threatened(4.0)) {
            trunk = null;
            return;
        }
        if (resting % 90 == 60 && flies && !(animal instanceof Meganeura)) {
            animal.triggerAnim("action", "eat");
        }
        animal.setDeltaMovement(x * 0.3, y, z * 0.3);
    }

    @Override
    public void stop() {
        animal.setClinging(false);
        animal.getNavigation().stop();
        trunk = null;
    }
}
