package io.github.yol17.finalera.block;

import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Carbón apretado por la cordillera, mucho más duro. Qué herramientas lo sacan está en las etiquetas, no acá. */
public class AnthraciteBlock extends Block {
    public AnthraciteBlock(Properties properties) {
        super(properties);
    }

    private static boolean works(ItemStack tool) {
        return tool.is(ModTags.MINES_ANTHRACITE) || tool.is(ModTags.CHISELS);
    }

    @Override
    public boolean canHarvestBlock(BlockState state, BlockGetter level, BlockPos pos, Player player) {
        return works(player.getMainHandItem());
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return player.getDigSpeed(state, pos) / state.getDestroySpeed(level, pos) / (works(player.getMainHandItem()) ? 30.0F : 100.0F);
    }
}
