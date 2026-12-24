package io.github.yol17.finalera.menu;

import io.github.yol17.finalera.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** El inventario de un cofre de seis filas y el doble de ancho. */
public class WideChestMenu extends AbstractContainerMenu {
    public static final int COLUMNS = 18;
    public static final int ROWS = 6;
    private final Container chest;

    public WideChestMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(COLUMNS * ROWS));
    }

    public WideChestMenu(int id, Inventory inventory, Container chest) {
        super(ModMenus.WIDE_CHEST.get(), id);
        checkContainerSize(chest, COLUMNS * ROWS);
        this.chest = chest;
        chest.startOpen(inventory.player);
        for (int i = 0; i < COLUMNS * ROWS; i++) {
            addSlot(new Slot(chest, i, 8 + i % COLUMNS * 18, 18 + i / COLUMNS * 18));
        }
        bag(inventory, 8 + 81, 140, this::addSlot);
    }

    /** El inventario del jugador, que en todas las pantallas es igual. */
    static void bag(Inventory inventory, int left, int top, java.util.function.Consumer<Slot> add) {
        for (int i = 0; i < 27; i++) {
            add.accept(new Slot(inventory, 9 + i, left + i % 9 * 18, top + i / 9 * 18));
        }
        for (int i = 0; i < 9; i++) {
            add.accept(new Slot(inventory, i, left + i * 18, top + 58));
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int size = COLUMNS * ROWS;
        if (index < size ? !moveItemStackTo(stack, size, slots.size(), true) : !moveItemStackTo(stack, 0, size, false)) {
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
        return chest.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        chest.stopOpen(player);
    }
}
