package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.block.CabinChestBlock;
import io.github.yol17.finalera.menu.WideChestMenu;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.ship.Depot;
import io.github.yol17.finalera.ship.Supply;
import io.github.yol17.finalera.ship.Upgrade;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Lo que guardó cada jugador, por separado. El bloque no se puede romper, así que nunca se cae nada. */
public class CabinChestBlockEntity extends BlockEntity implements Upgrade {
    /** Todos los cajones tienen el tamaño más grande; el nivel dice cuánto se ve. Así al mejorarlo no se mueve nada de lugar. */
    private static final int SIZE = WideChestMenu.COLUMNS * WideChestMenu.ROWS;
    private static final int LEVELS = 3;
    private final int[] loaded = new int[4];
    private int stage = 1;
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
        return new SimpleMenuProvider((id, inventory, player) -> stage == 1 ? ChestMenu.threeRows(id, inventory, of(player.getUUID()))
                : stage == 2 ? ChestMenu.sixRows(id, inventory, of(player.getUUID())) : new WideChestMenu(id, inventory, of(player.getUUID())), title());
    }

    @Override
    public Component title() {
        return Component.translatable("block.finalera.cabin_chest");
    }

    @Override
    public int stage() {
        return stage;
    }

    @Override
    public int levels() {
        return LEVELS;
    }

    @Override
    public Component describe(int level) {
        return Component.translatable("screen.finalera.cabin_chest." + level);
    }

    @Override
    public List<Supply> needs() {
        return switch (stage) {
            case 1 -> List.of(new Supply(ModItems.CHITIN, 8), new Supply(ModBlocks.LEPIDODENDRON_PLANKS, 24), new Supply(Items.COPPER_INGOT, 8));
            case 2 -> List.of(new Supply(ModBlocks.DICROIDIUM_PLANKS, 32), new Supply(ModBlocks.GYPSUM, 16), new Supply(Items.IRON_INGOT, 8));
            default -> List.of();
        };
    }

    @Override
    public int loaded(int kind) {
        return loaded[kind];
    }

    @Override
    public boolean load(Player player) {
        if (!canGrow()) {
            return false;
        }
        boolean any = Supply.gather(player, needs(), loaded, Depot.supplier(player));
        boolean full = Supply.isFull(needs(), loaded) || player.isCreative();
        if (full) {
            stage++;
            java.util.Arrays.fill(loaded, 0);
            level.setBlock(worldPosition, getBlockState().setValue(CabinChestBlock.LEVEL, stage), 3);
        }
        if (any || full) {
            level.playSound(null, worldPosition, full ? SoundEvents.PLAYER_LEVELUP : SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.7F, 0.9F);
        }
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        return any;
    }

    /** Al cliente solo le llega el nivel: lo guardado es de cada uno. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Stage", stage);
        tag.putIntArray("Loaded", loaded);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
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
        tag.putInt("Stage", stage);
        tag.putIntArray("Loaded", loaded);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        drawers.clear();
        stage = Math.clamp(tag.getInt("Stage"), 1, LEVELS);
        int[] saved = tag.getIntArray("Loaded");
        for (int i = 0; i < loaded.length; i++) {
            loaded[i] = i < saved.length ? saved[i] : 0;
        }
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
