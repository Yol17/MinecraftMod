package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.item.RiftCellItem;
import io.github.yol17.finalera.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Las celdas enchufadas en el puente. Se vacían de a poco en la batería; con la batería llena, lo que sobra queda de reserva. */
public class CellDockBlockEntity extends BlockEntity {
    public static final int SLOTS = 3;
    /** Cuánto pasa cada vez. */
    private static final int FLOW = 2;
    private final NonNullList<ItemStack> cells = NonNullList.withSize(SLOTS, ItemStack.EMPTY);

    public CellDockBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CELL_DOCK.get(), pos, state);
    }

    public ItemStack cell(int slot) {
        return cells.get(slot);
    }

    /** Se queda con una. Falso si no hay lugar. */
    public boolean put(ItemStack stack) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (cells.get(slot).isEmpty() && !stack.isEmpty()) {
                cells.set(slot, stack.split(1));
                sync();
                return true;
            }
        }
        return false;
    }

    /** Devuelve la más gastada, o nada. */
    public ItemStack take() {
        int best = -1;
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!cells.get(slot).isEmpty() && (best < 0 || RiftCellItem.charge(cells.get(slot)) < RiftCellItem.charge(cells.get(best)))) {
                best = slot;
            }
        }
        if (best < 0) {
            return ItemStack.EMPTY;
        }
        ItemStack cell = cells.set(best, ItemStack.EMPTY);
        sync();
        return cell;
    }

    /** Pasa un poco de la primera que tenga algo. */
    public void drain(TimeMachineBlockEntity machine) {
        for (int slot = 0; slot < SLOTS && machine.energy() < 100; slot++) {
            ItemStack cell = cells.get(slot);
            int moved = Math.min(Math.min(FLOW, RiftCellItem.charge(cell)), 100 - machine.energy());
            if (cell.isEmpty() || moved <= 0) {
                continue;
            }
            // Una celda nueva en vez de cambiar la misma: así el cambio viaja al cliente.
            ItemStack less = cell.copy();
            RiftCellItem.setCharge(less, RiftCellItem.charge(cell) - moved);
            cells.set(slot, less);
            machine.setEnergy(machine.energy() + moved);
            sync();
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.2, worldPosition.getZ() + 0.2 + slot * 0.3, 2, 0.05, 0.15, 0.05, 0.02);
                if (RiftCellItem.charge(less) == 0 || machine.energy() >= 100) {
                    server.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.8F, 1.2F);
                } else if (machine.energy() % 10 < FLOW) {
                    server.playSound(null, worldPosition, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8F, 0.6F + machine.energy() * 0.008F);
                }
            }
            return;
        }
    }

    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, cells, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        cells.clear();
        ContainerHelper.loadAllItems(tag, cells, registries);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
