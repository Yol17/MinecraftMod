package io.github.yol17.finalera.ship;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Muda todo lo que hay en la burbuja a otra época: bloques, lo que guardan adentro, animales y jugadores. */
public final class Voyage {
    /** Sin avisar a los vecinos ni soltar objetos: nada se tiene que romper a mitad de la mudanza. */
    static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    private record Piece(BlockPos offset, BlockState state, CompoundTag data) {
    }

    /** Devuelve los que viajaron. Primero se copia, después se muda a los vivos y recién al final se vacía el lugar viejo. */
    public static List<Entity> move(ServerLevel from, Bubble old, ServerLevel to, BlockPos core) {
        BoundingBox box = old.box();
        List<Piece> pieces = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockEntity holder = from.getBlockEntity(pos);
            pieces.add(new Piece(pos.subtract(old.core()), from.getBlockState(pos), holder == null ? null : holder.saveWithoutMetadata(from.registryAccess())));
        }
        Landing.clear(to, new Bubble(core, old.half()));
        for (Piece piece : pieces) {
            BlockPos pos = core.offset(piece.offset);
            to.removeBlockEntity(pos);
            to.setBlock(pos, piece.state, QUIET);
            BlockEntity holder = piece.data == null ? null : to.getBlockEntity(pos);
            if (holder != null) {
                holder.loadWithComponents(piece.data, to.registryAccess());
                holder.setChanged();
                to.sendBlockUpdated(pos, piece.state, piece.state, Block.UPDATE_CLIENTS);
            }
        }
        List<Entity> travelers = new ArrayList<>(from.getEntities((Entity) null, old.area(), entity -> !entity.isSpectator()));
        travelers.stream().filter(Player.class::isInstance).toList().forEach(Entity::stopRiding);
        travelers.removeIf(Entity::isPassenger);
        Vec3 shift = Vec3.atLowerCornerOf(core.subtract(old.core()));
        List<Entity> arrived = new ArrayList<>();
        for (Entity traveler : travelers) {
            Entity there = carry(traveler, to, traveler.position().add(shift));
            if (there != null) {
                arrived.add(there);
            }
            System.out.println("BIOMA aa mudanza " + traveler + " -> " + there + " removido " + (there == null ? "-" : there.getRemovalReason() + " encontrado " + to.getEntity(there.getUUID())));
        }
        for (Piece piece : pieces) {
            BlockPos pos = old.core().offset(piece.offset);
            if (!piece.state.isAir()) {
                from.removeBlockEntity(pos);
                from.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
            }
        }
        return arrived;
    }

    /** Lleva a uno. La pantalla del viaje tapa la llegada, así que mientras tanto nada lo lastima. */
    public static Entity carry(Entity traveler, ServerLevel to, Vec3 spot) {
        if (traveler instanceof Player player) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 220, 4, false, false));
        }
        return traveler.changeDimension(new DimensionTransition(to, spot, Vec3.ZERO, traveler.getYRot(), traveler.getXRot(), DimensionTransition.PLACE_PORTAL_TICKET));
    }

    private Voyage() {
    }
}
