package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.world.TreeFall;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

/** Un árbol que se cae: primero cruje, después gira sobre el pie y al tocar el suelo queda el tronco acostado. */
public class FallingTree extends Entity implements IEntityWithComplexSpawn {
    public record Piece(BlockPos at, BlockState state) {
    }

    /** Lo que dura el crujido, y lo que tarda en llegar al suelo. */
    public static final int CREAK = 60;
    public static final int FALL = 52;
    private static final EntityDataAccessor<Integer> SINCE = SynchedEntityData.defineId(FallingTree.class, EntityDataSerializers.INT);
    private List<Piece> pieces = List.of();
    private double way;
    private int age;

    public FallingTree(EntityType<? extends FallingTree> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** "pieces" va contado desde el pie del tronco. */
    public void setUp(List<Piece> pieces, double way) {
        this.pieces = List.copyOf(pieces);
        this.way = way;
    }

    public List<Piece> pieces() {
        return pieces;
    }

    public int tall() {
        return pieces.stream().mapToInt(piece -> piece.at().getY()).max().orElse(0);
    }

    public double way() {
        return way;
    }

    /** Cuánto se inclinó, en radianes, o menos uno si todavía está parado. */
    public float lean(float partial) {
        float since = entityData.get(SINCE) < 0 ? -1.0F : tickCount - entityData.get(SINCE) + partial;
        return since < 0.0F ? -1.0F : (float) (Math.PI / 2.0 * Math.pow(Math.min(1.0, since / FALL), 2.4));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SINCE, -1);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (SINCE.equals(key) && level().isClientSide && entityData.get(SINCE) >= 0) {
            // En cada lado el reloj es otro.
            tickCount = entityData.get(SINCE);
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        age++;
        BlockPos foot = blockPosition();
        if (age < CREAK) {
            if (age % 14 == 1) {
                level.playSound(null, foot.above(3), SoundEvents.WOODEN_TRAPDOOR_OPEN, SoundSource.WEATHER, 3.0F, 0.45F + random.nextFloat() * 0.12F);
                level.playSound(null, foot.above(3), SoundEvents.WOOD_BREAK, SoundSource.WEATHER, 2.4F, 0.5F);
            }
            return;
        }
        if (age == CREAK) {
            // Entre el crujido y la caída puede haber llegado alguien.
            if (!TreeFall.isFree(level, foot, pieces, way) || !TreeFall.lift(level, foot, pieces)) {
                discard();
                return;
            }
            entityData.set(SINCE, tickCount);
            level.playSound(null, foot.above(2), SoundEvents.WOOD_BREAK, SoundSource.WEATHER, 4.0F, 0.35F);
        } else if (age >= CREAK + FALL) {
            TreeFall.land(level, foot, pieces, way);
            level.playSound(null, foot, SoundEvents.WOOD_FALL, SoundSource.WEATHER, 5.0F, 0.4F);
            level.playSound(null, foot, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.WEATHER, 2.5F, 0.6F);
            discard();
        }
    }

    public boolean isFalling() {
        return age >= CREAK;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160.0 * 160.0;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        List<Piece> read = new ArrayList<>();
        for (Tag each : tag.getList("Pieces", Tag.TAG_COMPOUND)) {
            CompoundTag piece = (CompoundTag) each;
            read.add(new Piece(BlockPos.of(piece.getLong("At")), NbtUtils.readBlockState(level().holderLookup(BuiltInRegistries.BLOCK.key()), piece.getCompound("State"))));
        }
        setUp(read, tag.getDouble("Way"));
        // Si se cortó a la mitad, al volver ya está en el suelo.
        age = tag.getInt("Age") >= CREAK ? CREAK + FALL - 1 : tag.getInt("Age");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        ListTag all = new ListTag();
        for (Piece piece : pieces) {
            CompoundTag one = new CompoundTag();
            one.putLong("At", piece.at.asLong());
            one.put("State", NbtUtils.writeBlockState(piece.state));
            all.add(one);
        }
        tag.put("Pieces", all);
        tag.putDouble("Way", way);
        tag.putInt("Age", age);
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
        buffer.writeDouble(way);
        buffer.writeVarInt(pieces.size());
        for (Piece piece : pieces) {
            buffer.writeBlockPos(piece.at);
            buffer.writeVarInt(Block.getId(piece.state));
        }
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf buffer) {
        way = buffer.readDouble();
        int many = buffer.readVarInt();
        List<Piece> read = new ArrayList<>(many);
        for (int i = 0; i < many; i++) {
            read.add(new Piece(buffer.readBlockPos(), Block.stateById(buffer.readVarInt())));
        }
        pieces = read;
    }
}
