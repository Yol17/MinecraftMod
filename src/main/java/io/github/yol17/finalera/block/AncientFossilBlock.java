package io.github.yol17.finalera.block;

import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Un animal anterior al Carbonífero, entero en su losa. Ocupa varios bloques y sale de una vez, solo con cincel. Se puede volver a poner. */
public class AncientFossilBlock extends Block {
    /** Hacia dónde mira la cara con el animal. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** De izquierda a derecha y de abajo hacia arriba, mirándolo de frente. */
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 5);
    public final int width;
    public final int height;

    public AncientFossilBlock(Properties properties, int width, int height) {
        super(properties);
        this.width = width;
        this.height = height;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART);
    }

    public int parts() {
        return width * height;
    }

    /** El lugar de cada parte, sabiendo el de la primera. */
    public BlockPos cell(BlockPos first, Direction facing, int part) {
        return first.relative(facing.getCounterClockWise(), part % width).above(part / width);
    }

    public BlockPos first(BlockPos pos, BlockState state) {
        int part = state.getValue(PART);
        return pos.relative(state.getValue(FACING).getClockWise(), part % width).below(part / width);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        for (int part = 0; part < parts(); part++) {
            BlockPos pos = cell(context.getClickedPos(), facing, part);
            if (context.getLevel().isOutsideBuildHeight(pos) || !context.getLevel().getBlockState(pos).canBeReplaced(context)) {
                return null;
            }
        }
        return defaultBlockState().setValue(FACING, facing);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        for (int part = 1; part < parts(); part++) {
            level.setBlock(cell(pos, state.getValue(FACING), part), state.setValue(PART, part), 3);
        }
    }

    /** Sacando una parte se va la losa entera. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(this)) {
            BlockPos first = first(pos, state);
            for (int part = 0; part < parts(); part++) {
                BlockPos other = cell(first, state.getValue(FACING), part);
                if (!other.equals(pos) && level.getBlockState(other).equals(state.setValue(PART, part))) {
                    level.setBlock(other, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    /** Con otra herramienta se rompería: no sale. */
    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return player.getMainHandItem().is(ModTags.CHISELS) ? 1.0F / 60.0F : 0.0F;
    }

    @Override
    protected void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!level.isClientSide && !player.isCreative() && !player.getMainHandItem().is(ModTags.CHISELS)) {
            player.displayClientMessage(Component.translatable("message.finalera.needs_chisel"), true);
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
