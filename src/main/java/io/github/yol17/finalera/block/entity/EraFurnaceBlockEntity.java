package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.block.EraFurnaceBlock;
import io.github.yol17.finalera.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Un horno común que da dos pasos por tick. */
public class EraFurnaceBlockEntity extends AbstractFurnaceBlockEntity {
    public EraFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ERA_FURNACE.get(), pos, state, RecipeType.SMELTING);
    }

    @Override
    protected Component getDefaultName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new FurnaceMenu(id, inventory, this, dataAccess);
    }

    public static void cook(Level level, BlockPos pos, BlockState state, EraFurnaceBlockEntity oven) {
        for (int step = 0; step < 2; step++) {
            if (state.getBlock() instanceof EraFurnaceBlock block && block.eternal) {
                oven.dataAccess.set(0, 200);
                oven.dataAccess.set(1, 200);
            }
            serverTick(level, pos, level.getBlockState(pos), oven);
        }
    }
}
