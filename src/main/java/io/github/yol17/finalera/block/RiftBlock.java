package io.github.yol17.finalera.block;

import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.world.Era;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Grieta entre las dos épocas. Une siempre los mismos dos puntos. */
public class RiftBlock extends Block implements Portal {
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 16, 13);

    public RiftBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Con un ámbar se la atrapa, pero solo a la que abre un esqueleto: la del pasado es el camino de vuelta. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(ModItems.AMBER.get())) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (Era.of(level.dimension()) != null) {
            player.displayClientMessage(Component.translatable("message.finalera.rift_way_back"), true);
        } else if (level instanceof ServerLevel server) {
            stack.consume(1, player);
            level.removeBlock(pos, false);
            player.getInventory().placeItemBackInInventory(ModItems.RIFT_AMBER.toStack());
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.5F, 0.6F);
            level.playSound(null, pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 0.7F, 1.6F);
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 100, 0.2, 0.5, 0.2, 0.3);
            player.displayClientMessage(Component.translatable("message.finalera.rift_caught"), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (entity.canUsePortal(false)) {
            entity.setAsInsidePortal(this, pos);
        }
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        return entity instanceof Player ? 40 : 0;
    }

    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        return RiftTravel.through(level, entity, pos);
    }

    @Override
    public Transition getLocalTransition() {
        return Transition.CONFUSION;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (int i = 0; i < 3; i++) {
            level.addParticle(ParticleTypes.REVERSE_PORTAL, pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble() * 2.0,
                    pos.getZ() + random.nextDouble(), (random.nextDouble() - 0.5) * 0.1, 0.03, (random.nextDouble() - 0.5) * 0.1);
        }
        if (random.nextInt(120) == 0) {
            level.playLocalSound(pos, SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, 1.0F, 0.5F, false);
        }
    }
}
