package io.github.yol17.finalera.event;

import io.github.yol17.finalera.gas.PlayerBuilt;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.titan.Titan;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Lo que cae de arriba: rayos, ramas y piedras. Todo avisa antes, y nada busca al jugador ni rompe lo construido. */
final class Sky {
    /** Cuánto antes chispea el suelo donde va a caer un rayo, en ticks. */
    static final int SPARKS = 32;
    /** Cuánto antes crujen las ramas o cae polvo. */
    static final int CREAK = 24;
    private static final float BOLT = 9.0F;

    /** Algo que va a caer. "tree" es la base del árbol al que le pega el rayo, o nulo. */
    private record Drop(BlockPos from, BlockPos ground, BlockPos tree, BlockState block, int at, boolean fire) {
    }

    /** Cuántos árboles quema una misma tormenta, como mucho. */
    private static final int MOST_TREES = 10;
    /** Cuántos ya quemó. */
    int trees;
    private final List<Drop> coming = new ArrayList<>();
    private int time;

    int waiting() {
        return coming.size();
    }

    /** Hace caer lo que ya avisó bastante. */
    void tick(ServerLevel level) {
        time++;
        for (Drop drop : List.copyOf(coming)) {
            if (time < drop.at) {
                if (time % 3 == 0) {
                    warn(level, drop);
                }
                continue;
            }
            coming.remove(drop);
            if (!level.isLoaded(drop.ground)) {
                continue;
            }
            if (drop.block == null) {
                strike(level, drop);
            } else {
                fall(level, drop.from, drop.block);
            }
        }
    }

    private static void warn(ServerLevel level, Drop drop) {
        if (drop.block == null) {
            show(level, ParticleTypes.ELECTRIC_SPARK, Vec3.atBottomCenterOf(drop.ground).add(0.0, 0.3, 0.0), 7, 0.35, 0.25);
        } else {
            show(level, new BlockParticleOption(ParticleTypes.FALLING_DUST, drop.block), Vec3.atCenterOf(drop.from), 4, 0.35, 0.0);
            show(level, new BlockParticleOption(ParticleTypes.BLOCK, drop.block), Vec3.atBottomCenterOf(drop.ground).add(0.0, 0.1, 0.0), 2, 0.3, 0.0);
        }
    }

    /** Partículas que se ven aunque estén lejos. */
    static void show(ServerLevel level, ParticleOptions kind, Vec3 at, int count, double spread, double speed) {
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(at) < 96.0 * 96.0) {
                level.sendParticles(player, kind, true, at.x, at.y, at.z, count, spread, spread * 0.5, spread, speed);
            }
        }
    }

    // ---------- rayos ----------

    /**
     * Prepara un rayo en un lugar cualquiera del círculo. No mira dónde están los jugadores.
     *
     * @return dónde va a caer, o nulo si ese lugar no sirve
     */
    BlockPos bolt(ServerLevel level, BlockPos center, double least, double most, Spared spared) {
        double angle = level.random.nextDouble() * Math.PI * 2.0;
        double far = Math.sqrt(least * least + level.random.nextDouble() * (most * most - least * least));
        int x = center.getX() + (int) Math.round(Math.cos(angle) * far);
        int z = center.getZ() + (int) Math.round(Math.sin(angle) * far);
        BlockPos tree = null;
        boolean chance = level.random.nextInt(3) == 0;
        // A veces lo atrae un árbol de por ahí. Con un tope: una tormenta no quema medio bosque.
        for (int i = 0; i < 60 && tree == null && trees < MOST_TREES && chance; i++) {
            tree = trunk(level, x + level.random.nextInt(13) - 6, z + level.random.nextInt(13) - 6);
        }
        BlockPos ground = tree != null ? tree.below() : EventGround.ground(level, x, z);
        return ground == null || !aim(level, ground.above(), tree, spared, false) ? null : ground.above();
    }

    /** Un rayo en ese lugar exacto. Falso si hay algo construido cerca o si ahí no llegan los eventos. */
    boolean aim(ServerLevel level, BlockPos ground, BlockPos tree, Spared spared, boolean fire) {
        if (spared.covers(ground) || EventGround.isBuiltNear(level, ground, 5, 40)) {
            return false;
        }
        BlockPos top = ground.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING, ground.getX(), ground.getZ()));
        coming.add(new Drop(tree == null && top.getY() > ground.getY() ? top : ground, ground, tree, null, time + SPARKS, fire));
        level.playSound(null, ground, SoundEvents.REDSTONE_TORCH_BURNOUT, SoundSource.WEATHER, 1.6F, 1.7F);
        return true;
    }

    private void strike(ServerLevel level, Drop drop) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        BlockPos at = drop.tree == null ? drop.ground : drop.tree.atY(level.getHeight(Heightmap.Types.MOTION_BLOCKING, drop.tree.getX(), drop.tree.getZ()));
        bolt.moveTo(Vec3.atBottomCenterOf(at));
        // Solo la luz y el ruido: lo que quema y lo que duele se decide acá.
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
        for (LivingEntity close : level.getEntitiesOfClass(LivingEntity.class, new AABB(drop.ground).inflate(2.6, 3.0, 2.6))) {
            if (!(close instanceof Titan) && !(close instanceof TamableAnimal pet && pet.isTame()) && EventGround.cover(level, close.blockPosition()) != EventGround.Cover.ROOF) {
                close.hurt(level.damageSources().lightningBolt(), BOLT);
            }
        }
        if (drop.tree != null) {
            trees++;
            scorch(level, drop.tree);
        }
        if (drop.fire) {
            lit = drop.ground;
        }
    }

    /** Dónde cayó el rayo que tenía que prender fuego, una sola vez; o nulo. */
    private BlockPos lit;

    BlockPos takeFire() {
        BlockPos at = lit;
        lit = null;
        return at;
    }

    /** La base de un árbol de verdad en esa columna, o nulo: tronco natural, apoyado en el suelo y con copa. */
    static BlockPos trunk(ServerLevel level, int x, int z) {
        BlockPos ground = EventGround.ground(level, x, z);
        if (ground == null) {
            return null;
        }
        BlockPos base = ground.above();
        int tall = 0;
        while (tall < 40 && isWood(level, base.above(tall))) {
            tall++;
        }
        if (tall < 4) {
            return null;
        }
        for (BlockPos near : BlockPos.betweenClosed(base.offset(-2, tall - 2, -2), base.offset(2, tall + 2, 2))) {
            if (level.getBlockState(near).is(BlockTags.LEAVES)) {
                return base;
            }
        }
        return null;
    }

    private static boolean isWood(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.is(BlockTags.LOGS) && state.hasProperty(RotatedPillarBlock.AXIS) && state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y && !state.is(ModBlocks.HOLLOW_LOG.get())
                && !PlayerBuilt.isBuilt(level, pos);
    }

    /** El tronco queda negro de un lado, y por las heridas asoma la resina. */
    static void scorch(ServerLevel level, BlockPos base) {
        int burnt = 6 + level.random.nextInt(5);
        for (int y = 0; y < burnt; y++) {
            BlockPos pos = base.above(y);
            if (!isWood(level, pos)) {
                break;
            }
            // Las heridas quedan a la altura de la mano.
            BlockState state = (y == 1 || y == 2 && level.random.nextBoolean() ? ModBlocks.RESIN_SCAR.get() : ModBlocks.CHARRED_LOG.get()).defaultBlockState();
            level.setBlock(pos, state, Block.UPDATE_ALL);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos beside = pos.relative(side);
                if (level.random.nextInt(3) == 0 && isWood(level, beside)) {
                    level.setBlock(beside, ModBlocks.CHARRED_LOG.get().defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        show(level, ParticleTypes.LARGE_SMOKE, Vec3.atCenterOf(base.above(2)), 24, 0.7, 0.03);
    }

    // ---------- ramas y piedras ----------

    /** Una rama suelta de la copa que tiene arriba. Falso si no hay de dónde. */
    boolean branch(ServerLevel level, BlockPos feet) {
        int x = feet.getX() + level.random.nextInt(3) - 1;
        int z = feet.getZ() + level.random.nextInt(3) - 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int y = feet.getY() + 3; y < feet.getY() + 34; y++) {
            BlockState state = level.getBlockState(pos.set(x, y, z));
            if (EventGround.isTree(state) && !PlayerBuilt.isBuilt(level, pos)) {
                BlockPos from = pos.below().immutable();
                if (!level.isEmptyBlock(from)) {
                    return false;
                }
                coming.add(new Drop(from, new BlockPos(x, feet.getY(), z), null, ModBlocks.LEPIDODENDRON_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X), time + CREAK, false));
                level.playSound(null, from, SoundEvents.WOOD_BREAK, SoundSource.WEATHER, 1.6F, 0.55F);
                return true;
            }
            if (!state.isAir()) {
                return false;
            }
        }
        return false;
    }

    /** Una piedra del techo de una cueva o de lo alto de una pared, cerca de ahí. Falso si no hay de dónde. */
    boolean rock(ServerLevel level, BlockPos feet) {
        BlockPos from = level.random.nextBoolean() ? ceiling(level, feet) : cliff(level, feet);
        if (from == null) {
            from = ceiling(level, feet);
        }
        if (from == null) {
            return false;
        }
        BlockState stone = null;
        for (Direction side : Direction.values()) {
            if (stone == null && EventGround.isNatural(level, from.relative(side))) {
                stone = level.getBlockState(from.relative(side));
            }
        }
        if (stone == null || !stone.isCollisionShapeFullBlock(level, from)) {
            return false;
        }
        BlockPos ground = from;
        for (int i = 0; i < 40 && level.getBlockState(ground.below()).getCollisionShape(level, ground.below()).isEmpty(); i++) {
            ground = ground.below();
        }
        coming.add(new Drop(from, ground, null, stone, time + CREAK, false));
        level.playSound(null, from, SoundEvents.DEEPSLATE_BREAK, SoundSource.WEATHER, 1.6F, 0.5F);
        return true;
    }

    private static BlockPos ceiling(ServerLevel level, BlockPos feet) {
        BlockPos pos = feet.offset(level.random.nextInt(11) - 5, 1, level.random.nextInt(11) - 5);
        if (!level.isEmptyBlock(pos)) {
            return null;
        }
        for (int y = 1; y < 22; y++) {
            if (!level.isEmptyBlock(pos.above(y))) {
                return y >= 2 && EventGround.isNatural(level, pos.above(y)) ? pos.above(y - 1) : null;
            }
        }
        return null;
    }

    /** El borde de una pared de seis bloques o más. */
    private static BlockPos cliff(ServerLevel level, BlockPos feet) {
        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(level.random);
        BlockPos start = feet.above().relative(way.getClockWise(), level.random.nextInt(9) - 4);
        for (int i = 1; i <= 12; i++) {
            BlockPos wall = start.relative(way, i);
            if (level.isEmptyBlock(wall)) {
                continue;
            }
            int tall = 0;
            while (tall < 24 && EventGround.isNatural(level, wall.above(tall)) && level.isEmptyBlock(wall.relative(way.getOpposite()).above(tall))) {
                tall++;
            }
            return tall >= 6 ? wall.relative(way.getOpposite()).above(tall - 1) : null;
        }
        return null;
    }

    /** Cae, lastima al que esté abajo y se deshace: no deja ningún bloque. */
    private static void fall(ServerLevel level, BlockPos from, BlockState state) {
        if (!level.isEmptyBlock(from)) {
            return;
        }
        FallingBlockEntity falling = FallingBlockEntity.fall(level, from, state);
        falling.setHurtsEntities(1.2F, 6);
        falling.dropItem = false;
        falling.disableDrop();
    }
}
