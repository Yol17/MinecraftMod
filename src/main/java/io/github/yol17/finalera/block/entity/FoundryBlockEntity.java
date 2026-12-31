package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.block.FoundryMouthBlock;
import io.github.yol17.finalera.menu.FoundryMenu;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.ship.Foundry;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.ship.Smelt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Lo que hay en las cámaras. Cada una tiene cuatro lugares: lo que se funde, lo que se le agrega, el combustible y lo que sale. */
public class FoundryBlockEntity extends BaseContainerBlockEntity {
    public static final int SLOTS = 4;
    public static final int MAIN = 0;
    public static final int EXTRA = 1;
    public static final int FUEL = 2;
    public static final int OUT = 3;
    /** Con lugar para una cámara por época. */
    private static final int ROOM = 10;
    private NonNullList<ItemStack> items = NonNullList.withSize(ROOM * SLOTS, ItemStack.EMPTY);
    /** Tandas que le quedan al fuego, y por dónde va la de ahora. */
    private final int[] burns = new int[ROOM];
    private final int[] progress = new int[ROOM];
    /** El nivel, y por cada cámara cuánto va, de cien, y las tandas que quedan. */
    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            int chamber = (index - 1) / 2;
            return index == 0 ? level == null ? 0 : Foundry.stage(level, worldPosition) : index % 2 == 1 ? progress[chamber] * 100 / Smelt.TICKS : burns[chamber];
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return FoundryMenu.DATA;
        }
    };

    public FoundryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FOUNDRY.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, FoundryBlockEntity foundry) {
        // De todas las bocas, trabaja una sola.
        if (level.dimension() != Interior.LEVEL || !pos.equals(Foundry.core(Interior.centerOf(pos)))) {
            return;
        }
        int open = Math.min(Foundry.WORKING, Foundry.stage(level, pos));
        for (int chamber = 1; chamber <= open; chamber++) {
            boolean lit = foundry.smelt(level, chamber);
            if (level.getGameTime() % 10L == 0L) {
                FoundryMouthBlock.light(level, pos, chamber, lit);
            }
        }
    }

    public static int slot(int chamber, int which) {
        return (chamber - 1) * SLOTS + which;
    }

    /** Un paso de esa cámara. Devuelve si está trabajando. */
    public boolean smelt(Level level, int chamber) {
        ItemStack main = items.get(slot(chamber, MAIN));
        ItemStack extra = items.get(slot(chamber, EXTRA));
        ItemStack fuel = items.get(slot(chamber, FUEL));
        ItemStack ready = items.get(slot(chamber, OUT));
        Smelt smelt = main.isEmpty() ? null : Smelt.find(chamber, main, extra);
        ItemStack result = smelt == null ? ItemStack.EMPTY : smelt.result().apply(main);
        boolean fits = !result.isEmpty() && (ready.isEmpty() || ItemStack.isSameItemSameComponents(ready, result) && ready.getCount() + result.getCount() <= ready.getMaxStackSize());
        if (!fits || burns[chamber - 1] == 0 && !fuel.is(Smelt.fuel(chamber))) {
            progress[chamber - 1] = 0;
            return false;
        }
        if (burns[chamber - 1] == 0) {
            fuel.shrink(1);
            burns[chamber - 1] = Smelt.burns(chamber);
            setChanged();
        }
        if (++progress[chamber - 1] >= Smelt.TICKS) {
            progress[chamber - 1] = 0;
            burns[chamber - 1]--;
            main.shrink(smelt.count());
            if (smelt.extra() != null) {
                extra.shrink(1);
            }
            if (ready.isEmpty()) {
                items.set(slot(chamber, OUT), result);
            } else {
                ready.grow(result.getCount());
            }
            level.playSound(null, worldPosition, chamber == 1 ? SoundEvents.LAVA_EXTINGUISH : SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, chamber == 1 ? 0.3F : 0.15F, chamber == 1 ? 1.2F : 0.6F);
            setChanged();
        }
        return true;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        int chamber = slot / SLOTS + 1;
        return chamber <= Foundry.WORKING && switch (slot % SLOTS) {
            case MAIN -> Smelt.isMain(chamber, stack);
            case EXTRA -> Smelt.isExtra(chamber, stack);
            case FUEL -> stack.is(Smelt.fuel(chamber));
            default -> false;
        };
    }

    @Override
    public boolean canTakeItem(Container into, int slot, ItemStack stack) {
        return slot % SLOTS == OUT;
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("screen.finalera.foundry");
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
    public AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new FoundryMenu(id, inventory, this, data);
    }

    @Override
    public int getContainerSize() {
        return items.size();
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items = NonNullList.withSize(ROOM * SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registries);
        int[] saved = tag.getIntArray("Burns");
        System.arraycopy(saved, 0, burns, 0, Math.min(saved.length, ROOM));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, items, registries);
        tag.putIntArray("Burns", burns);
    }
}
