package io.github.yol17.finalera.item;

import io.github.yol17.finalera.entity.Dinosaur;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** Silbato de hueso: los clones propios que ya obedecen vienen; agachado, se quedan donde están. */
public class BoneWhistleItem extends Item {
    public static final double REACH = 48.0;

    public BoneWhistleItem(Properties properties) {
        super(properties);
    }

    /** @return cuántos hicieron caso */
    public static int call(Player player, boolean stay) {
        List<Dinosaur> own = player.level().getEntitiesOfClass(Dinosaur.class, player.getBoundingBox().inflate(REACH),
                one -> one.isClone() && player.getUUID().equals(one.getOwnerUUID()) && one.getTrust() >= Dinosaur.TRUST_OBEY && !one.isVehicle());
        for (Dinosaur one : own) {
            one.setTarget(null);
            if (one.isSleeping()) {
                one.setAction(Dinosaur.Action.NONE);
            }
            one.setOrderedToSit(stay);
            one.getNavigation().stop();
            if (!stay) {
                one.setInSittingPose(false);
                one.getNavigation().moveTo(player, 1.4);
            }
        }
        return own.size();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean stay = player.isSecondaryUseActive();
        level.playSound(player, player.blockPosition(), SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 3.0F, stay ? 0.9F : 1.6F);
        player.getCooldowns().addCooldown(this, 30);
        if (!level.isClientSide) {
            int heard = call(player, stay);
            player.displayClientMessage(Component.translatable(heard == 0 ? "message.finalera.whistle_none" : stay ? "message.finalera.whistle_stay" : "message.finalera.whistle_come", heard), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.bone_whistle").withStyle(ChatFormatting.GRAY));
    }
}
