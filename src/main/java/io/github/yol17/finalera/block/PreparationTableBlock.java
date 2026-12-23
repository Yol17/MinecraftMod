package io.github.yol17.finalera.block;

import io.github.yol17.finalera.entity.Species;
import io.github.yol17.finalera.fossil.BoneCondition;
import io.github.yol17.finalera.fossil.FossilBone;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Abre los huesos enyesados sin dañarlos. */
public class PreparationTableBlock extends Block {
    public PreparationTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        FossilBone bone = stack.get(ModDataComponents.BONE.get());
        if (!stack.is(ModItems.PLASTERED_FOSSIL.get()) || bone == null) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide) {
            BoneCondition condition = stack.getOrDefault(ModDataComponents.CONDITION.get(), BoneCondition.INTACT);
            Species species = stack.getOrDefault(ModDataComponents.SPECIES.get(), Species.GASPARINISAURA);
            stack.consume(1, player);
            Block.popResourceFromFace(level, pos, hit.getDirection(), ModItems.bone(species, bone, condition));
            level.playSound(null, pos, SoundEvents.CALCITE_BREAK, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
