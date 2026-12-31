package io.github.yol17.finalera.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Carnada: se tira y queda en el piso, donde la huelen los cazadores. Lo que hacen con ella está en BaitGoal. */
public class BaitItem extends Item {
    public BaitItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.6F, 0.6F);
        player.getCooldowns().addCooldown(this, 15);
        if (!level.isClientSide) {
            ItemEntity bait = new ItemEntity(level, player.getX(), player.getEyeY() - 0.2, player.getZ(), stack.copyWithCount(1));
            bait.setDeltaMovement(player.getLookAngle().scale(0.75).add(0.0, 0.15, 0.0));
            bait.setPickUpDelay(60);
            level.addFreshEntity(bait);
        }
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.bait").withStyle(ChatFormatting.GRAY));
    }
}
