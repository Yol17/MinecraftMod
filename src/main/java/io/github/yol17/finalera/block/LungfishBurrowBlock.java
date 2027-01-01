package io.github.yol17.finalera.block;

import io.github.yol17.finalera.entity.Gnathorhiza;
import io.github.yol17.finalera.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** El barro rajado con el agujerito por donde respira el pez pulmonado que espera abajo a que vuelva el agua. */
public class LungfishBurrowBlock extends Block {
    public LungfishBurrowBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void spawnAfterBreak(BlockState state, ServerLevel level, BlockPos pos, ItemStack tool, boolean experience) {
        super.spawnAfterBreak(state, level, pos, tool, experience);
        if (level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) {
            release(level, pos);
        }
    }

    public static Gnathorhiza release(ServerLevel level, BlockPos pos) {
        Gnathorhiza fish = ModEntities.GNATHORHIZA.get().create(level);
        if (fish != null) {
            fish.moveTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, level.random.nextFloat() * 360.0F, 0.0F);
            level.addFreshEntity(fish);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.MUD.defaultBlockState()), pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 12, 0.2, 0.2, 0.2, 0.05);
        }
        return fish;
    }
}
