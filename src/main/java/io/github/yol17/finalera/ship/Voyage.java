package io.github.yol17.finalera.ship;

import io.github.yol17.finalera.entity.AncientAnimal;
import io.github.yol17.finalera.entity.Dinosaur;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.decoration.BlockAttachedEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/** Muda la base a otra época: lo construido, lo que guarda adentro, los jugadores y sus animales. */
public final class Voyage {
    /** Sin avisar a los vecinos ni soltar objetos: nada se tiene que romper a mitad de la mudanza. */
    static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;

    /** Devuelve los que viajaron. Primero se copia, después se muda a los vivos y recién al final se vacía el lugar viejo. */
    public static List<Entity> move(ServerLevel from, Bubble old, Cargo cargo, ServerLevel to, BlockPos core) {
        Map<BlockPos, CompoundTag> contents = new HashMap<>();
        cargo.pieces().keySet().forEach(offset -> {
            BlockEntity holder = from.getBlockEntity(old.core().offset(offset));
            if (holder != null) {
                contents.put(offset, holder.saveWithoutMetadata(from.registryAccess()));
            }
        });
        Landing.shoo(to, new Bubble(core, old.half()));
        BlockState soil = Landing.level(to, core, cargo.columns(), old.up());
        cargo.ground().forEach(offset -> to.setBlock(core.offset(offset), soil, QUIET));
        cargo.hollow().forEach(offset -> to.setBlock(core.offset(offset), Blocks.AIR.defaultBlockState(), QUIET));
        cargo.pieces().entrySet().stream().sorted(Comparator.comparingInt(piece -> piece.getKey().getY())).forEach(piece -> {
            BlockPos pos = core.offset(piece.getKey());
            BlockState state = piece.getValue();
            to.removeBlockEntity(pos);
            to.setBlock(pos, state, QUIET);
            CompoundTag data = contents.get(piece.getKey());
            BlockEntity holder = data == null ? null : to.getBlockEntity(pos);
            if (holder != null) {
                holder.loadWithComponents(data, to.registryAccess());
                holder.setChanged();
                to.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
            }
        });
        List<Entity> travelers = new ArrayList<>(from.getEntities((Entity) null, old.area(), entity -> !entity.isSpectator() && !isWild(entity)));
        travelers.stream().filter(Player.class::isInstance).toList().forEach(Entity::stopRiding);
        travelers.removeIf(Entity::isPassenger);
        Vec3 shift = Vec3.atLowerCornerOf(core.subtract(old.core()));
        List<Entity> arrived = new ArrayList<>();
        for (Entity traveler : travelers) {
            Entity there = carry(traveler, to, clear(traveler, to, shift));
            if (there != null) {
                arrived.add(there);
            }
        }
        for (BlockPos offset : cargo.pieces().keySet()) {
            BlockPos pos = old.core().offset(offset);
            from.removeBlockEntity(pos);
            from.setBlock(pos, Blocks.AIR.defaultBlockState(), QUIET);
        }
        return arrived;
    }

    /** Un animal de la época que justo andaba por ahí se queda. Con nombre, con rienda o domesticado, viaja. */
    private static boolean isWild(Entity entity) {
        boolean ownerless = entity instanceof Dinosaur dinosaur ? dinosaur.getOwnerUUID() == null && !dinosaur.isClone() : entity instanceof AncientAnimal;
        return ownerless && !entity.hasCustomName() && !((Mob) entity).isLeashed();
    }

    /** Si allá el suelo está más alto, sube hasta quedar afuera. */
    private static Vec3 clear(Entity traveler, ServerLevel to, Vec3 shift) {
        if (traveler instanceof BlockAttachedEntity) {
            return traveler.position().add(shift);
        }
        for (int rise = 0; rise <= 16; rise++) {
            if (to.noCollision(null, traveler.getBoundingBox().move(shift.add(0.0, rise, 0.0)).deflate(0.05))) {
                return traveler.position().add(shift).add(0.0, rise, 0.0);
            }
        }
        return traveler.position().add(shift);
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
