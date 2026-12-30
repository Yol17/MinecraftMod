package io.github.yol17.finalera.block;

import io.github.yol17.finalera.item.MudBootsItem;
import io.github.yol17.finalera.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Barro líquido: se nada como en el agua, pero no deja ver nada. No corre: se queda donde lo pusieron. */
public class SwampMudBlock extends LiquidBlock {
    /** Justo arriba de donde llega el líquido: así, el que camina no está mojado. */
    private static final VoxelShape TOP = Block.box(0, 0, 0, 16, 15, 16);

    public SwampMudBlock(Properties properties) {
        super(ModFluids.MUD.get(), properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state;
    }

    /** Con las botas de barro se camina arriba. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return context instanceof EntityCollisionContext who && who.getEntity() != null && MudBootsItem.floats(who.getEntity()) && context.isAbove(TOP, pos, true)
                && level.getFluidState(pos.above()).isEmpty() ? TOP : Shapes.empty();
    }

    /** Un balde no se lo lleva. */
    @Override
    public ItemStack pickupBlock(Player player, LevelAccessor level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(60) == 0 && level.isEmptyBlock(pos.above())) {
            double x = pos.getX() + random.nextDouble();
            double z = pos.getZ() + random.nextDouble();
            level.addParticle(ParticleTypes.BUBBLE_POP, x, pos.getY() + 0.95, z, 0.0, 0.0, 0.0);
            level.playLocalSound(x, pos.getY() + 1.0, z, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.4F, 0.4F + random.nextFloat() * 0.2F, false);
        }
    }
}
