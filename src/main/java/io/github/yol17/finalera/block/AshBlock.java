package io.github.yol17.finalera.block;

import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.world.Era;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** Ceniza. La de un incendio reciente abona el suelo y con el tiempo vuelve a brotar algo; la del paisaje se queda como está. */
public class AshBlock extends Block {
    public static final BooleanProperty FRESH = BooleanProperty.create("fresh");

    public AshBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FRESH, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FRESH);
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(FRESH);
    }

    /** Le toca más o menos una vez por minuto: tarda unos ocho en brotar. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(7) == 0 && level.isEmptyBlock(pos.above()) && level.getRawBrightness(pos.above(), 0) >= 8) {
            sprout(level, pos, random);
        }
    }

    /** Vuelve a ser tierra de esa época y, casi siempre, con una planta encima. */
    public static void sprout(ServerLevel level, BlockPos pos, RandomSource random) {
        Era era = Era.of(level.dimension());
        Block soil = era == Era.PANTANO ? Blocks.MOSS_BLOCK : era == Era.QUEMADO ? Blocks.COARSE_DIRT : Blocks.DIRT;
        Block[] plants = era == Era.PANTANO ? new Block[] {ModBlocks.CLUBMOSS.get(), ModBlocks.MEDULLOSA.get(), ModBlocks.SPHENOPHYLLUM.get(), ModBlocks.HORSETAIL.get()}
                : era == Era.QUEMADO ? new Block[] {ModBlocks.DRY_FERN.get(), ModBlocks.MEDULLOSA.get(), Blocks.FERN} : new Block[] {Blocks.FERN, ModBlocks.TREE_FERN.get()};
        level.setBlock(pos, soil.defaultBlockState(), Block.UPDATE_ALL);
        BlockState plant = plants[random.nextInt(plants.length)].defaultBlockState();
        if (random.nextInt(4) > 0 && plant.canSurvive(level, pos.above())) {
            level.setBlock(pos.above(), plant, Block.UPDATE_ALL);
        }
    }
}
