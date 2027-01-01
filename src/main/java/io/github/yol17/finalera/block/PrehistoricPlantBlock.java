package io.github.yol17.finalera.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Cícadas, helechos, colas de caballo y totoras. Solo las de orilla crecen en la arena. */
public class PrehistoricPlantBlock extends BushBlock {
    public static final MapCodec<PrehistoricPlantBlock> CODEC = simpleCodec(PrehistoricPlantBlock::new);
    private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 14, 14);
    private final boolean shore;

    public PrehistoricPlantBlock(Properties properties) {
        this(properties, false);
    }

    public PrehistoricPlantBlock(Properties properties, boolean shore) {
        super(properties);
        this.shore = shore;
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Vec3 offset = state.getOffset(level, pos);
        return SHAPE.move(offset.x, offset.y, offset.z);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return super.mayPlaceOn(state, level, pos) || state.is(BlockTags.TERRACOTTA) || this == io.github.yol17.finalera.registry.ModBlocks.DRY_FERN.get() && (state.is(Blocks.PACKED_MUD) || state.is(io.github.yol17.finalera.registry.ModBlocks.CRACKED_MUD.get()))
                || shore && (state.is(BlockTags.SAND) || state.is(Blocks.CLAY) || state.is(Blocks.GRAVEL));
    }
}
