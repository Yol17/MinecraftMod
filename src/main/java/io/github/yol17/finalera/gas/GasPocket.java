package io.github.yol17.finalera.gas;

import io.github.yol17.finalera.block.SwampGasBlock;
import io.github.yol17.finalera.light.Flames;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModTags;
import io.github.yol17.finalera.titan.TitanWatch;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;

/** Una bolsa de gas: todos los bloques que se tocan explotan juntos, una sola vez. */
public final class GasPocket {
    /** Lo que tarda en explotar desde el aviso, en ticks. Alcanza para alejarse o guardar la antorcha. */
    public static final int WARNING = 50;
    private static final int BIGGEST = 128;
    /** Lo más que puede romper una explosión, por grande que sea. */
    public static final int MOST_BROKEN = 36;

    /** Lastima, pero no toca bloques ni adornos. */
    private static final ExplosionDamageCalculator ONLY_ALIVE = new ExplosionDamageCalculator() {
        @Override
        public boolean shouldDamageEntity(Explosion explosion, Entity entity) {
            return entity instanceof LivingEntity && !(entity instanceof ArmorStand);
        }
    };

    private static boolean isGas(BlockState state) {
        return state.is(ModBlocks.SWAMP_GAS.get());
    }

    static Set<BlockPos> around(ServerLevel level, BlockPos start) {
        Set<BlockPos> found = new LinkedHashSet<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>(List.of(start));
        while (!next.isEmpty() && found.size() < BIGGEST) {
            BlockPos pos = next.poll();
            if (level.isLoaded(pos) && isGas(level.getBlockState(pos)) && found.add(pos)) {
                for (Direction side : Direction.values()) {
                    next.add(pos.relative(side));
                }
            }
        }
        return found;
    }

    /** Hay una llama: silba, se pone azul y empieza la cuenta. */
    public static void warn(ServerLevel level, BlockPos start) {
        if (!isGas(level.getBlockState(start)) || level.getBlockState(start).getValue(SwampGasBlock.WARNED)) {
            return;
        }
        mark(level, around(level, start), true);
        level.scheduleTick(start, ModBlocks.SWAMP_GAS.get(), WARNING);
        level.playSound(null, start, SoundEvents.CREEPER_PRIMED, SoundSource.BLOCKS, 1.4F, 0.6F);
        for (ServerPlayer player : level.players()) {
            if (player.blockPosition().closerThan(start, 14.0)) {
                player.displayClientMessage(Component.translatable("message.finalera.gas_warning"), true);
            }
        }
    }

    private static void mark(ServerLevel level, Set<BlockPos> pocket, boolean warned) {
        pocket.forEach(pos -> level.setBlock(pos, ModBlocks.SWAMP_GAS.get().defaultBlockState().setValue(SwampGasBlock.WARNED, warned), 2));
    }

    /** Terminó la cuenta. Si la llama ya no está, se calma. */
    public static void finish(ServerLevel level, BlockPos start) {
        Set<BlockPos> pocket = around(level, start);
        if (GasWatch.flameNear(level, pocket)) {
            explode(level, pocket);
        } else {
            mark(level, pocket, false);
        }
    }

    /** Explota ya, sin cuenta: lo que toca un titán en llamas. */
    public static void ignite(ServerLevel level, BlockPos start) {
        Set<BlockPos> pocket = around(level, start);
        if (!pocket.isEmpty()) {
            explode(level, pocket);
        }
    }

    /** Un frasco que revienta en el barro o el agua: un golpe corto, que no rompe nada. */
    public static void burst(ServerLevel level, Vec3 spot) {
        level.explode(null, null, ONLY_ALIVE, spot.x, spot.y, spot.z, 1.6F, false, Level.ExplosionInteraction.NONE);
        level.sendParticles(ParticleTypes.SPLASH, spot.x, spot.y + 0.3, spot.z, 80, 1.2, 0.3, 1.2, 0.3);
        TitanWatch.onGas(level, spot);
    }

    private static void explode(ServerLevel level, Set<BlockPos> pocket) {
        double x = 0.0;
        double y = 0.0;
        double z = 0.0;
        for (BlockPos pos : pocket) {
            x += pos.getX() + 0.5;
            y += pos.getY() + 0.5;
            z += pos.getZ() + 0.5;
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        }
        int size = pocket.size();
        float power = (float) Math.min(4.5, 1.6 + Math.sqrt(size) * 0.36);
        level.explode(null, null, ONLY_ALIVE, x / size, y / size, z / size, power, false, Level.ExplosionInteraction.NONE);
        TitanWatch.onGas(level, new Vec3(x / size, y / size, z / size));
        // En el campo de un titán no rompe nada: lo que se rompe ahí tiene que volver, y esto no lo anota nadie.
        if (TitanWatch.isField(level, pocket.iterator().next())) {
            return;
        }
        // Se descascara un poco la roca de alrededor. Lo que puso un jugador, nunca.
        Set<BlockPos> edge = new LinkedHashSet<>();
        for (BlockPos pos : pocket) {
            for (Direction side : Direction.values()) {
                BlockPos beside = pos.relative(side);
                if (breaks(level, beside)) {
                    edge.add(beside);
                }
            }
        }
        List<BlockPos> loose = new ArrayList<>(edge);
        net.minecraft.Util.shuffle(loose, level.random);
        int most = Math.min(MOST_BROKEN, Math.min(size, loose.size() / 2));
        for (int i = 0; i < most; i++) {
            level.destroyBlock(loose.get(i), level.random.nextInt(3) == 0);
        }
    }

    private static boolean breaks(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ModTags.CRUMBLES) && !PlayerBuilt.isBuilt(level, pos);
    }

    private GasPocket() {
    }
}
