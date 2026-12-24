package io.github.yol17.finalera.item;

import io.github.yol17.finalera.registry.ModArmor;
import io.github.yol17.finalera.block.RiftCellBlock;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.ship.Sources;
import io.github.yol17.finalera.world.Era;
import io.github.yol17.finalera.world.Source;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** En la mano, además, tira hacia la fuente de la época. */
public class RiftCellItem extends BlockItem {
    private static final String[] WINDS = {"east", "southeast", "south", "southwest", "west", "northwest", "north", "northeast"};

    public RiftCellItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static int charge(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.CHARGE.get(), 0);
    }

    public static void setCharge(ItemStack stack, int charge) {
        if (charge > 0) {
            stack.set(ModDataComponents.CHARGE.get(), charge);
        } else {
            stack.remove(ModDataComponents.CHARGE.get());
        }
    }

    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        BlockState state = super.getPlacementState(context);
        return state == null ? null : state.setValue(RiftCellBlock.FILL, RiftCellBlock.fill(charge(context.getItemInHand())));
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return charge(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.max(1, Math.round(charge(stack) * 13.0F / 100.0F));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xFFB040;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.cell_charge", charge(stack)).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("tooltip.finalera.cell_how").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player) || level.getGameTime() % 10L != 0L
                || player.getMainHandItem() != stack && player.getOffhandItem() != stack) {
            return;
        }
        Era era = Era.of(level.dimension());
        BlockPos focus = era == null ? null : Sources.get(player.server).near(era, player.blockPosition(), 2000);
        if (focus != null) {
            player.displayClientMessage(point(player, focus, Source.of(era)), true);
        }
    }

    private static Component point(ServerPlayer player, BlockPos focus, Source source) {
        double x = focus.getX() + 0.5 - player.getX();
        double z = focus.getZ() + 0.5 - player.getZ();
        int distance = (int) Math.hypot(x, z);
        // Se avisa de lejos: sin la quitina, ese cerro mata.
        if (source == Source.STORM && distance < 60 && !player.isCreative() && !SetArmorItem.wears(player, ModArmor.CHITIN)) {
            return Component.translatable("message.finalera.storm_warning");
        }
        if (distance <= Sources.CLOSE) {
            return Component.translatable("message.finalera.source_here", source.title());
        }
        int wind = Math.floorMod((int) Math.round(Math.atan2(z, x) / (Math.PI / 4.0)), 8);
        return Component.translatable("message.finalera.source_far", source.title(), distance, Component.translatable("wind.finalera." + WINDS[wind]));
    }
}
