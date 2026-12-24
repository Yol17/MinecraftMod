package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.menu.OvenMenu;
import io.github.yol17.finalera.registry.ModBlockEntities;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Seis bocas. Los primeros seis lugares son lo crudo; los otros seis, lo cocido de cada una. */
public class HotStoneOvenBlockEntity extends BaseContainerBlockEntity {
    public static final int MOUTHS = 6;
    /** El doble de rápido que un horno común. */
    private static final int SPEED = 2;
    private NonNullList<ItemStack> items = NonNullList.withSize(MOUTHS * 2, ItemStack.EMPTY);
    /** De 0 a 100 por boca. */
    private final ContainerData progress = new SimpleContainerData(MOUTHS);
    private final int[] cooked = new int[MOUTHS];

    public HotStoneOvenBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.HOT_STONE_OVEN.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, HotStoneOvenBlockEntity oven) {
        for (int mouth = 0; mouth < MOUTHS; mouth++) {
            oven.cook(level, mouth);
        }
    }

    private void cook(Level level, int mouth) {
        ItemStack raw = items.get(mouth);
        SingleRecipeInput input = new SingleRecipeInput(raw);
        Optional<RecipeHolder<SmeltingRecipe>> recipe = raw.isEmpty() ? Optional.empty() : level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, input, level);
        ItemStack result = recipe.map(found -> found.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        ItemStack ready = items.get(MOUTHS + mouth);
        boolean fits = !result.isEmpty() && (ready.isEmpty() || ItemStack.isSameItemSameComponents(ready, result) && ready.getCount() + result.getCount() <= ready.getMaxStackSize());
        if (!fits) {
            cooked[mouth] = 0;
            progress.set(mouth, 0);
            return;
        }
        int whole = recipe.get().value().getCookingTime();
        cooked[mouth] += SPEED;
        if (cooked[mouth] >= whole) {
            cooked[mouth] = 0;
            raw.shrink(1);
            if (ready.isEmpty()) {
                items.set(MOUTHS + mouth, result.copy());
            } else {
                ready.grow(result.getCount());
            }
            setChanged();
        }
        progress.set(mouth, cooked[mouth] * 100 / whole);
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < MOUTHS;
    }

    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return slot >= MOUTHS;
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
        return new OvenMenu(id, inventory, this, progress);
    }

    @Override
    public int getContainerSize() {
        return items.size();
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
