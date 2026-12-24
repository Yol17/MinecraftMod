package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.block.EraChestBlock;
import io.github.yol17.finalera.menu.WideChestMenu;
import io.github.yol17.finalera.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class EraChestBlockEntity extends BaseContainerBlockEntity {
    private static final double REACH = 5.0;
    private NonNullList<ItemStack> items;

    public EraChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ERA_CHEST.get(), pos, state);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
    }

    /** Lo que esté tirado cerca entra solo. */
    public static void gather(Level level, BlockPos pos, BlockState state, EraChestBlockEntity chest) {
        if (level.getGameTime() % 10L != 0L) {
            return;
        }
        for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(REACH), item -> item.isAlive() && !item.hasPickUpDelay())) {
            HopperBlockEntity.addItem(chest, item);
        }
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return getContainerSize() == 54 ? ChestMenu.sixRows(id, inventory, this) : new WideChestMenu(id, inventory, this);
    }

    @Override
    public int getContainerSize() {
        return getBlockState().getBlock() instanceof EraChestBlock chest ? chest.size : 54;
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
    }
}
