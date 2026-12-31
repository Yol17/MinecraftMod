package io.github.yol17.finalera.menu;

import io.github.yol17.finalera.block.entity.FoundryBlockEntity;
import io.github.yol17.finalera.registry.ModMenus;
import io.github.yol17.finalera.ship.Depot;
import io.github.yol17.finalera.ship.Foundry;
import io.github.yol17.finalera.ship.Smelt;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** El horno: una columna por cámara. Los botones de abajo de cada una cargan lo que lleva esa receta, de la mochila y del depósito. */
public class FoundryMenu extends AbstractContainerMenu {
    public static final int DATA = 1 + Foundry.CHAMBERS * 2;
    public static final int COLUMN = 68;
    /** Cuántas tandas carga cada botón. */
    private static final int BATCH = 16;
    private static final int SLOTS = FoundryBlockEntity.SLOTS;
    private final Container foundry;
    private final ContainerData data;

    public FoundryMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(Foundry.WORKING * SLOTS), new SimpleContainerData(DATA));
    }

    public FoundryMenu(int id, Inventory inventory, Container foundry, ContainerData data) {
        super(ModMenus.FOUNDRY.get(), id);
        this.foundry = foundry;
        this.data = data;
        for (int chamber = 1; chamber <= Foundry.WORKING; chamber++) {
            int x = 12 + (chamber - 1) * COLUMN;
            int[][] places = {{x, 32}, {x + 20, 32}, {x, 72}, {x + 34, 72}};
            for (int i = 0; i < SLOTS; i++) {
                addSlot(new Place(foundry, FoundryBlockEntity.slot(chamber, i), places[i][0], places[i][1], chamber));
            }
        }
        WideChestMenu.bag(inventory, 27, 140, this::addSlot);
        addDataSlots(data);
    }

    private final class Place extends Slot {
        private final int chamber;

        private Place(Container box, int index, int x, int y, int chamber) {
            super(box, index, x, y);
            this.chamber = chamber;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isActive() && switch (getContainerSlot() % SLOTS) {
                case FoundryBlockEntity.MAIN -> Smelt.isMain(chamber, stack);
                case FoundryBlockEntity.EXTRA -> Smelt.isExtra(chamber, stack);
                case FoundryBlockEntity.FUEL -> stack.is(Smelt.fuel(chamber));
                default -> false;
            };
        }

        @Override
        public boolean isActive() {
            return stage() >= chamber;
        }
    }

    public int stage() {
        return data.get(0);
    }

    /** De 0 a 100. */
    public int progress(int chamber) {
        return data.get(chamber * 2 - 1);
    }

    /** Tandas que le quedan al combustible prendido. */
    public int burns(int chamber) {
        return data.get(chamber * 2);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id < 0 || id >= Smelt.all().size() || Smelt.all().get(id).chamber() > stage()) {
            return false;
        }
        if (!player.level().isClientSide) {
            Smelt smelt = Smelt.all().get(id);
            Depot depot = Depot.supplier(player);
            int first = (smelt.chamber() - 1) * SLOTS;
            // Primero el fuego: la antracita sirve también para lo que se agrega.
            fetch(player, depot, slots.get(first + FoundryBlockEntity.FUEL), Smelt.fuel(smelt.chamber()), Math.ceilDiv(BATCH, Smelt.burns(smelt.chamber())));
            if (smelt.restores()) {
                fetchRusted(player, slots.get(first));
            } else {
                fetch(player, depot, slots.get(first), smelt.show(), BATCH * smelt.count());
            }
            if (smelt.extra() != null) {
                fetch(player, depot, slots.get(first + FoundryBlockEntity.EXTRA), smelt.extra(), BATCH);
            }
        }
        return true;
    }

    /** Completa ese lugar hasta esa cantidad. Si hay otra cosa, primero la devuelve a la mochila. */
    private void fetch(Player player, Depot depot, Slot slot, Item item, int wanted) {
        if (slot.hasItem() && !slot.getItem().is(item)) {
            ItemStack other = slot.getItem();
            moveItemStackTo(other, Foundry.WORKING * SLOTS, slots.size(), true);
            slot.setByPlayer(other.isEmpty() ? ItemStack.EMPTY : other);
            if (slot.hasItem()) {
                return;
            }
        }
        int has = slot.getItem().getCount();
        int missing = Math.min(wanted, new ItemStack(item).getMaxStackSize()) - has;
        int found = 0;
        for (int i = 0; i < 36 && found < missing; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(item) && stack.getComponentsPatch().isEmpty()) {
                int taken = Math.min(missing - found, stack.getCount());
                stack.shrink(taken);
                found += taken;
            }
        }
        if (depot != null && found < missing) {
            found += depot.spend(item, missing - found);
        }
        if (found > 0) {
            slot.setByPlayer(new ItemStack(item, has + found));
        }
    }

    private void fetchRusted(Player player, Slot slot) {
        if (slot.hasItem()) {
            return;
        }
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (slot.mayPlace(stack) && io.github.yol17.finalera.item.Rust.isRusted(stack)) {
                slot.setByPlayer(stack.copy());
                player.getInventory().setItem(i, ItemStack.EMPTY);
                return;
            }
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
        int own = Foundry.WORKING * SLOTS;
        if (index < own) {
            if (!moveItemStackTo(stack, own, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            // Primero el fuego, después lo demás.
            for (int which : new int[] {FoundryBlockEntity.FUEL, FoundryBlockEntity.MAIN, FoundryBlockEntity.EXTRA}) {
                for (int chamber = Math.min(stage(), Foundry.WORKING); chamber >= 1 && !stack.isEmpty(); chamber--) {
                    int to = FoundryBlockEntity.slot(chamber, which);
                    moveItemStackTo(stack, to, to + 1, false);
                }
            }
            if (stack.getCount() == before.getCount()) {
                return ItemStack.EMPTY;
            }
        }
        slot.setByPlayer(stack.isEmpty() ? ItemStack.EMPTY : stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return foundry instanceof FoundryBlockEntity there ? !there.isRemoved() && player.level() == there.getLevel() && player.distanceToSqr(there.getBlockPos().getCenter()) < 81.0 : true;
    }
}
