package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.ship.Depot;
import io.github.yol17.finalera.ship.Supply;
import io.github.yol17.finalera.ship.Upgrade;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Muestra en qué nivel está el depósito. El dato de verdad está en {@link Depot}; esto es una copia para que el cliente lo vea. */
public class DepotMouthBlockEntity extends BlockEntity implements Upgrade {
    private int stage;
    private int[] loaded = new int[Depot.KINDS];

    public DepotMouthBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DEPOT_MOUTH.get(), pos, state);
    }

    public void mirror(Depot depot) {
        int[] now = new int[Depot.KINDS];
        for (int i = 0; i < now.length; i++) {
            now[i] = depot.loaded(i);
        }
        if (stage == depot.level() && java.util.Arrays.equals(now, loaded)) {
            return;
        }
        stage = depot.level();
        loaded = now;
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public Component title() {
        return Component.translatable("screen.finalera.depot");
    }

    @Override
    public int stage() {
        return stage;
    }

    @Override
    public int levels() {
        return Depot.LEVELS;
    }

    @Override
    public Component describe(int level) {
        return Component.translatable("screen.finalera.depot." + level);
    }

    @Override
    public List<Supply> needs() {
        return Depot.needs(stage);
    }

    @Override
    public int loaded(int kind) {
        return loaded[kind];
    }

    @Override
    public boolean load(Player player) {
        Depot depot = level instanceof ServerLevel server ? Depot.at(server, worldPosition) : null;
        if (depot == null) {
            return false;
        }
        int before = depot.level();
        boolean any = depot.load(player);
        if (any || depot.level() > before) {
            level.playSound(null, worldPosition, depot.level() > before ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.9F, 0.8F);
        }
        mirror(depot);
        return any;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Stage", stage);
        tag.putIntArray("Loaded", loaded);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stage = tag.getInt("Stage");
        loaded = java.util.Arrays.copyOf(tag.getIntArray("Loaded"), Depot.KINDS);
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
