package io.github.yol17.finalera.entity;

import io.github.yol17.finalera.registry.ModEntities;
import io.github.yol17.finalera.registry.ModTags;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Herbívoro chico y nervioso. Los salvajes nunca se domestican; los clones reconocen a quien los cría
 * y obedecen según la confianza que le tengan.
 */
public class Gasparinisaura extends TamableAnimal {
    public static final int MAX_TRUST = 100;
    /** Un salvaje se acostumbra a verte, pero no pasa de acá. */
    public static final int WILD_TRUST_CAP = 30;
    public static final int TRUST_CALM = 20;
    public static final int TRUST_FOLLOW = 25;
    public static final int TRUST_OBEY = 70;
    public static final int COMPLETE_GENOME = 100;
    private static final int TICKS_PER_HUNGER = 240;
    private static final int TICKS_PER_NEGLECT = 1200;
    /** Cada cuánto suma confianza una caricia. */
    public static final int PET_COOLDOWN = 600;

    private static final EntityDataAccessor<Boolean> CLONE = SynchedEntityData.defineId(Gasparinisaura.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> SLEEPING = SynchedEntityData.defineId(Gasparinisaura.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> GRAZING = SynchedEntityData.defineId(Gasparinisaura.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> TRUST = SynchedEntityData.defineId(Gasparinisaura.class, EntityDataSerializers.INT);

    private int genome = COMPLETE_GENOME;
    /** 0 es muerto de hambre y 100, satisfecho. */
    private int food = 60;
    private long nextPet;

    public Gasparinisaura(EntityType<? extends Gasparinisaura> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 16.0).add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLONE, false);
        builder.define(SLEEPING, false);
        builder.define(GRAZING, false);
        builder.define(TRUST, 0);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.7));
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Player.class, 9.0F, 1.2, 1.6, this::fears));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Monster.class, 8.0F, 1.2, 1.6));
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Wolf.class, 10.0F, 1.2, 1.6));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.2, 6.0F, 2.5F) {
            @Override
            public boolean canUse() {
                return getTrust() >= TRUST_FOLLOW && super.canUse();
            }
        });
        goalSelector.addGoal(6, new SleepGoal());
        goalSelector.addGoal(7, new GrazeGoal());
        goalSelector.addGoal(8, new HerdGoal());
        goalSelector.addGoal(9, new WaterAvoidingRandomStrollGoal(this, 1.0));
        goalSelector.addGoal(10, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(11, new RandomLookAroundGoal(this));
    }

    /** Agacharse permite acercarse; correr lo espanta desde lejos. */
    private boolean fears(LivingEntity entity) {
        if (!(entity instanceof Player player) || player.isCreative() || player.isSpectator()
                || isOwnedBy(player) || getTrust() >= TRUST_CALM) {
            return false;
        }
        double alarm = player.isSprinting() ? 9.0 : player.isCrouching() ? 2.0 : 5.0;
        return distanceToSqr(player) < alarm * alarm;
    }

    // --- clonación y vínculo ---

    /** Convierte a esta cría en un clon con el ADN indicado (0 si solo tiene ADN de fósil). */
    public void becomeClone(int genome) {
        entityData.set(CLONE, true);
        this.genome = Mth.clamp(genome, 0, COMPLETE_GENOME);
        applyGenome();
        setHealth(getMaxHealth());
    }

    /** El primer jugador que ve al nacer pasa a ser su referente. */
    public void imprint(Player player) {
        if (isClone() && getOwnerUUID() == null) {
            tame(player);
            addTrust(40);
            setFood(40);
        }
    }

    private void applyGenome() {
        getAttribute(Attributes.SCALE).setBaseValue(genome >= 60 ? 1.0 : 0.75);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(genome >= COMPLETE_GENOME ? 16.0 : genome >= 30 ? 12.0 : 8.0);
    }

    public boolean isClone() {
        return entityData.get(CLONE);
    }

    public int getGenome() {
        return genome;
    }

    public int getTrust() {
        return entityData.get(TRUST);
    }

    public void addTrust(int amount) {
        entityData.set(TRUST, Mth.clamp(getTrust() + amount, 0, isClone() ? MAX_TRUST : WILD_TRUST_CAP));
    }

    public int getFood() {
        return food;
    }

    public void setFood(int food) {
        this.food = Mth.clamp(food, 0, 100);
    }

    @Override
    public boolean isSleeping() {
        return entityData.get(SLEEPING);
    }

    public boolean isGrazing() {
        return entityData.get(GRAZING);
    }

    /** La domesticación depende de la clonación, no de darle de comer a un salvaje. */
    @Override
    public void applyTamingSideEffects() {
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(ModTags.GASPARINISAURA_FOOD);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack)) {
            if (!level().isClientSide) {
                feed(player, stack);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand == InteractionHand.MAIN_HAND && stack.isEmpty() && isClone()) {
            if (!level().isClientSide) {
                if (player.isSecondaryUseActive() || !isOwnedBy(player)) {
                    player.displayClientMessage(Component.translatable("message.finalera.status", getTrust(), food, genome), true);
                } else if (getTrust() >= TRUST_OBEY) {
                    setOrderedToSit(!isOrderedToSit());
                    navigation.stop();
                } else {
                    boolean gained = pet();
                    player.displayClientMessage(Component.translatable(food < 80 ? "message.finalera.hungry"
                            : gained ? "message.finalera.petted" : "message.finalera.calm", getTrust(), TRUST_OBEY), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    /** Una caricia suma confianza cada tanto. */
    public boolean pet() {
        long now = level().getGameTime();
        if (now < nextPet) {
            return false;
        }
        nextPet = now + PET_COOLDOWN;
        addTrust(4);
        showHearts();
        return true;
    }

    private void showHearts() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART, getX(), getY() + getBbHeight() + 0.2, getZ(), 3, 0.2, 0.1, 0.2, 0.0);
        }
    }

    public void feed(Player player, ItemStack stack) {
        boolean hungry = food < 80;
        boolean courting = !hungry && getAge() == 0 && canFallInLove() && canHaveYoung();
        if (!hungry && !courting && getHealth() >= getMaxHealth()) {
            player.displayClientMessage(Component.translatable("message.finalera.full", getTrust()), true);
            return;
        }
        stack.consume(1, player);
        playSound(SoundEvents.GENERIC_EAT, 0.6F, 1.6F);
        heal(3.0F);
        if (hungry) {
            setFood(food + 25);
            addTrust(isBaby() ? 10 : 6);
            if (isBaby()) {
                ageUp(AgeableMob.getSpeedUpSecondsWhenFeeding(-getAge()), true);
            }
            if (isClone() && getOwnerUUID() == null && getTrust() >= TRUST_FOLLOW) {
                tame(player);
            }
            showHearts();
            player.displayClientMessage(Component.translatable("message.finalera.fed", getTrust()), true);
        } else if (courting) {
            setInLove(player);
        }
    }

    // --- reproducción ---

    /** Los salvajes crían siempre; un clon, solo con el ADN completo. */
    public boolean canHaveYoung() {
        return genome >= COMPLETE_GENOME;
    }

    @Override
    public boolean canMate(Animal other) {
        return other != this && other instanceof Gasparinisaura mate && isInLove() && mate.isInLove()
                && canHaveYoung() && mate.canHaveYoung();
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        Gasparinisaura baby = ModEntities.GASPARINISAURA.get().create(level);
        // La cría solo hereda la posibilidad de vincularse si sus dos padres son clones.
        if (baby != null && isClone() && other instanceof Gasparinisaura mate && mate.isClone()) {
            baby.becomeClone(COMPLETE_GENOME);
            baby.addTrust((getTrust() + mate.getTrust()) / 5);
        }
        return baby;
    }

    // --- vida diaria ---

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % TICKS_PER_HUNGER == 0) {
            setFood(food - 1);
        }
        // La compañía también cuenta, mientras no pase hambre.
        if (isClone() && food > 30 && tickCount % 1200 == 0 && getOwner() != null && distanceToSqr(getOwner()) < 144.0) {
            addTrust(2);
        }
        if (food == 0 && isClone() && tickCount % TICKS_PER_NEGLECT == 0) {
            addTrust(-1);
        }
        if (isClone() && getTrust() >= TRUST_FOLLOW && !isSleeping() && tickCount % 60 == 0) {
            warnOfDanger();
        }
    }

    /** Avisa si hay un monstruo cerca. */
    private void warnOfDanger() {
        List<Monster> threats = level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(14.0), Mob::isAlive);
        if (!threats.isEmpty()) {
            getLookControl().setLookAt(threats.getFirst());
            playSound(SoundEvents.PARROT_HURT, 1.4F, 0.7F);
            ((ServerLevel) level()).sendParticles(ParticleTypes.NOTE, getX(), getY() + getBbHeight() + 0.3, getZ(), 1, 0, 0, 0, 1);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide) {
            entityData.set(SLEEPING, false);
            if (source.getEntity() instanceof Player) {
                addTrust(-15);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return isSleeping() ? null : SoundEvents.PARROT_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 0.65F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Clone", isClone());
        tag.putInt("Trust", getTrust());
        tag.putInt("Genome", genome);
        tag.putInt("Food", food);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(CLONE, tag.getBoolean("Clone"));
        entityData.set(TRUST, tag.getInt("Trust"));
        if (tag.contains("Genome")) {
            genome = tag.getInt("Genome");
            food = tag.getInt("Food");
        }
        float health = getHealth();
        if (isClone()) {
            applyGenome();
            setHealth(health);
        }
    }

    /** Duerme de noche, salvo que algo lo asuste. */
    private class SleepGoal extends Goal {
        SleepGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return level().isNight() && onGround() && getLastHurtByMob() == null && random.nextInt(reducedTickDelay(100)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return level().isNight() && isSleeping();
        }

        @Override
        public void start() {
            navigation.stop();
            entityData.set(SLEEPING, true);
        }

        @Override
        public void stop() {
            entityData.set(SLEEPING, false);
        }
    }

    /** Pasta cuando tiene hambre; los clones a veces encuentran semillas. */
    private class GrazeGoal extends Goal {
        private int ticks;

        GrazeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            BlockPos pos = blockPosition();
            return food < 75 && random.nextInt(reducedTickDelay(80)) == 0
                    && (level().getBlockState(pos).is(ModTags.GRAZEABLE) || level().getBlockState(pos.below()).is(ModTags.GRAZEABLE));
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0;
        }

        @Override
        public void start() {
            ticks = adjustedTickDelay(60);
            navigation.stop();
            entityData.set(GRAZING, true);
        }

        @Override
        public void tick() {
            if (--ticks == 0) {
                setFood(food + 15);
                playSound(SoundEvents.GENERIC_EAT, 0.4F, 1.5F);
                if (isClone() && !isBaby() && random.nextInt(3) == 0) {
                    spawnAtLocation(Items.WHEAT_SEEDS);
                }
            }
        }

        @Override
        public void stop() {
            entityData.set(GRAZING, false);
        }
    }

    /** Se mantiene cerca del grupo. El de menor número hace de líder. */
    private class HerdGoal extends Goal {
        private Gasparinisaura leader;

        HerdGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (random.nextInt(reducedTickDelay(40)) != 0) {
                return false;
            }
            leader = Gasparinisaura.this;
            for (Gasparinisaura other : level().getEntitiesOfClass(Gasparinisaura.class, getBoundingBox().inflate(16.0, 6.0, 16.0))) {
                if (other.getId() < leader.getId() && other.isClone() == isClone()) {
                    leader = other;
                }
            }
            return leader != Gasparinisaura.this && distanceToSqr(leader) > 49.0;
        }

        @Override
        public boolean canContinueToUse() {
            return leader.isAlive() && distanceToSqr(leader) > 16.0 && !navigation.isDone();
        }

        @Override
        public void start() {
            navigation.moveTo(leader, 1.1);
        }

        @Override
        public void stop() {
            leader = null;
        }
    }
}
