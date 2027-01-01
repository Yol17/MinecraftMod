package io.github.yol17.finalera.block;

import com.mojang.serialization.MapCodec;
import io.github.yol17.finalera.client.screen.ClientScreens;
import io.github.yol17.finalera.ship.Room;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** La forja de grieta y la mesa de genes. Solo andan en su sala, y saben hacer más cosas cuanto más grande es. */
public class StationBlock extends HorizontalDirectionalBlock {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 14, 16);
    private final MapCodec<StationBlock> codec;
    public final Room room;

    public StationBlock(Properties properties, Room room) {
        super(properties);
        this.room = room;
        this.codec = simpleCodec(any -> new StationBlock(any, room));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            ClientScreens.openStation(pos, room);
        } else {
            io.github.yol17.finalera.ship.Craft.tell(player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(3) == 0) {
            level.addParticle(room == Room.WORKSHOP ? ParticleTypes.SMALL_FLAME : ParticleTypes.GLOW, pos.getX() + 0.25 + random.nextDouble() * 0.5, pos.getY() + 0.95, pos.getZ() + 0.25 + random.nextDouble() * 0.5, 0.0, 0.01, 0.0);
        }
    }
}
