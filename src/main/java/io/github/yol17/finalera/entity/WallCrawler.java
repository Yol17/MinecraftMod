package io.github.yol17.finalera.entity;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;

/** Bichos que trepan paredes: caminan hasta tocarla, suben, se quedan quietos un rato y bajan caminando. */
public abstract class WallCrawler extends WildAnimal {
    /** Apoyado contra una pared: sube. */
    private boolean pushing;
    /** Cuánto falta para volver a agarrarse después de soltarse del techo. */
    private int drop;
    /** Quieto en la pared, a la espera. */
    private boolean perched;
    private boolean eager;

    protected WallCrawler(EntityType<? extends WallCrawler> type, Level level, double stride, String... actions) {
        super(type, level, stride, actions);
    }

    /** Cuánto se corre el dibujo para que las patas apoyen justo en la pared, en píxeles del modelo. */
    public abstract float press();

    /** ¿Le gusta ese lugar para empezar a trepar? */
    protected boolean likes(BlockPos pos) {
        return true;
    }

    /** Algo lo incomoda y se suelta. */
    protected boolean uneasy() {
        return false;
    }

    /** Las ganas de treparse, para no esperar. */
    public void climbSoon() {
        eager = true;
    }

    /** Lo deja agarrado donde está, para las fotos. */
    public void hang() {
        perched = true;
        setClinging(true);
    }

    /** Quieto en una pared elegida. */
    public boolean isPerched() {
        return perched;
    }

    /** El que recibe un golpe se cae. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        perched &= !hurt;
        return hurt;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    public boolean onClimbable() {
        return pushing && !perched || super.onClimbable();
    }

    /** Tiene ese lado pegado al cuerpo, a la altura a la que está, y es una pared: un escalón de un bloque no cuenta. */
    private boolean touches(Direction way) {
        BlockPos pos = blockPosition();
        double gap = way.getAxis() == Direction.Axis.X ? Math.abs(pos.getX() + 0.5 + way.getStepX() * 0.5 - getX()) : Math.abs(pos.getZ() + 0.5 + way.getStepZ() * 0.5 - getZ());
        return gap - getBbWidth() / 2.0 < 0.08 && face(pos, way) && (face(pos.above(), way) || face(pos.below(), way));
    }

    /** Aire con una cara lisa y sólida de ese lado. */
    private boolean face(BlockPos pos, Direction way) {
        BlockPos rock = pos.relative(way);
        return level().getBlockState(pos).getCollisionShape(level(), pos).isEmpty() && level().getBlockState(rock).isFaceSturdy(level(), rock, way.getOpposite());
    }

    /** La pared que toca y tiene más adelante; null si no hay ninguna. */
    private Direction wall() {
        Direction best = null;
        float least = 60.0F;
        for (Direction way : Direction.Plane.HORIZONTAL) {
            float turn = Math.abs(Mth.wrapDegrees(way.toYRot() - getYRot()));
            if (turn < least && touches(way)) {
                least = turn;
                best = way;
            }
        }
        return best;
    }

    /** Lo que lo frena mide un bloque: pasa por arriba sin ponerse vertical. */
    private boolean step() {
        return level().noCollision(this, getBoundingBox().inflate(0.1, 0.0, 0.1).move(0.0, 1.0, 0.0));
    }

    private void face(Direction way) {
        setYRot(way.toYRot());
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            // Si no, el cuerpo se dibuja torcido hasta que alcanza a la cabeza.
            if (isClinging()) {
                yBodyRot = getYRot();
                yHeadRot = getYRot();
            }
        } else {
            // Rozar la pared no alcanza: tiene que estar yendo a algún lado. Y si llegó al techo se suelta, o se queda pegado ahí para siempre.
            if (!perched && verticalCollision && !verticalCollisionBelow && !onGround()) {
                drop = 30;
            }
            drop = Math.max(0, drop - 1);
            Direction way = wall();
            pushing = horizontalCollision && zza > 0.0F && drop == 0 && (way != null || step());
            // Nunca sin gravedad si no hay una pared pegada al cuerpo; si se separó, cae ya.
            perched &= way != null && !isInWater();
            setClinging(way != null && (perched || pushing && !onGround() && !isInWater()));
            if (isClinging()) {
                face(way);
            }
        }
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    /** Como no se lastima al caer, se deja caer desde donde haga falta: si no, queda varado arriba de una columna. */
    @Override
    public int getMaxFallDistance() {
        return 16;
    }

    /** Sube por una pared y se queda ahí un rato, quieto, hasta que pasa algo. */
    protected class WallGoal extends Goal {
        private static final int REACH = 6;

        private final int chance;
        private BlockPos base;
        private Direction side;
        private double height;
        private int ticks;
        private int stay;
        /** Cuánto hace que está agarrado sin poder subir. */
        private int stuck;
        private double last;
        /** Ya se agarró una vez: si se suelta, no vuelve a empezar. */
        private boolean held;

        /** chance: uno de cada tantos ticks se le ocurre. */
        WallGoal(int chance) {
            this.chance = chance;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        private boolean wall(BlockPos pos, Direction way) {
            return level().isEmptyBlock(pos) && level().getBlockState(pos.relative(way)).isFaceSturdy(level(), pos.relative(way), way.getOpposite());
        }

        /** Cuántos bloques seguidos de pared lisa hay desde el piso. */
        private int free(BlockPos pos, Direction way) {
            int free = 0;
            while (free < REACH && wall(pos.above(free), way)) {
                free++;
            }
            return free;
        }

        @Override
        public boolean canUse() {
            if (!onGround() || isInWater() || isLow() || getTarget() != null || random.nextInt(reducedTickDelay(eager ? 10 : chance)) != 0) {
                return false;
            }
            // Mira todas las paredes de alrededor, no unas pocas al azar, y se queda con una a la que pueda llegar.
            List<Pair<BlockPos, Direction>> walls = new ArrayList<>();
            for (BlockPos pos : BlockPos.betweenClosed(blockPosition().offset(-REACH, -REACH, -REACH), blockPosition().offset(REACH, 1, REACH))) {
                if (!level().isEmptyBlock(pos) || !level().getBlockState(pos.below()).isFaceSturdy(level(), pos.below(), Direction.UP) || !likes(pos)) {
                    continue;
                }
                for (Direction way : Direction.Plane.HORIZONTAL) {
                    if (free(pos, way) >= 3) {
                        walls.add(Pair.of(pos.immutable(), way));
                    }
                }
            }
            for (int i = 0; i < 4 && !walls.isEmpty(); i++) {
                Pair<BlockPos, Direction> choice = walls.remove(random.nextInt(walls.size()));
                Path path = navigation.createPath(choice.getFirst(), 0);
                if (path != null && path.canReach() && !taken(choice.getFirst())) {
                    base = choice.getFirst();
                    side = choice.getSecond();
                    height = base.getY() + free(base, side) - 1.6;
                    return true;
                }
            }
            return false;
        }

        /** Dos en la misma columna se traban y ninguno sube. */
        private boolean taken(BlockPos pos) {
            return !level().getEntitiesOfClass(WallCrawler.class, new net.minecraft.world.phys.AABB(pos).expandTowards(0.0, REACH, 0.0), other -> other != WallCrawler.this).isEmpty();
        }

        @Override
        public boolean canContinueToUse() {
            if (stuck > 20 || ticks >= stay + 200 || getTarget() != null || hurtTime > 0 || uneasy()) {
                return false;
            }
            return held ? perched && touches(side) && !(ticks >= stay && onGround()) : ticks < 300;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private double x() {
            return base.getX() + 0.5 + side.getStepX() * (0.48 - getBbWidth() / 2.0) - getX();
        }

        private double z() {
            return base.getZ() + 0.5 + side.getStepZ() * (0.48 - getBbWidth() / 2.0) - getZ();
        }

        private double gap() {
            return x() * x() + z() * z();
        }

        private void approach() {
            navigation.moveTo(base.getX() + 0.5, base.getY(), base.getZ() + 0.5, 0.75);
        }

        @Override
        public void start() {
            ticks = 0;
            stuck = 0;
            held = false;
            stay = 500 + random.nextInt(700);
            approach();
        }

        @Override
        public void tick() {
            ticks++;
            if (!perched) {
                if (held) {
                    return;
                }
                boolean level = getY() > base.getY() - 0.02 && getY() < base.getY() + 0.5;
                if (level && touches(side) && blockPosition().getX() == base.getX() && blockPosition().getZ() == base.getZ()) {
                    navigation.stop();
                    getMoveControl().setWantedPosition(getX(), getY(), getZ(), 0.0);
                    held = true;
                    perched = true;
                    eager = false;
                    face(side);
                    setClinging(true);
                } else if (level && gap() < 0.8 || navigation.isDone() && gap() < 4.0) {
                    // El camino se da por terminado un paso antes: el último tramo va derecho, caminando hasta tocar la pared.
                    navigation.stop();
                    getMoveControl().setWantedPosition(getX() + x(), base.getY(), getZ() + z(), 0.75);
                } else if (navigation.isDone() && ticks % 20 == 0) {
                    approach();
                }
                return;
            }
            // Cuando se cansa baja caminando por la misma pared.
            boolean leaving = ticks >= stay;
            stuck = !leaving && getY() < height - 0.3 && getY() < last + 0.01 ? stuck + 1 : 0;
            last = getY();
            double up = Mth.clamp((leaving ? base.getY() - 0.1 : height) - getY(), -0.05, 0.05);
            setDeltaMovement(Mth.clamp(x() * 0.3, -0.1, 0.1), up, Mth.clamp(z() * 0.3, -0.1, 0.1));
            face(side);
        }

        @Override
        public void stop() {
            perched = false;
            setClinging(false);
            navigation.stop();
        }
    }
}
