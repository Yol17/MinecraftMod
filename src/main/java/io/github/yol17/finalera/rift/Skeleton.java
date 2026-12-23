package io.github.yol17.finalera.rift;

import io.github.yol17.finalera.block.FossilBlock;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.fossil.PlasterState;
import io.github.yol17.finalera.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/** Un esqueleto tendido en el suelo, reconstruido a partir de cualquiera de sus piezas. */
public record Skeleton(FossilBlock block, BlockPos skull, Direction tail) {
    public static Skeleton of(BlockState state, BlockPos pos) {
        FossilBlock block = (FossilBlock) state.getBlock();
        Direction tail = state.getValue(FossilBlock.FACING).getClockWise();
        return new Skeleton(block, pos.relative(tail, -state.getValue(FossilBlock.BONE).ordinal() * block.species().fossilStep), tail);
    }

    public BlockPos piece(FossilBone bone) {
        return skull.relative(tail, bone.ordinal() * block.species().fossilStep);
    }

    public BlockPos riftPos() {
        return piece(FossilBone.RIBS).above(block.species().fossilStep);
    }

    private BlockState stateOf(LevelReader level, FossilBone bone) {
        BlockState state = level.getBlockState(piece(bone));
        return state.is(block) && state.getValue(FossilBlock.BONE) == bone && state.getValue(FossilBlock.FACING).getClockWise() == tail
                ? state : null;
    }

    public List<FossilBone> missing(LevelReader level) {
        List<FossilBone> missing = new ArrayList<>();
        for (FossilBone bone : FossilBone.values()) {
            BlockState state = stateOf(level, bone);
            if (state == null || state.getValue(FossilBlock.CONDITION) == BoneCondition.BROKEN) {
                missing.add(bone);
            }
        }
        return missing;
    }

    /** Todas las piezas que hay están limpias y sin yeso. */
    private boolean clean(LevelReader level) {
        for (FossilBone bone : FossilBone.values()) {
            BlockState state = stateOf(level, bone);
            if (state != null && (state.getValue(FossilBlock.COVER) > 0 || state.getValue(FossilBlock.PLASTER) != PlasterState.NONE)) {
                return false;
            }
        }
        return true;
    }

    /** Se llama al limpiar o agregar una pieza: abre la grieta o avisa qué falta. */
    public void check(ServerLevel level) {
        if (level.dimension() != Level.OVERWORLD || !clean(level)) {
            return;
        }
        List<FossilBone> missing = missing(level);
        Player player = level.getNearestPlayer(skull.getX(), skull.getY(), skull.getZ(), 16.0, false);
        if (!missing.isEmpty()) {
            if (player != null) {
                MutableComponent names = Component.empty();
                for (FossilBone bone : missing) {
                    names.append(names.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("bone.finalera." + bone.getSerializedName()));
                }
                player.displayClientMessage(Component.translatable("message.finalera.skeleton_missing", names), true);
            }
            return;
        }
        BlockPos rift = riftPos();
        if (level.getBlockState(rift).canBeReplaced()) {
            level.setBlockAndUpdate(rift, ModBlocks.RIFT.get().defaultBlockState());
            level.playSound(null, rift, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.7F, 0.7F);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, rift.getX() + 0.5, rift.getY() + 1.0, rift.getZ() + 0.5, 120, 0.4, 0.8, 0.4, 0.15);
            if (player != null) {
                player.displayClientMessage(Component.translatable("message.finalera.rift_open"), true);
            }
        }
    }

    /** Sin el esqueleto entero no hay grieta. La vuelta desde el pasado no depende de esto. */
    public void close(Level level) {
        if (level.getBlockState(riftPos()).is(ModBlocks.RIFT.get())) {
            level.removeBlock(riftPos(), false);
            level.playSound(null, riftPos(), SoundEvents.GLASS_BREAK, SoundSource.BLOCKS, 1.0F, 0.5F);
        }
    }
}
