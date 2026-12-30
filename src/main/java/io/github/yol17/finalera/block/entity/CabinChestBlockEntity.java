package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.registry.ModBlockEntities;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Lo que guardó cada jugador, por separado. El bloque no se puede romper, así que nunca se cae nada. */
public class CabinChestBlockEntity extends BlockEntity {
    private static final int SIZE = 27;
    private final Map<UUID, Drawer> drawers = new HashMap<>();

    public CabinChestBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CABIN_CHEST.get(), pos, state);
    }

    private final class Drawer extends SimpleContainer {
        private boolean loading;

        private Drawer() {
            super(SIZE);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (!loading) {
                CabinChestBlockEntity.this.setChanged();
            }
        }

        @Override
        public boolean stillValid(Player player) {
            return Container.stillValidBlockEntity(CabinChestBlockEntity.this, player);
        }
    }

    public Container of(UUID player) {
        return drawers.computeIfAbsent(player, id -> new Drawer());
    }

    public MenuProvider menu() {
        return new SimpleMenuProvider((id, inventory, player) -> ChestMenu.threeRows(id, inventory, of(player.getUUID())), Component.translatable("block.finalera.cabin_chest"));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag all = new ListTag();
        drawers.forEach((owner, drawer) -> {
            if (!drawer.isEmpty()) {
                CompoundTag one = new CompoundTag();
                one.putUUID("Owner", owner);
                ContainerHelper.saveAllItems(one, drawer.getItems(), registries);
                all.add(one);
            }
        });
        tag.put("Drawers", all);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        drawers.clear();
        for (Tag any : tag.getList("Drawers", Tag.TAG_COMPOUND)) {
            CompoundTag one = (CompoundTag) any;
            NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
            ContainerHelper.loadAllItems(one, items, registries);
            Drawer drawer = new Drawer();
            drawer.loading = true;
            for (int slot = 0; slot < SIZE; slot++) {
                drawer.setItem(slot, items.get(slot));
            }
            drawer.loading = false;
            drawers.put(one.getUUID("Owner"), drawer);
        }
    }
}
