package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.registry.ModParticles;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/** Un animal muerto que dejó la marea. No es un ser vivo: no se mueve, no tiene sangre y se aprovecha una sola vez. */
public class Stranded extends Entity {
    public enum Kind {
        DRACOPRISTIS(ModEntities.DRACOPRISTIS, 1.3F, 0.45F, 1.25F),
        /** La concha sola: el animal ya no está. */
        ORTHOCONE(ModEntities.ORTHOCONE, 1.3F, 0.5F, 1.25F),
        EDESTUS(ModEntities.EDESTUS, 3.4F, 1.5F, 1.8F);

        public final Supplier<? extends EntityType<? extends Mob>> type;
        final EntityDimensions box;
        public final float size;

        Kind(Supplier<? extends EntityType<? extends Mob>> type, float width, float height, float size) {
            this.type = type;
            this.box = EntityDimensions.fixed(width, height);
            this.size = size;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(Stranded.class, EntityDataSerializers.INT);
    private int hits;

    public Stranded(EntityType<? extends Stranded> type, Level level) {
        super(type, level);
    }

    public Kind kind() {
        return Kind.values()[Math.floorMod(entityData.get(KIND), Kind.values().length)];
    }

    public void setKind(Kind kind) {
        entityData.set(KIND, kind.ordinal());
        refreshDimensions();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return kind().box;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setKind(Kind.values()[Math.floorMod(tag.getInt("Kind"), Kind.values().length)]);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Kind", kind().ordinal());
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        double reach = (kind() == Kind.EDESTUS ? 190.0 : 80.0) * getViewScale();
        return distance < reach * reach;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (kind() != Kind.ORTHOCONE && random.nextInt(5) == 0) {
                level().addParticle(ModParticles.GNAT.get(), getX() + (random.nextDouble() - 0.5) * getBbWidth(), getY() + 0.3 + random.nextDouble() * 0.9, getZ() + (random.nextDouble() - 0.5) * getBbWidth(), 0.0, 0.0, 0.0);
            }
            return;
        }
        if (tickCount % 20 == 0 && level().getBlockState(blockPosition().below()).getCollisionShape(level(), blockPosition().below()).isEmpty() && level().getBlockState(blockPosition()).getCollisionShape(level(), blockPosition()).isEmpty()) {
            // Le sacaron el suelo.
            setPos(getX(), Math.floor(getY()) - 1.0, getZ());
        }
        if (tickCount % 100 == 0 && kind() != Kind.ORTHOCONE) {
            feed((ServerLevel) level());
        }
    }

    /** Los bichos de cerca vienen a comer; si no quedó ninguno y hay alguien mirando, de vez en cuando aparece otro. */
    private void feed(ServerLevel level) {
        if (!level.hasNearbyAlivePlayer(getX(), getY(), getZ(), 48.0)) {
            return;
        }
        List<WildAnimal> bugs = level.getEntitiesOfClass(WildAnimal.class, getBoundingBox().inflate(12.0, 4.0, 12.0), bug -> bug instanceof Eophrynus || bug instanceof Eoscorpius);
        double far = getBbWidth() * 0.5 + 0.5;
        for (WildAnimal bug : bugs) {
            if (bug.getTarget() == null && bug.distanceToSqr(this) > (far + 0.8) * (far + 0.8)) {
                double angle = random.nextDouble() * Math.PI * 2.0;
                bug.getNavigation().moveTo(getX() + Math.cos(angle) * far, getY(), getZ() + Math.sin(angle) * far, 1.0);
            }
        }
        if (bugs.size() < 2 && random.nextInt(4) == 0) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            BlockPos pos = BlockPos.containing(getX() + Math.cos(angle) * (far + 1.0), getY() + 0.1, getZ() + Math.sin(angle) * (far + 1.0));
            if (level.isEmptyBlock(pos) && level.getBlockState(pos.below()).isSolid()) {
                ModEntities.EOPHRYNUS.get().spawn(level, pos, MobSpawnType.EVENT);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || !(source.getEntity() instanceof Player player)) {
            return false;
        }
        hits++;
        playSound(kind() == Kind.ORTHOCONE ? SoundEvents.SHULKER_BOX_CLOSE : SoundEvents.SLIME_ATTACK, 0.8F, 0.7F);
        if (hits >= 4 || player.isCreative()) {
            harvest(source, player);
        }
        return true;
    }

    /** Suelta lo mismo que vivo, una vez, y se termina. */
    public List<ItemStack> harvest(DamageSource source, Player player) {
        ServerLevel level = (ServerLevel) level();
        List<ItemStack> drops = List.of(ModItems.NACRE_SHELL.toStack());
        if (kind() != Kind.ORTHOCONE) {
            Entity animal = kind().type.get().create(level);
            animal.setPos(position());
            LootParams.Builder params = new LootParams.Builder(level).withParameter(LootContextParams.THIS_ENTITY, animal).withParameter(LootContextParams.ORIGIN, position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, source).withOptionalParameter(LootContextParams.ATTACKING_ENTITY, player).withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, player)
                    .withOptionalParameter(LootContextParams.LAST_DAMAGE_PLAYER, player);
            drops = level.getServer().reloadableRegistries().getLootTable(kind().type.get().getDefaultLootTable()).getRandomItems(params.create(LootContextParamSets.ENTITY));
        }
        drops.forEach(stack -> spawnAtLocation(stack, 0.3F));
        playSound(SoundEvents.GENERIC_SPLASH, 0.5F, 0.6F);
        discard();
        return drops;
    }

    @Override
    protected MovementEmission getMovementEmission() {
        return MovementEmission.NONE;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    public void setDeltaMovement(Vec3 motion) {
    }
}
