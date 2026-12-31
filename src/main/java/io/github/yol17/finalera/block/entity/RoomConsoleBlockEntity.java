package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.ship.Room;
import io.github.yol17.finalera.ship.Depot;
import io.github.yol17.finalera.ship.Supply;
import io.github.yol17.finalera.ship.Upgrade;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Guarda qué tan grande es una sala y lo que ya se juntó para agrandarla. */
public class RoomConsoleBlockEntity extends BlockEntity implements Upgrade {
    /** En cuántos ticks se abre una sala, más o menos. */
    private static final int OPENING = 90;
    private Room room = Room.WORKSHOP;
    private int stage;
    private final int[] loaded = new int[Room.KINDS];
    private boolean growing;
    /** Falso en las salas hechas antes de que hubiera forja, mesa de genes y adornos. */
    private boolean dressed;
    private List<Interior.Change> pending;
    private int done;

    public RoomConsoleBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ROOM_CONSOLE.get(), pos, state);
    }

    public void assign(Room room) {
        this.room = room;
        sync();
    }

    public Room room() {
        return room;
    }

    public int stage() {
        return stage;
    }

    public boolean isGrowing() {
        return growing;
    }

    public int loaded(int kind) {
        return loaded[kind];
    }

    /** Vacío si ya no se puede agrandar. */
    public List<Supply> needs() {
        return stage >= room.open() ? List.of() : room.needs(stage + 1);
    }

    @Override
    public Component title() {
        return room.title();
    }

    @Override
    public int levels() {
        return room.levels();
    }

    @Override
    public Component describe(int level) {
        return room.describe(level);
    }

    @Override
    public boolean isOpen() {
        return room.isOpen();
    }

    @Override
    public boolean canGrow() {
        return !growing && room.isOpen() && stage < room.open();
    }

    /** Devuelve lo que ya se había puesto para el nivel que sigue, si lo que pide cambió. */
    public List<ItemStack> refund(boolean changed) {
        List<ItemStack> back = new java.util.ArrayList<>();
        if (changed && stage < 3) {
            List<Supply> old = Room.before(room, stage + 1);
            for (int i = 0; i < old.size() && i < loaded.length; i++) {
                for (int left = loaded[i]; left > 0; left -= old.get(i).stack().getMaxStackSize()) {
                    back.add(new ItemStack(old.get(i).item(), Math.min(left, old.get(i).stack().getMaxStackSize())));
                }
            }
            Arrays.fill(loaded, 0);
            sync();
        }
        return back;
    }

    /** La sala ya tiene la forma de su nivel, aunque estuviera a medio crecer. */
    public void settle() {
        growing = false;
        dressed = true;
        pending = null;
        sync();
    }

    @Override
    public Component perk() {
        return Component.translatable("screen.finalera.saves");
    }

    /** Toma del inventario lo que haga falta. Con todo puesto, la sala crece. */
    public boolean load(Player player) {
        if (!canGrow()) {
            return false;
        }
        boolean any = Supply.gather(player, needs(), loaded, Depot.supplier(player));
        boolean full = Supply.isFull(needs(), loaded);
        if (full || player.isCreative()) {
            grow();
        } else if (any) {
            level.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 0.8F, 1.1F);
        }
        sync();
        return any;
    }

    public void grow() {
        if (level instanceof ServerLevel server) {
            Interior.undress(server, Interior.centerOf(worldPosition), room, stage);
        }
        stage++;
        dressed = true;
        growing = true;
        pending = null;
        Arrays.fill(loaded, 0);
        level.playSound(null, worldPosition, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 0.7F);
        sync();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, RoomConsoleBlockEntity console) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (!console.growing && !console.dressed && console.stage > 0) {
            console.dressed = true;
            Interior.renew(server, Interior.centerOf(pos), console.room, console.stage);
            console.sync();
        }
        if (!console.growing) {
            return;
        }
        BlockPos center = Interior.centerOf(pos);
        if (console.pending == null) {
            console.pending = Interior.changes(center, console.room, console.stage);
            console.done = 0;
        }
        int many = Math.max(20, console.pending.size() / OPENING);
        for (int i = 0; i < many && console.done < console.pending.size(); i++, console.done++) {
            Interior.Change change = console.pending.get(console.done);
            Interior.apply(server, console.room, console.stage, change);
            if (console.done % 40 == 0) {
                server.sendParticles(ParticleTypes.END_ROD, change.pos().getX() + 0.5, change.pos().getY() + 0.5, change.pos().getZ() + 0.5, 2, 0.4, 0.4, 0.4, 0.02);
            }
        }
        if (server.getGameTime() % 6L == 0L) {
            level.playSound(null, pos, SoundEvents.CALCITE_PLACE, SoundSource.BLOCKS, 1.0F, 0.6F + console.done / (float) console.pending.size() * 0.6F);
        }
        if (console.done >= console.pending.size()) {
            console.growing = false;
            console.pending = null;
            Interior.furnish(server, center, console.room, console.stage);
            Interior.dress(server, center, console.room, console.stage);
            Interior.settleIn(server, center, console.room, console.stage);
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.7F, 0.8F);
            console.sync();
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
        tag.putString("Room", room.id);
        tag.putInt("Stage", stage);
        tag.putIntArray("Loaded", loaded);
        tag.putBoolean("Growing", growing);
        tag.putBoolean("Dressed", dressed);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (Room any : Room.values()) {
            // Donde iba a ir la sala de titanes ahora está la galería.
            if (any.id.equals(tag.getString("Room").equals("titans") ? "gallery" : tag.getString("Room"))) {
                room = any;
            }
        }
        stage = tag.getInt("Stage");
        growing = tag.getBoolean("Growing");
        dressed = tag.getBoolean("Dressed");
        int[] saved = tag.getIntArray("Loaded");
        for (int i = 0; i < loaded.length; i++) {
            loaded[i] = i < saved.length ? saved[i] : 0;
        }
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
