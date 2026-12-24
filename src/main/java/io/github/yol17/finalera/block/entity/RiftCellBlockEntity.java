package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.block.RiftCellBlock;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.registry.ModDataComponents;
import io.github.yol17.finalera.ship.Sources;
import io.github.yol17.finalera.world.Source;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class RiftCellBlockEntity extends BlockEntity {
    /** Una celda se llena hasta donde da la fuente en un minuto. */
    private static final int SECONDS = 60;
    private int charge;
    private int waited;

    public RiftCellBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RIFT_CELL.get(), pos, state);
    }

    public int charge() {
        return charge;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RiftCellBlockEntity cell) {
        if (++cell.waited % 20 != 0 || !(level instanceof ServerLevel server)) {
            return;
        }
        Source source = Sources.at(server, pos);
        // En el cerro carga de a golpes, con cada rayo.
        if (source == null || source == Source.STORM || cell.charge >= source.limit) {
            return;
        }
        int second = cell.waited / 20;
        int amount = source.limit * second / SECONDS - source.limit * (second - 1) / SECONDS;
        if (amount > 0) {
            cell.receive(amount, source.limit);
        }
        server.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.05);
    }

    public void receive(int amount, int limit) {
        int before = charge;
        charge = Math.max(charge, Math.min(limit, charge + amount));
        if (charge == before) {
            return;
        }
        setChanged();
        level.setBlock(worldPosition, getBlockState().setValue(RiftCellBlock.FILL, RiftCellBlock.fill(charge)), 3);
        if (charge >= limit) {
            level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 1.4F);
        }
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput components) {
        super.applyImplicitComponents(components);
        charge = components.getOrDefault(ModDataComponents.CHARGE.get(), 0);
    }

    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (charge > 0) {
            components.set(ModDataComponents.CHARGE.get(), charge);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        charge = tag.getInt("Charge");
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Charge", charge);
    }
}
