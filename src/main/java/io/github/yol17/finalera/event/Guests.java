package io.github.yol17.finalera.event;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Los animales que trae un evento. Llevan su número: cuando termina, se van, y si el juego se cerró en el medio no quedan sueltos. */
public final class Guests {
    private static final String KEY = "FinalEraEvent";
    /** A menos de esto de un jugador no se los hace desaparecer, salvo que ya haya pasado mucho. */
    private static final double SEEN = 28.0;

    /** Nulo si ahí no entra. "pos" es donde van las patas. */
    public static <T extends Mob> T bring(ServerLevel level, EntityType<T> type, BlockPos pos, long event) {
        T animal = type.create(level);
        if (animal == null) {
            return null;
        }
        // Encima de la hojarasca o del barro suelto, si hay.
        var layer = level.getBlockState(pos).getCollisionShape(level, pos);
        animal.moveTo(pos.getX() + 0.5, pos.getY() + (layer.isEmpty() ? 0.0 : layer.max(Direction.Axis.Y)), pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
        if (!level.noCollision(animal)) {
            return null;
        }
        animal.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
        animal.getPersistentData().putLong(KEY, event);
        return level.addFreshEntity(animal) ? animal : null;
    }

    /** Un lugar en tierra a esa distancia, que no esté pegado a un jugador; o nulo. */
    public static BlockPos landing(ServerLevel level, BlockPos around, int least, int most) {
        return landing(level, around, least, most, 0.0, Math.PI * 2.0);
    }

    /** Lo mismo, pero solo de un lado: "way" es el rumbo y "wide" cuánto se abre, en radianes. */
    public static BlockPos landing(ServerLevel level, BlockPos around, int least, int most, double way, double wide) {
        for (int i = 0; i < 24; i++) {
            double angle = way + (level.random.nextDouble() - 0.5) * wide;
            double far = least + level.random.nextDouble() * (most - least);
            int x = around.getX() + (int) Math.round(Math.cos(angle) * far);
            int z = around.getZ() + (int) Math.round(Math.sin(angle) * far);
            BlockPos ground = EventGround.ground(level, x, z);
            if (ground == null || Math.abs(ground.getY() - around.getY()) > 14 || !level.getFluidState(ground.above()).isEmpty()) {
                continue;
            }
            BlockPos feet = ground.above();
            if (level.getNearestPlayer(feet.getX(), feet.getY(), feet.getZ(), 14.0, false) == null && !EventGround.isBuilt(level, ground)) {
                return feet;
            }
        }
        return null;
    }

    public static boolean isGuest(Entity entity) {
        return entity.getPersistentData().contains(KEY);
    }

    public static boolean isGuest(Entity entity, long event) {
        return isGuest(entity) && entity.getPersistentData().getLong(KEY) == event;
    }

    /** Los que trajo ese evento y siguen cargados. */
    public static List<Mob> of(ServerLevel level, long event, BlockPos center, int reach) {
        return level.getEntitiesOfClass(Mob.class, new AABB(center).inflate(reach, 64.0, reach), mob -> mob.isAlive() && isGuest(mob, event));
    }

    /** El que tiene nombre o se ganó de otra forma, se queda. */
    private static boolean stays(Entity entity) {
        return entity.hasCustomName() || entity.isPassenger() || entity.isVehicle();
    }

    /** Saca a los de eventos que ya terminaron. Los que se ven esperan a "late". */
    static void leave(ServerLevel level, long current, boolean late) {
        List<Entity> gone = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (!isGuest(entity) || isGuest(entity, current)) {
                continue;
            }
            if (stays(entity)) {
                entity.getPersistentData().remove(KEY);
                continue;
            }
            Player near = level.getNearestPlayer(entity, SEEN);
            if (late || near == null) {
                gone.add(entity);
            }
        }
        gone.forEach(Entity::discard);
    }

    private Guests() {
    }
}
