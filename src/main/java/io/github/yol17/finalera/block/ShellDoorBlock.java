package io.github.yol17.finalera.block;

import com.mojang.serialization.MapCodec;
import io.github.yol17.finalera.ship.Fleet;
import io.github.yol17.finalera.ship.Interior;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** La puerta del amonite: un velo de nácar. Del lado de afuera lleva adentro, y al revés. */
public class ShellDoorBlock extends Block {
    public static final MapCodec<ShellDoorBlock> CODEC = simpleCodec(ShellDoorBlock::new);
    private static final VoxelShape SHAPE = Block.box(6, 0, 0, 10, 16, 16);

    public ShellDoorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(entity instanceof ServerPlayer player) || !player.isAlive()) {
            return;
        }
        if (player.isOnPortalCooldown()) {
            player.setPortalCooldown();
            return;
        }
        if (level.dimension() == Interior.LEVEL) {
            if (!Interior.leave(player)) {
                player.setPortalCooldown(30);
                player.setDeltaMovement(-0.4, 0.1, 0.0);
                player.hurtMarked = true;
            }
        } else {
            Fleet fleet = Fleet.get(player.server);
            UUID ship = fleet.nearest(level.dimension(), pos);
            if (ship != null && Interior.machine(player.server, ship) != null) {
                // El que no tiene máquina propia pasa a ser de la tripulación.
                if (fleet.shipOf(player.getUUID()) == null) {
                    fleet.board(player.getUUID(), ship);
                }
                Interior.enter(player, ship);
            }
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 0.7F);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(),
                    level.dimension() == Interior.LEVEL ? -0.02 : 0.02, 0.005, 0.0);
        }
    }
}
