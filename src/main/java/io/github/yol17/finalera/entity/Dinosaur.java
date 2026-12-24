package io.github.yol17.finalera.entity;

import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Holder;
import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModTags;
import java.util.EnumSet;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.Vec3;

/**
 * Base común de los dinosaurios. Los salvajes nunca se domestican; los clones reconocen a quien los cría
 * y obedecen según la confianza que le tengan.
 */
public abstract class Dinosaur extends TamableAnimal {
    public static final int MAX_TRUST = 100;
    /** Un salvaje se acostumbra a verte, pero no pasa de acá. */
    public static final int WILD_TRUST_CAP = 30;
    public static final int TRUST_CALM = 20;
    public static final int TRUST_FOLLOW = 25;
    public static final int TRUST_OBEY = 70;
    public static final int TRUST_RIDE = 80;
    public static final int COMPLETE_GENOME = 100;
    /** Cada cuánto suma confianza una caricia. */
    public static final int PET_COOLDOWN = 600;
    private static final int MAX_HERD = 7;
    private static final int TICKS_PER_HUNGER = 240;
    private static final int TICKS_PER_NEGLECT = 1200;

    /** Lo que está haciendo, para que el modelo lo muestre. */
    public enum Action { NONE, GRAZE, SLEEP, WARN, CHARGE, STUN, WINDUP }

    private static final EntityDataAccessor<Boolean> CLONE = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> TRUST = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.INT);
    /** Lo que le agregó la mesa de genes: cero es nada; si no, el número del rasgo más uno. */
    private static final EntityDataAccessor<Integer> TRAIT = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> GENOME = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.INT);
    /** Crecimiento en veinteavos: 20 es adulto. */
    private static final EntityDataAccessor<Integer> GROWTH = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.INT);
    private static final int GROWTH_STEPS = 20;
    private static final ResourceLocation TRAIT_BOOST = ResourceLocation.fromNamespaceAndPath(FinalEra.MOD_ID, "trait");
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(Dinosaur.class, EntityDataSerializers.INT);

    /** 0 es muerto de hambre y 100, satisfecho. */
    private int food = 60;
    private long nextPet;

    protected Dinosaur(EntityType<? extends Dinosaur> type, Level level) {
        super(type, level);
    }

    public abstract Species species();

    protected abstract TagKey<Item> foodTag();

    protected abstract double fullHealth();

    /** Las especies que se montan, con ADN completo y confianza. */
    protected boolean isMountSpecies() {
        return false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(CLONE, false);
        builder.define(TRUST, 0);
        builder.define(GENOME, COMPLETE_GENOME);
        builder.define(TRAIT, 0);
        builder.define(ACTION, 0);
        builder.define(GROWTH, GROWTH_STEPS);
    }

    // --- crecimiento ---

    @Override
    public void setAge(int age) {
        super.setAge(age);
        if (!level().isClientSide) {
            int steps = age >= 0 ? GROWTH_STEPS : Mth.clamp((species().growthTicks + age) * GROWTH_STEPS / species().growthTicks, 0, GROWTH_STEPS - 1);
            if (entityData.get(GROWTH) != steps) {
                entityData.set(GROWTH, steps);
            }
        }
    }

    /** Cada especie nace con su propio tiempo por delante. */
    @Override
    public void setBaby(boolean baby) {
        setAge(baby ? -species().growthTicks : 0);
    }

    /** De 0 al nacer a 1 de adulto. */
    public float getGrowth() {
        return entityData.get(GROWTH) / (float) GROWTH_STEPS;
    }

    /** Crece de a poco, en vez de pegar un salto al llegar a adulto. */
    @Override
    public float getAgeScale() {
        return Mth.lerp(getGrowth(), species().hatchScale, 1.0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (GROWTH.equals(key)) {
            refreshDimensions();
        }
    }

    /** Memoria de la última pose dibujada. Solo la usa el cliente. */
    public final PoseMemory poseMemory = new PoseMemory();

    public static final class PoseMemory {
        public float[] last;
        public float[] from;
        public int key = -1;
        public float since;
    }

    // --- clonación y vínculo ---

    /** Convierte a este animal en un clon con el ADN indicado (0 si solo tiene ADN de fósil). */
    public void becomeClone(int genome) {
        entityData.set(CLONE, true);
        entityData.set(GENOME, Mth.clamp(genome, 0, COMPLETE_GENOME));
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

    /** Nulo si no tiene. */
    public Trait getTrait() {
        int trait = entityData.get(TRAIT);
        return trait <= 0 || trait > Trait.values().length ? null : Trait.values()[trait - 1];
    }

    public void setTrait(Trait trait) {
        entityData.set(TRAIT, trait == null ? 0 : trait.ordinal() + 1);
        applyGenome();
        setHealth(getMaxHealth());
    }

    private void applyGenome() {
        int genome = getGenome();
        Trait trait = getTrait();
        getAttribute(Attributes.SCALE).setBaseValue((genome >= 60 ? 1.0 : 0.75) * (trait == Trait.GIANT ? 1.25 : 1.0));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(fullHealth() * (genome >= COMPLETE_GENOME ? 1.0 : genome >= 30 ? 0.75 : 0.5)
                * (trait == Trait.TOUGH ? 1.5 : trait == Trait.GIANT ? 1.2 : 1.0));
        boost(Attributes.MOVEMENT_SPEED, trait == Trait.SWIFT ? 0.25 : 0.0);
        boost(Attributes.ATTACK_DAMAGE, trait == Trait.STRONG ? 0.4 : 0.0);
    }

    private void boost(Holder<Attribute> what, double extra) {
        AttributeInstance attribute = getAttribute(what);
        if (attribute != null) {
            attribute.removeModifier(TRAIT_BOOST);
            if (extra > 0.0) {
                attribute.addTransientModifier(new AttributeModifier(TRAIT_BOOST, extra, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
    }

    public boolean isClone() {
        return entityData.get(CLONE);
    }

    public int getGenome() {
        return entityData.get(GENOME);
    }

    public int getTrust() {
        return entityData.get(TRUST);
    }

    public void addTrust(int amount) {
        if (amount > 0 && getTrait() == Trait.GENTLE) {
            amount *= 2;
        }
        entityData.set(TRUST, Mth.clamp(getTrust() + amount, 0, isClone() ? MAX_TRUST : WILD_TRUST_CAP));
    }

    public int getFood() {
        return food;
    }

    public void setFood(int food) {
        this.food = Mth.clamp(food, 0, 100);
    }

    public Action getAction() {
        return Action.values()[entityData.get(ACTION)];
    }

    public void setAction(Action action) {
        entityData.set(ACTION, action.ordinal());
    }

    @Override
    public boolean isSleeping() {
        return getAction() == Action.SLEEP;
    }

    /** La domesticación depende de la clonación, no de darle de comer a un salvaje. */
    @Override
    public void applyTamingSideEffects() {
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(foodTag());
    }

    /** Pertenece al mismo dueño, así que no se atacan entre ellos. */
    public boolean isFamily(LivingEntity other) {
        return getOwnerUUID() != null && (getOwnerUUID().equals(other.getUUID())
                || other instanceof TamableAnimal pet && getOwnerUUID().equals(pet.getOwnerUUID()));
    }

    // --- trato con el jugador ---

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (isFood(stack)) {
            if (!level().isClientSide) {
                feed(player, stack);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (hand == InteractionHand.MAIN_HAND && isClone() && (stack.isEmpty() || stack.is(Items.STICK))) {
            if (!level().isClientSide) {
                if (stack.is(Items.STICK)) {
                    orderSit(player);
                } else {
                    touch(player);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(player, hand);
    }

    /** Clic con la mano vacía: montar, sentar, acariciar o, agachado, ver cómo está. */
    protected void touch(Player player) {
        if (player.isSecondaryUseActive() || !isOwnedBy(player)) {
            player.displayClientMessage(Component.translatable("message.finalera.status", getTrust(), food, getGenome(), Math.round(getGrowth() * 100)), true);
        } else if (isMountSpecies() && !isBaby() && getGenome() >= COMPLETE_GENOME && getTrust() >= TRUST_OBEY) {
            if (isRideable()) {
                setOrderedToSit(false);
                setAction(Action.NONE);
                player.startRiding(this);
            } else {
                throwOff(player);
            }
        } else if (getTrust() >= TRUST_OBEY) {
            orderSit(player);
        } else {
            petBy(player);
        }
    }

    private void orderSit(Player player) {
        if (!isOwnedBy(player) || getTrust() < TRUST_OBEY) {
            petBy(player);
            return;
        }
        setOrderedToSit(!isOrderedToSit());
        navigation.stop();
        setTarget(null);
        player.displayClientMessage(Component.translatable(isOrderedToSit() ? "message.finalera.stay" : "message.finalera.come"), true);
    }

    private void petBy(Player player) {
        boolean gained = isOwnedBy(player) && pet();
        player.displayClientMessage(Component.translatable(food < 80 ? "message.finalera.hungry." + species().getSerializedName()
                : gained ? "message.finalera.petted" : "message.finalera.calm", getTrust(), TRUST_OBEY), true);
    }

    /** Obedece, pero todavía no acepta un jinete. */
    private void throwOff(Player player) {
        Vec3 away = player.position().subtract(position()).normalize();
        player.push(away.x * 0.8, 0.45, away.z * 0.8);
        player.hurtMarked = true;
        playSound(getHurtSound(damageSources().generic()), 1.0F, 0.8F);
        player.displayClientMessage(Component.translatable("message.finalera.thrown", getTrust(), TRUST_RIDE), true);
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
        playSound(SoundEvents.GENERIC_EAT, 0.8F, getVoicePitch());
        heal((float) fullHealth() / 6.0F);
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

    // --- montura ---

    public boolean isRideable() {
        return isMountSpecies() && isClone() && !isBaby() && getGenome() >= COMPLETE_GENOME && getTrust() >= TRUST_RIDE;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return isRideable() && getFirstPassenger() instanceof Player player ? player : null;
    }

    /** Con jinete deja de decidir por su cuenta: no duerme, no pasta, no persigue ni busca presas. Solo flota en el agua. */
    @Override
    protected void updateControlFlags() {
        super.updateControlFlags();
        boolean free = getControllingPassenger() == null;
        goalSelector.setControlFlag(Goal.Flag.MOVE, free);
        goalSelector.setControlFlag(Goal.Flag.LOOK, free);
        targetSelector.setControlFlag(Goal.Flag.TARGET, free);
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!level().isClientSide) {
            updateControlFlags();
            navigation.stop();
            setTarget(null);
            setOrderedToSit(false);
            setInSittingPose(false);
            setAction(Action.NONE);
        }
    }

    @Override
    protected void tickRidden(Player player, Vec3 input) {
        super.tickRidden(player, input);
        setRot(player.getYRot(), player.getXRot() * 0.5F);
        yRotO = yBodyRot = yHeadRot = getYRot();
    }

    @Override
    protected Vec3 getRiddenInput(Player player, Vec3 input) {
        float forward = player.zza;
        return new Vec3(player.xxa * 0.4F, 0.0, forward <= 0.0F ? forward * 0.3F : forward);
    }

    @Override
    protected float getRiddenSpeed(Player player) {
        return (float) getAttributeValue(Attributes.MOVEMENT_SPEED);
    }

    // --- reproducción ---

    /** Los salvajes crían siempre; un clon, solo con el ADN completo. */
    public boolean canHaveYoung() {
        return getGenome() >= COMPLETE_GENOME;
    }

    @Override
    public boolean canMate(Animal other) {
        return other != this && other.getType() == getType() && isInLove() && other.isInLove()
                && canHaveYoung() && ((Dinosaur) other).canHaveYoung();
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        Dinosaur baby = species().type().create(level);
        // La cría solo hereda la posibilidad de vincularse si sus dos padres son clones.
        if (baby != null && isClone() && other instanceof Dinosaur mate && mate.isClone()) {
            baby.becomeClone(COMPLETE_GENOME);
            baby.addTrust((getTrust() + mate.getTrust()) / 5);
        }
        return baby;
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return level.getBlockState(pos.below()).is(ModTags.PAST_GROUND) ? 10.0F : super.getWalkTargetValue(pos, level);
    }

    public static boolean canSpawn(EntityType<? extends Dinosaur> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(ModTags.PAST_GROUND);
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
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide) {
            if (isSleeping()) {
                setAction(Action.NONE);
            }
            if (source.getEntity() instanceof Player) {
                addTrust(-15);
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        return !isBaby() && !isFamily(target);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Clone", isClone());
        tag.putInt("Trust", getTrust());
        tag.putInt("Genome", getGenome());
        tag.putInt("Trait", entityData.get(TRAIT));
        tag.putInt("Food", food);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(CLONE, tag.getBoolean("Clone"));
        entityData.set(TRUST, tag.getInt("Trust"));
        entityData.set(TRAIT, tag.getInt("Trait"));
        if (tag.contains("Genome")) {
            entityData.set(GENOME, tag.getInt("Genome"));
            food = tag.getInt("Food");
        }
        if (isClone()) {
            float health = tag.contains("Health") ? tag.getFloat("Health") : getHealth();
            applyGenome();
            setHealth(health);
        }
    }

    // --- conductas compartidas ---

    /** Sigue a su dueño desde que se vincula. */
    protected class FollowGoal extends FollowOwnerGoal {
        public FollowGoal(double speed, float start, float stop) {
            super(Dinosaur.this, speed, start, stop);
        }

        @Override
        public boolean canUse() {
            return getTrust() >= TRUST_FOLLOW && super.canUse();
        }
    }

    /** Duerme de noche, salvo que algo lo moleste. */
    protected class SleepGoal extends Goal {
        public SleepGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return level().isNight() && !isVehicle() && onGround() && getTarget() == null && getLastHurtByMob() == null
                    && random.nextInt(reducedTickDelay(100)) == 0;
        }

        @Override
        public boolean canContinueToUse() {
            return level().isNight() && !isVehicle() && isSleeping() && getTarget() == null;
        }

        @Override
        public void start() {
            navigation.stop();
            setAction(Action.SLEEP);
        }

        @Override
        public void stop() {
            if (isSleeping()) {
                setAction(Action.NONE);
            }
        }
    }

    /** Come plantas del lugar cuando tiene hambre, sin destruirlas. */
    protected class GrazeGoal extends Goal {
        private final TagKey<net.minecraft.world.level.block.Block> plants;
        private int ticks;

        public GrazeGoal(TagKey<net.minecraft.world.level.block.Block> plants) {
            this.plants = plants;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            BlockPos pos = blockPosition();
            return food < 75 && !isVehicle() && getTarget() == null && random.nextInt(reducedTickDelay(80)) == 0
                    && (level().getBlockState(pos).is(plants) || level().getBlockState(pos.below()).is(plants));
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && getTarget() == null;
        }

        @Override
        public void start() {
            ticks = adjustedTickDelay(60);
            navigation.stop();
            setAction(Action.GRAZE);
        }

        @Override
        public void tick() {
            if (--ticks == 0) {
                setFood(food + 15);
                playSound(SoundEvents.GENERIC_EAT, 0.5F, getVoicePitch());
                onGrazed();
            }
        }

        @Override
        public void stop() {
            if (getAction() == Action.GRAZE) {
                setAction(Action.NONE);
            }
        }
    }

    protected void onGrazed() {
    }

    /** Se mantiene cerca del grupo. El de menor número hace de líder. */
    protected class HerdGoal extends Goal {
        private final double distance;
        private Dinosaur leader;

        public HerdGoal(double distance) {
            this.distance = distance;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (random.nextInt(reducedTickDelay(40)) != 0) {
                return false;
            }
            leader = Dinosaur.this;
            int company = 0;
            for (Dinosaur other : level().getEntitiesOfClass(Dinosaur.class, getBoundingBox().inflate(distance * 2.0, 8.0, distance * 2.0))) {
                if (other.getType() == getType() && other.isClone() == isClone()) {
                    company++;
                    if (other.getId() < leader.getId()) {
                        leader = other;
                    }
                }
            }
            // Dos grupos que se cruzan no se funden en uno.
            return company <= MAX_HERD && leader != Dinosaur.this && distanceToSqr(leader) > distance * distance;
        }

        @Override
        public boolean canContinueToUse() {
            return leader.isAlive() && distanceToSqr(leader) > distance * distance * 0.5 && !navigation.isDone();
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

    /** Nadie se amontona: si otro de su especie está encima, busca lugar. Las crías sí van pegadas a los adultos. */
    protected class PersonalSpaceGoal extends Goal {
        private final double distance;
        private final double speed;
        private Vec3 target;

        public PersonalSpaceGoal(double distance, double speed) {
            this.distance = distance;
            this.speed = speed;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (isBaby() || isVehicle() || isInLove() || getTarget() != null || random.nextInt(reducedTickDelay(20)) != 0) {
                return false;
            }
            Dinosaur crowding = null;
            double nearest = distance * distance;
            for (Dinosaur other : level().getEntitiesOfClass(Dinosaur.class, getBoundingBox().inflate(distance))) {
                // Se corre uno solo de los dos, para que no se empujen en círculos.
                if (other.getType() == getType() && other.getId() < getId() && !other.isBaby() && distanceToSqr(other) < nearest) {
                    nearest = distanceToSqr(other);
                    crowding = other;
                }
            }
            target = crowding == null ? null : DefaultRandomPos.getPosAway(Dinosaur.this, (int) Math.ceil(distance * 1.3) + 2, 5, crowding.position());
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return !navigation.isDone();
        }

        @Override
        public void start() {
            navigation.moveTo(target.x, target.y, target.z, speed);
        }
    }

    /** Reacciona a quien le toca el nido. Devuelve si va a defenderlo. */
    public boolean defendNest(Player thief) {
        if (thief.isCreative() || isBaby() || getAttribute(Attributes.ATTACK_DAMAGE) == null) {
            return false;
        }
        if (isSleeping()) {
            setAction(Action.NONE);
        }
        playWarningSound();
        setTarget(thief);
        return true;
    }

    /** Un salvaje grande avisa antes de atacar: si te alejás a tiempo, no pasa nada. */
    protected class WarnGoal extends Goal {
        public static final int WARN_TICKS = 50;
        private final double range;
        private final Predicate<Player> threat;
        private Player intruder;
        private int ticks;
        private long nextWarning;

        public WarnGoal(double range) {
            this.range = range;
            threat = player -> player.isAlive() && !player.isCreative() && !player.isSpectator() && !isFamily(player);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (isClone() || isBaby() || getTarget() != null || getTrust() >= TRUST_CALM || level().getGameTime() < nextWarning) {
                return false;
            }
            intruder = level().getNearestPlayer(Dinosaur.this, range);
            // Agachado te podés acercar bastante más.
            return intruder != null && threat.test(intruder) && hasLineOfSight(intruder)
                    && (!intruder.isCrouching() || distanceToSqr(intruder) < range * range / 6.0);
        }

        @Override
        public boolean canContinueToUse() {
            return ticks > 0 && threat.test(intruder);
        }

        @Override
        public void start() {
            ticks = adjustedTickDelay(WARN_TICKS);
            navigation.stop();
            setAction(Action.WARN);
            playWarningSound();
        }

        @Override
        public void tick() {
            getLookControl().setLookAt(intruder, 30.0F, 30.0F);
            if (--ticks == 0 && distanceToSqr(intruder) < range * range * 0.8) {
                setTarget(intruder);
            }
        }

        @Override
        public void stop() {
            nextWarning = level().getGameTime() + 60;
            intruder = null;
            if (getAction() == Action.WARN) {
                setAction(Action.NONE);
            }
        }
    }

    protected void playWarningSound() {
        playSound(SoundEvents.RAVAGER_ROAR, 1.2F, getVoicePitch());
    }
}
