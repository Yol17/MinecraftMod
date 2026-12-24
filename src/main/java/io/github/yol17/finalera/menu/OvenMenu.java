package io.github.yol17.finalera.menu;

import io.github.yol17.finalera.block.entity.HotStoneOvenBlockEntity;
import io.github.yol17.finalera.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Arriba lo crudo, abajo lo cocido. */
public class OvenMenu extends AbstractContainerMenu {
    private static final int MOUTHS = HotStoneOvenBlockEntity.MOUTHS;
    private final Container oven;
    private final ContainerData progress;

    public OvenMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(MOUTHS * 2), new SimpleContainerData(MOUTHS));
    }

    public OvenMenu(int id, Inventory inventory, Container oven, ContainerData progress) {
        super(ModMenus.OVEN.get(), id);
        checkContainerSize(oven, MOUTHS * 2);
        this.oven = oven;
        this.progress = progress;
        for (int i = 0; i < MOUTHS; i++) {
            addSlot(new Slot(oven, i, 20 + i * 24, 18));
        }
        for (int i = 0; i < MOUTHS; i++) {
            addSlot(new Slot(oven, MOUTHS + i, 20 + i * 24, 54) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        WideChestMenu.bag(inventory, 8, 84, this::addSlot);
        addDataSlots(progress);
    }

    /** De 0 a 100. */
    public int progress(int mouth) {
        return progress.get(mouth);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index < MOUTHS * 2 ? !moveItemStackTo(stack, MOUTHS * 2, slots.size(), true) : !moveItemStackTo(stack, 0, MOUTHS, false)) {
            return ItemStack.EMPTY;
        }
        slot.setChanged();
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return oven.stillValid(player);
    }
}
