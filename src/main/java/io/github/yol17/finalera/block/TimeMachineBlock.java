package io.github.yol17.finalera.block;

import com.mojang.serialization.MapCodec;
import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.client.screen.ClientScreens;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Máquina del tiempo. Al usarla se abre la línea de tiempo; el viaje lo hace su entidad de bloque. */
public class TimeMachineBlock extends BaseEntityBlock {
    public static final MapCodec<TimeMachineBlock> CODEC = simpleCodec(TimeMachineBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Con el ámbar de grieta puesto. Sin él los aros no se mueven. */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0, 0, 0, 16, 5, 16), Block.box(3, 5, 3, 13, 16, 13));

    public TimeMachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    /** La consola mira a quien la pone. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TimeMachineBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlockEntities.TIME_MACHINE.get(), level.isClientSide ? TimeMachineBlockEntity::clientTick : TimeMachineBlockEntity::serverTick);
    }

    /** Después de la caída no se puede romper: es la única forma de volver. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof TimeMachineBlockEntity machine && machine.isShip() ? 0.0F : super.getDestroyProgress(state, player, level, pos);
    }

    /** Poner el ámbar con la grieta adentro la enciende. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(LIT) && stack.is(ModItems.RIFT_CELL.get()) && level.getBlockEntity(pos) instanceof TimeMachineBlockEntity machine && machine.isShip()) {
            if (!level.isClientSide) {
                machine.feed(player, stack);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (state.getValue(LIT) || !stack.is(ModItems.RIFT_AMBER.get())) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (level instanceof ServerLevel server) {
            stack.consume(1, player);
            level.setBlockAndUpdate(pos, state.setValue(LIT, true));
            level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 0.8F);
            level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.0F, 1.2F);
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, pos.getX() + 0.5, pos.getY() + 1.95, pos.getZ() + 0.5, 80, 0.3, 0.3, 0.3, 0.2);
            player.displayClientMessage(Component.translatable("message.finalera.machine_lit"), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(LIT)) {
            player.displayClientMessage(Component.translatable("message.finalera.machine_off"), true);
        } else if (level.dimension() != Level.OVERWORLD && !(level.getBlockEntity(pos) instanceof TimeMachineBlockEntity machine && machine.isShip())) {
            player.displayClientMessage(Component.translatable("message.finalera.machine_present"), true);
        } else if (level.isClientSide) {
            ClientScreens.openTimeMachine(pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
