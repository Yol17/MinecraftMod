package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.block.entity.TimeMachineBlockEntity;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.world.Era;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;

/** Las máquinas de versiones anteriores tenían la casita afuera. La primera vez que se las encuentra, se les hace el interior y se muda lo que guardaban. */
public final class Migration {
    public static void run(ServerLevel level, TimeMachineBlockEntity old) {
        UUID id = old.ship();
        BlockPos core = old.getBlockPos();
        Fleet fleet = Fleet.get(level.getServer());
        if (Interior.machine(level.getServer(), id) != null) {
            return;
        }
        Era era = Era.of(level.dimension());
        List<ItemStack> kept = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(core.offset(-2, 0, -1), core.offset(3, 2, 1))) {
            BlockState state = level.getBlockState(pos);
            if (level.getBlockEntity(pos) instanceof Container box) {
                for (int slot = 0; slot < box.getContainerSize(); slot++) {
                    if (!box.getItem(slot).isEmpty()) {
                        kept.add(box.removeItemNoUpdate(slot));
                    }
                }
            }
            // El horno, la mesa, el cofre y la cama ya vienen con el interior.
            boolean ours = state.isAir() || state.is(ModBlocks.TIME_MACHINE.get()) || state.is(Blocks.CRAFTING_TABLE) || state.is(Blocks.FURNACE) || state.is(Blocks.CHEST)
                    || state.is(Blocks.ORANGE_BED) || state.is(ModBlocks.AMMONITE_SHELL.get()) || state.is(ModBlocks.AMMONITE_RIB.get());
            if (!ours && !new ItemStack(state.getBlock()).isEmpty()) {
                kept.add(new ItemStack(state.getBlock()));
            }
        }
        ServerLevel inside = Interior.level(level.getServer());
        BlockPos center = Interior.center(fleet.slot(id));
        TimeMachineBlockEntity machine = Interior.build(inside, center);
        machine.launch(id, era, old.isFree() || era == null ? Era.values().length - 1 : era.ordinal(), old.isFree(), old.origin(), core);
        machine.inherit(old.cargo());
        Interior.stock(inside, center);
        machine.setEnergy(20);
        Interior.store(inside, center, kept);
        List<ServerPlayer> crew = level.getEntitiesOfClass(ServerPlayer.class, new AABB(core).inflate(4.0, 3.0, 3.0));
        for (BlockPos pos : BlockPos.betweenClosed(core.offset(-3, 0, -2), core.offset(4, 6, 2))) {
            level.removeBlockEntity(pos);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Voyage.QUIET);
        }
        Shell.build(level, core, Shell.SMALL);
        fleet.reshape(id, Shell.SMALL);
        fleet.moved(id, level.dimension(), core);
        for (ServerPlayer player : crew) {
            player.stopRiding();
            player.changeDimension(new DimensionTransition(inside, Interior.threshold(center), net.minecraft.world.phys.Vec3.ZERO, 90.0F, 0.0F, DimensionTransition.PLACE_PORTAL_TICKET));
        }
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            if (fleet.belongs(player.getUUID(), id)) {
                player.sendSystemMessage(Component.translatable("message.finalera.moved_in"));
            }
        }
    }

    private Migration() {
    }
}
