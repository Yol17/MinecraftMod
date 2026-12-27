package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModTags;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Saurópodo de manada: tranquilo hasta que lo molestan. Sus púas lastiman a quien lo ataca y puede cargar un cofre. */
public class Amargasaurus extends AnimatedDinosaur {
    private static final EntityDataAccessor<Boolean> CHEST = SynchedEntityData.defineId(Amargasaurus.class, EntityDataSerializers.BOOLEAN);
    public static final float THORN_DAMAGE = 3.0F;

    private final SimpleContainer cargo = new SimpleContainer(27) {
        @Override
        public boolean stillValid(Player player) {
            return isAlive() && player.distanceToSqr(Amargasaurus.this) < 64.0;
        }
    };

    public Amargasaurus(EntityType<? extends Amargasaurus> type, Level level) {
        super(type, level, 0.0713, 0.1725, "graze", "warn", "attack");
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 80.0).add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.ATTACK_DAMAGE, 8.0).add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.STEP_HEIGHT, 1.1).add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    public Species species() {
        return Species.AMARGASAURUS;
    }

    @Override
    protected TagKey<Item> foodTag() {
        return ModTags.AMARGASAURUS_FOOD;
    }

    @Override
    protected double fullHealth() {
        return 80.0;
    }

    @Override
    protected boolean isMountSpecies() {
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CHEST, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.4, true));
        goalSelector.addGoal(3, new WarnGoal(8.0));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new FollowGoal(1.3, 11.0F, 5.0F));
        goalSelector.addGoal(6, new PersonalSpaceGoal(8.0, 1.0));
        goalSelector.addGoal(6, new SleepGoal());
        goalSelector.addGoal(7, new GrazeGoal(ModTags.GRAZEABLE));
        goalSelector.addGoal(8, new HerdGoal(20.0));
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 10.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        // Si atacan a uno, responde toda la manada.
        targetSelector.addGoal(2, new HurtByTargetGoal(this).setAlertOthers());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && !isBaby() && !source.is(DamageTypeTags.AVOIDS_GUARDIAN_THORNS)
                && source.getDirectEntity() instanceof LivingEntity attacker && attacker != this) {
            attacker.hurt(damageSources().thorns(this), THORN_DAMAGE);
        }
        return hurt;
    }

    /** El cuello y la cola llegan más lejos que el cuerpo. */
    @Override
    protected AABB getAttackBoundingBox() {
        return super.getAttackBoundingBox().inflate(1.2, 0.0, 1.2);
    }

    // --- carga ---

    public boolean hasChest() {
        return entityData.get(CHEST);
    }

    public SimpleContainer getCargo() {
        return cargo;
    }

    public boolean canCarry() {
        return isClone() && !isBaby() && getGenome() >= 60 && getTrust() >= TRUST_OBEY;
    }

    public void equipChest() {
        entityData.set(CHEST, true);
        playSound(SoundEvents.DONKEY_CHEST, 1.0F, 0.8F);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(Items.CHEST) && !hasChest() && isOwnedBy(player)) {
            if (!level().isClientSide) {
                if (canCarry()) {
                    stack.consume(1, player);
                    equipChest();
                } else {
                    player.displayClientMessage(Component.translatable("message.finalera.cannot_carry", getTrust(), TRUST_OBEY), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    @Override
    protected void touch(Player player) {
        if (hasChest() && player.isSecondaryUseActive() && isOwnedBy(player)) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> ChestMenu.threeRows(id, inventory, cargo), getDisplayName()));
        } else {
            super.touch(player);
        }
    }

    @Override
    protected void dropEquipment() {
        super.dropEquipment();
        if (hasChest() && !level().isClientSide) {
            spawnAtLocation(Items.CHEST);
            cargo.removeAllItems().forEach(this::spawnAtLocation);
            entityData.set(CHEST, false);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Chest", hasChest());
        if (hasChest()) {
            tag.put("Cargo", ContainerHelper.saveAllItems(new CompoundTag(), cargo.getItems(), registryAccess()));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(CHEST, tag.getBoolean("Chest"));
        ContainerHelper.loadAllItems(tag.getCompound("Cargo"), cargo.getItems(), registryAccess());
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isSleeping() ? null : SoundEvents.CAMEL_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CAMEL_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CAMEL_DEATH;
    }

    @Override
    protected void playWarningSound() {
        playSound(SoundEvents.CAMEL_DASH, 1.6F, 0.5F);
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * (isBaby() ? 0.8F : 0.55F);
    }
}
