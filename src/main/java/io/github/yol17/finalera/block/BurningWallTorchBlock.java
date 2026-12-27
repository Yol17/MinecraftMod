package io.github.yol17.finalera.block;

import io.github.yol17.finalera.light.TorchFire;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** {@link BurningTorchBlock}, en una pared. */
public class BurningWallTorchBlock extends WallTorchBlock {
    public BurningWallTorchBlock(Properties properties) {
        super(ParticleTypes.FLAME, properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(BurningTorchBlock.AGE, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BurningTorchBlock.AGE);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state, level, pos, old, moved);
        if (!old.is(this)) {
            level.scheduleTick(pos, this, BurningTorchBlock.STEP);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        TorchFire.advance(state, level, pos, random);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return TorchFire.refuel(stack, state, level, pos, player);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(Items.TORCH);
    }

    @Override
    public String getDescriptionId() {
        return Blocks.TORCH.getDescriptionId();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        Direction facing = state.getValue(FACING);
        BurningTorchBlock.smolder(state, level, pos.getX() + 0.5 + BurningTorchBlock.lean(facing, Direction.Axis.X), pos.getY() + 0.92,
                pos.getZ() + 0.5 + BurningTorchBlock.lean(facing, Direction.Axis.Z), random);
    }
}
