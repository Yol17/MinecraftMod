package io.github.yol17.finalera.block;

import com.mojang.serialization.MapCodec;
import io.github.yol17.finalera.block.entity.RoomConsoleBlockEntity;
import io.github.yol17.finalera.client.screen.ClientScreens;
import io.github.yol17.finalera.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** El panel de cobre al lado de cada puerta. Se le dan materiales y la sala crece. */
public class RoomConsoleBlock extends BaseEntityBlock {
    public static final MapCodec<RoomConsoleBlock> CODEC = simpleCodec(RoomConsoleBlock::new);

    public RoomConsoleBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RoomConsoleBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.ROOM_CONSOLE.get(), RoomConsoleBlockEntity::serverTick);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            ClientScreens.openRoom(pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
