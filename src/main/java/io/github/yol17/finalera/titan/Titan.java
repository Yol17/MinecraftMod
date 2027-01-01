package io.github.yol17.finalera.titan;

import io.github.yol17.finalera.block.TitanFireBlock;
import io.github.yol17.finalera.entity.Motion;
import io.github.yol17.finalera.entity.Wildlife;
import io.github.yol17.finalera.notebook.TitanNotes;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.registry.ModSounds;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Lo que comparten los titanes: el lugar que cuidan, a quién enfrentan, la barra de vida, los golpes que rebotan, volver a casa y morir.
 * Cómo pelea cada uno está en su propia clase.
 */
public abstract class Titan extends Mob implements Wildlife {
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(Titan.class, EntityDataSerializers.INT);
    /** Cuánto dura lo que está haciendo, si es un aviso. */
    private static final EntityDataAccessor<Integer> SPAN = SynchedEntityData.defineId(Titan.class, EntityDataSerializers.INT);
    /** Un bit por costra que le queda. */
    private static final EntityDataAccessor<Integer> CRUSTS = SynchedEntityData.defineId(Titan.class, EntityDataSerializers.INT);
    /** Lo que dura la muerte, en ticks. */
    private static final int DYING = 70;

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private final Motion motion;
    protected final TitanPart[] parts;
    /** Ticks que lleva en lo que está haciendo. En el cliente también corre. */
    protected int stateTicks;
    /** Lo que se ve ahora y lo que hacía antes, para encadenar las animaciones. */
    private int shown;
    private int before;
    private BlockPos home;
    private int radius = 32;
    /** Lo puso un campo de batalla, y no un huevo o un comando. */
    private boolean posted;
    private int alone;
    private int strength = 1;
    private int bounced;
    /** Los ataques que están pasando, y quiénes se están salvando de cada uno. */
    private final java.util.Map<TitanMove, Set<UUID>> running = new java.util.EnumMap<>(TitanMove.class);
    private final java.util.Map<UUID, Blame> blames = new java.util.HashMap<>();
    private final java.util.Map<UUID, Vec3> spots = new java.util.HashMap<>();
    private final java.util.Map<UUID, Vec3> paces = new java.util.HashMap<>();
    private final TitanScars ownScars = new TitanScars();
    /** Quiénes pelearon, para el premio. */
    private final Set<UUID> fought = new HashSet<>();
    /** Los que no están en la lista de jugadores del mundo. Lo usan las pruebas. */
    public final List<Player> guests = new ArrayList<>();
    private final ServerBossEvent bar;

    protected Titan(EntityType<? extends Titan> type, Level level, double stride) {
        super(type, level);
        motion = new Motion(this, stride);
        parts = createParts();
        // Los números de los pedazos van pegados al del titán, así cliente y servidor hablan del mismo.
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        noCulling = true;
        setPersistenceRequired();
        bar = new ServerBossEvent(title(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 240.0).add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 2.1).add(Attributes.FOLLOW_RANGE, 64.0).add(Attributes.ATTACK_DAMAGE, 6.0);
    }

    // --- lo que define cada uno ---

    public abstract TitanKind kind();

    protected abstract TitanPart[] createParts();

    /** Acomoda los pedazos según cómo esté parado. */
    protected abstract void placeParts();

    /** Un tick de pelea, en el servidor. */
    protected abstract void fight(List<Player> fighters);

    /** Está en su lugar, sin pelear. */
    public abstract boolean isAsleep();

    /** Bajo tierra: ni se lo ve ni se lo toca. */
    public abstract boolean isBuried();

    /** Se mueve sin que lo paren los bloques ni la gravedad. */
    protected boolean isAdrift() {
        return isBuried();
    }

    /** Empieza ese ataque ya mismo, contra el que tenga más cerca. Para las pruebas y los videos. */
    public abstract void force(TitanMove move);

    /** Para probar una fase sin jugar las anteriores. */
    public abstract void skipTo(int phase);

    /** Si tiene crecida la laguna. */
    public boolean floods() {
        return false;
    }

    /** Cuántas costras muestra la barra; 0 si no son una coraza. */
    protected int barCrusts() {
        return allCrusts();
    }

    /** Un jugador lo lastimó de verdad. */
    protected void onHurtBy(Player player) {
    }

    /** Dónde deja la grieta y el premio. */
    protected Vec3 riftSpot() {
        return new Vec3(getX(), ground(getX(), getZ(), getY()), getZ());
    }

    /** Si ese pedazo se puede lastimar en este momento. */
    protected abstract boolean isExposed(TitanPart part);

    /** Lo despierta un golpe. */
    protected abstract void provoke();

    /** Vuelve al principio: entero, dormido y en su lugar. */
    protected abstract void restore();

    /** Se quedó solo: deja lo que hacía y se va para su lugar. Al llegar llama a {@link #reset}. */
    protected abstract void retreat();

    /** Explotó gas al lado. */
    public void onGas(Vec3 center) {
    }

    protected abstract List<ItemStack> rewards();

    protected abstract double baseHealth();

    public abstract int phase();

    protected abstract int allCrusts();

    // --- estado ---

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(STATE, 0);
        builder.define(CRUSTS, 0);
        builder.define(SPAN, 1);
    }

    protected int state() {
        return entityData.get(STATE);
    }

    protected void setState(int state) {
        entityData.set(STATE, state);
        stateTicks = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (STATE.equals(key) && level().isClientSide) {
            stateTicks = 0;
        }
    }

    public int crustMask() {
        return entityData.get(CRUSTS);
    }

    protected void setCrustMask(int mask) {
        entityData.set(CRUSTS, mask);
    }

    public int crusts() {
        return Integer.bitCount(crustMask());
    }

    public BlockPos home() {
        return home == null ? blockPosition() : home;
    }

    public int radius() {
        return radius;
    }

    /** Lo deja a cargo de ese campo. */
    public void guard(TitanArena arena) {
        home = arena.center();
        radius = arena.radius();
        posted = true;
    }

    public void reset() {
        strength = 1;
        alone = 0;
        if (level() instanceof ServerLevel) {
            mend();
            level().players().stream().filter(player -> fought.contains(player.getUUID()) && player.isAlive()).forEach(TitanNotes::announce);
        }
        running.clear();
        blames.clear();
        fought.clear();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(baseHealth());
        restore();
        setHealth(getMaxHealth());
        bar.removeAllPlayers();
    }

    public TitanArena arena() {
        TitanArenas.Site site = site();
        return site == null ? TitanArena.at(kind(), home(), radius) : site.arena();
    }

    // --- cada tick ---

    /** El cuerpo mira siempre para donde va: sin esto, en la pantalla giraría tarde. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
                yBodyRot = getYRot();
                yHeadRot = getYRot();
            }
        };
    }

    @Override
    public void tick() {
        noPhysics = isAdrift();
        setNoGravity(isAdrift());
        super.tick();
        motion.tick(false);
        if (level().isClientSide) {
            stateTicks++;
            if (shown != state()) {
                before = shown;
                shown = state();
            }
        }
        placeParts();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        if (home == null) {
            home = blockPosition();
            reset();
        }
        if (posted) {
            TitanArenas.Site site = TitanArenas.get(level).find(kind(), home);
            if (site == null || !getUUID().equals(site.guard())) {
                // Otro ya cuida ese lugar, o el lugar no existe más.
                discard();
                return;
            }
        }
        stateTicks++;
        bounced--;
        List<Player> fighters = fighters();
        if (isAsleep()) {
            alone = 0;
        } else if (fighters.isEmpty()) {
            if (++alone == TitanConfig.PATIENCE.get()) {
                retreat();
            }
        } else {
            alone = 0;
            grow(fighters.size());
            fighters.forEach(player -> fought.add(player.getUUID()));
        }
        measure(fighters);
        fight(fighters);
        if (tickCount % 5 == 0) {
            updateBar(fighters);
        }
    }

    /** Los que están peleando: vivos, sin trucos y adentro del campo. */
    public List<Player> fighters() {
        List<Player> found = new ArrayList<>();
        for (Player player : level().players()) {
            if (fights(player)) {
                found.add(player);
            }
        }
        for (Player player : guests) {
            if (fights(player)) {
                found.add(player);
            }
        }
        return found;
    }

    boolean fights(Player player) {
        return player.isAlive() && !player.isCreative() && !player.isSpectator() && isInside(player);
    }

    /** Si está en plena pelea: nada de carteles. */
    public static boolean isFighting(Player player) {
        return !player.level().getEntitiesOfClass(Titan.class, player.getBoundingBox().inflate(60.0, 120.0, 60.0), titan -> titan.isAlive() && !titan.isAsleep() && titan.fights(player)).isEmpty();
    }

    /** Adentro del campo, vivo o no. */
    public boolean isInside(Player player) {
        double dx = player.getX() - home().getX() - 0.5;
        double dz = player.getZ() - home().getZ() - 0.5;
        double reach = radius + 6.0;
        return dx * dx + dz * dz < reach * reach && Math.abs(player.getY() - home().getY()) < tall();
    }

    /** Hasta qué altura se pelea. */
    protected double tall() {
        return 48.0;
    }

    /** Si lo tiene agarrado y no lo deja bajar. */
    public boolean holds(Entity victim) {
        return false;
    }

    /** Suelta al que lleve. */
    public void free(boolean gently) {
        ejectPassengers();
    }

    protected Player nearest(List<Player> fighters) {
        return fighters.stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
    }

    /** Si se suma gente, se hace más fuerte, sin perder el avance. Cuando se van no se achica hasta que vuelve a su lugar. */
    private void grow(int players) {
        if (players > strength) {
            float left = getHealth() / getMaxHealth();
            strength = players;
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(baseHealth() * (1.0 + TitanConfig.EXTRA_HEALTH.get() * (players - 1)));
            setHealth(getMaxHealth() * left);
        }
    }

    // --- barra de vida ---

    /** Lleva adentro cuántas costras le quedan: así el cliente puede dibujar su propia barra. */
    private Component title() {
        return Component.translatable("boss.finalera.titan_" + kind().getSerializedName(), String.valueOf(barCrusts() == 0 ? 0 : crusts()), String.valueOf(barCrusts()), String.valueOf(phase()));
    }

    private void updateBar(List<Player> fighters) {
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0.0F, 1.0F));
        bar.setName(title());
        List<ServerPlayer> see = isAsleep() ? List.of() : fighters.stream().filter(ServerPlayer.class::isInstance).map(ServerPlayer.class::cast).toList();
        List.copyOf(bar.getPlayers()).stream().filter(player -> !see.contains(player)).forEach(bar::removePlayer);
        see.forEach(bar::addPlayer);
    }

    @Override
    public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    // --- golpes ---

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return hurtPart(null, source, amount);
    }

    /** part nulo: le llegó al cuerpo entero, como el barrido de una espada. Eso no lo lastima. */
    boolean hurtPart(TitanPart part, DamageSource source, float amount) {
        if (level().isClientSide || isDeadOrDying()) {
            return false;
        }
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (!(source.getEntity() instanceof Player player) || isBuried()) {
            return false;
        }
        if (isAsleep() && !player.isCreative()) {
            provoke();
        }
        if (part == null) {
            return false;
        }
        if (!isExposed(part)) {
            bounce(part, source, player);
            return false;
        }
        boolean hit = super.hurt(source, amount);
        if (hit) {
            onHurtBy(player);
        }
        return hit;
    }

    /** Se tiene que notar que no le hizo nada: chispas, ruido a piedra y un empujoncito para atrás. */
    private void bounce(TitanPart part, DamageSource source, Player player) {
        if (bounced > 0) {
            return;
        }
        bounced = 6;
        ServerLevel level = (ServerLevel) level();
        Vec3 from = source.getDirectEntity() == null ? player.getEyePosition() : source.getDirectEntity().getEyePosition();
        AABB box = part.getBoundingBox();
        Vec3 spot = box.clip(from, box.getCenter()).orElse(box.getCenter());
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, spot.x, spot.y, spot.z, 14, 0.15, 0.15, 0.15, 0.35);
        level.sendParticles(ParticleTypes.CRIT, spot.x, spot.y, spot.z, 8, 0.1, 0.1, 0.1, 0.3);
        level.playSound(null, spot.x, spot.y, spot.z, ModSounds.titan("titan_arthropleura.clang"), getSoundSource(), 1.5F, 0.95F + random.nextFloat() * 0.1F);
        if (source.isDirect()) {
            player.knockback(0.45, getX() - player.getX(), getZ() - player.getZ());
            player.hurtMarked = true;
        }
    }

    /** Un ataque fuerte: pega y tira. Un escudo lo para una vez, y queda abajo un rato. */
    protected boolean strike(TitanMove move, LivingEntity victim, double damage, Vec3 push) {
        boolean shielded = victim.isBlocking();
        boolean hit = victim.hurt(damageSources().mobAttack(this), (float) damage);
        if (hit || shielded) {
            landed(move, victim);
            victim.setDeltaMovement(victim.getDeltaMovement().scale(0.3).add(push));
            victim.hurtMarked = true;
        }
        if (shielded && victim instanceof Player player) {
            player.getCooldowns().addCooldown(player.getUseItem().getItem(), 100);
            player.stopUsingItem();
        }
        return hit;
    }

    // --- lo que se anota en el cuaderno ---

    /** Empieza un ataque: lo ven todos los que pelean. "aimed" son los que tienen que hacer algo para salvarse. */
    protected void begin(TitanMove move, java.util.Collection<? extends Player> aimed) {
        fighters().forEach(player -> TitanNotes.seen(player, move));
        Set<UUID> names = running.computeIfAbsent(move, key -> new HashSet<>());
        aimed.forEach(player -> names.add(player.getUUID()));
    }

    protected void begin(TitanMove move, Player aimed) {
        begin(move, aimed == null ? List.of() : List.of(aimed));
    }

    /** Le dio. */
    protected void landed(TitanMove move, LivingEntity victim) {
        if (victim instanceof Player) {
            running.getOrDefault(move, new HashSet<>()).remove(victim.getUUID());
            blames.put(victim.getUUID(), new Blame(move, tickCount));
        }
    }

    /** Terminó: el que estaba en peligro y no recibió nada, lo esquivó. */
    protected void finish(TitanMove move) {
        Set<UUID> saved = running.remove(move);
        if (saved != null) {
            fighters().stream().filter(player -> saved.contains(player.getUUID())).forEach(player -> TitanNotes.dodged(player, move));
        }
    }

    /** Se cortó antes: no le enseña nada a nadie. */
    protected void drop(TitanMove move) {
        running.remove(move);
    }

    protected void discover() {
        fighters().forEach(player -> TitanNotes.found(player, TitanSecret.of(kind(), phase())));
    }

    /** Con qué lo mató: lo último que le pegó hace poco, o si no, el ataque del que se estaba salvando. */
    public TitanMove blame(Player player) {
        Blame last = blames.get(player.getUUID());
        if (last != null && tickCount - last.tick < 200) {
            return last.move;
        }
        return running.entrySet().stream().filter(one -> one.getValue().contains(player.getUUID())).map(java.util.Map.Entry::getKey).findFirst().orElse(null);
    }

    private record Blame(TitanMove move, int tick) {
    }

    // --- el campo ---

    /** Lo que rompe de su campo. Sin campo, se acuerda él. */
    public TitanScars scars() {
        TitanArenas.Site site = site();
        if (site == null) {
            return ownScars;
        }
        TitanArenas.get((ServerLevel) level()).setDirty();
        return site.scars;
    }

    private TitanArenas.Site site() {
        return level() instanceof ServerLevel server ? TitanArenas.get(server).find(kind(), home()) : null;
    }

    /** Deja el campo como estaba, y corre a los que hayan quedado en el medio. */
    protected void mend() {
        ServerLevel level = (ServerLevel) level();
        scars().healAll(level);
        List<Player> all = new ArrayList<>(level.players());
        all.addAll(guests);
        all.stream().filter(this::isInside).forEach(this::unstick);
    }

    /** Si quedó adentro de un bloque, lo pone en el lugar libre más cercano. */
    protected void unstick(Player player) {
        if (player.isSpectator() || level().noBlockCollision(player, player.getBoundingBox())) {
            return;
        }
        for (BlockPos pos : BlockPos.withinManhattan(player.blockPosition(), 8, 6, 8)) {
            AABB box = player.getDimensions(player.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos));
            if (level().noBlockCollision(player, box) && !level().getBlockState(pos.below()).getCollisionShape(level(), pos.below()).isEmpty()) {
                player.teleportTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                return;
            }
        }
    }

    /** Para dónde va cada jugador, en bloques por tick. */
    protected Vec3 pace(Player player) {
        return player == null ? Vec3.ZERO : paces.getOrDefault(player.getUUID(), Vec3.ZERO);
    }

    private void measure(List<Player> fighters) {
        for (Player player : fighters) {
            Vec3 last = spots.put(player.getUUID(), player.position());
            Vec3 step = last == null || last.distanceTo(player.position()) > 3.0 ? Vec3.ZERO : player.position().subtract(last);
            paces.merge(player.getUUID(), step, (before, now) -> before.lerp(now, 0.35));
        }
    }

    /** Uno al azar, distinto del último ataque. Cada nombre repetido pesa más. */
    @SafeVarargs
    protected final <T> T pick(T last, T... all) {
        T found = last;
        for (int i = 0; i < 12 && found == last; i++) {
            found = all[random.nextInt(all.length)];
        }
        return found;
    }

    /** Cuánto se apura en cada fase. */
    protected double hurry() {
        return switch (phase()) {
            case 1 -> 1.0;
            case 2 -> 0.86;
            default -> 0.74;
        };
    }

    protected int hurried(int ticks) {
        return Math.max(6, (int) Math.round(ticks * hurry()));
    }

    /** Un estado con su duración: el cliente la necesita para que el gesto termine justo cuando pega. */
    protected void setState(int state, int span) {
        setState(state);
        entityData.set(SPAN, span);
    }

    /** Lo que dura el aviso de ahora. */
    public int warning() {
        return span();
    }

    protected int span() {
        return Math.max(1, entityData.get(SPAN));
    }

    /** A quién se puede llevar por delante. Los animales también. */
    protected List<LivingEntity> victims(AABB box) {
        List<LivingEntity> found = new ArrayList<>(level().getEntitiesOfClass(LivingEntity.class, box, one -> !(one instanceof Titan) && one.isAlive() && !(one instanceof Player player && (player.isCreative() || player.isSpectator()))));
        guests.stream().filter(one -> one.isAlive() && !found.contains(one) && one.getBoundingBox().intersects(box)).forEach(found::add);
        return found;
    }

    /** Pierde costras. Cada una vale lo mismo de la primera mitad de la barra. */
    protected void loseCrusts(int count) {
        List<Integer> left = new ArrayList<>();
        for (int i = 0; i < allCrusts(); i++) {
            if ((crustMask() & 1 << i) != 0) {
                left.add(i);
            }
        }
        net.minecraft.Util.shuffle(left, random);
        for (int i = 0; i < Math.min(count, left.size()); i++) {
            setCrustMask(crustMask() & ~(1 << left.get(i)));
            Vec3 spot = crustSpot(left.get(i));
            ServerLevel level = (ServerLevel) level();
            level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.COAL_BLOCK.defaultBlockState()), spot.x, spot.y, spot.z, 90, 0.9, 0.5, 0.9, 0.2);
            level.sendParticles(ParticleTypes.LAVA, spot.x, spot.y, spot.z, 14, 0.8, 0.3, 0.8, 0.0);
            level.playSound(null, spot.x, spot.y, spot.z, ModSounds.titan("titan_arthropleura.crust"), getSoundSource(), 2.5F, 0.95F + random.nextFloat() * 0.1F);
        }
        setHealth(getMaxHealth() * (0.5F + 0.5F * crusts() / allCrusts()));
    }

    protected Vec3 crustSpot(int crust) {
        return position().add(0.0, 2.5, 0.0);
    }

    // --- ayudas para moverse ---

    protected static Vec3 heading(float yaw) {
        return new Vec3(-Mth.sin(yaw * Mth.DEG_TO_RAD), 0.0, Mth.cos(yaw * Mth.DEG_TO_RAD));
    }

    protected float yawTo(Vec3 spot) {
        return (float) (Mth.atan2(spot.z - getZ(), spot.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
    }

    protected void face(float yaw) {
        setYRot(yaw);
        yBodyRot = yaw;
        yHeadRot = yaw;
    }

    /** Gira hacia ahí, hasta "step" grados. Devuelve cuánto le falta. */
    protected float turnTo(Vec3 spot, float step) {
        float wanted = yawTo(spot);
        face(Mth.approachDegrees(getYRot(), wanted, step));
        return Math.abs(Mth.degreesDifference(getYRot(), wanted));
    }

    protected void drive(double speed) {
        Vec3 way = heading(getYRot()).scale(speed);
        setDeltaMovement(way.x, getDeltaMovement().y, way.z);
    }

    protected void halt() {
        setDeltaMovement(0.0, Math.min(0.0, getDeltaMovement().y), 0.0);
    }

    /** A qué altura está el piso ahí, buscando cerca de "near". No cuenta troncos ni hojas. */
    protected double ground(double x, double z, double near) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(near) + 3, Mth.floor(z));
        for (int i = 0; i < 16; i++) {
            BlockState state = level().getBlockState(pos);
            if (!state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && state.isFaceSturdy(level(), pos, Direction.UP) && !level().getBlockState(pos.above()).isFaceSturdy(level(), pos.above(), Direction.UP)) {
                return pos.getY() + 1;
            }
            pos.move(Direction.DOWN);
        }
        return near;
    }

    /** Deja brasas o fuego propios en ese lugar: se apagan solos, no prenden nada y nunca reemplazan un bloque. */
    protected void ignite(double x, double z, double near, boolean tall) {
        BlockPos pos = BlockPos.containing(x, ground(x, z, near) + 0.1, z);
        BlockState fire = ModBlocks.TITAN_FIRE.get().defaultBlockState().setValue(TitanFireBlock.TALL, tall);
        BlockState there = level().getBlockState(pos);
        if ((there.isAir() || there.is(ModBlocks.TITAN_FIRE.get()) && tall && !there.getValue(TitanFireBlock.TALL)) && fire.canSurvive(level(), pos)) {
            level().setBlock(pos, fire, 2);
        }
    }

    protected void sparkle(ParticleOptions kind, Vec3 spot, int count, double spread, double speed) {
        ((ServerLevel) level()).sendParticles(kind, spot.x, spot.y, spot.z, count, spread, spread * 0.4, spread, speed);
    }

    /** Va con los monstruos. Si no, el juego lo cuenta como un animal más, y en su propio campo los animales están callados (client/ArenaMood). */
    @Override
    public SoundSource getSoundSource() {
        return SoundSource.HOSTILE;
    }

    protected void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY() + (isBuried() ? 5.0 : 0.0), getZ(), sound, getSoundSource(), volume, pitch);
    }

    // --- muerte ---

    @Override
    public void die(DamageSource source) {
        super.die(source);
        noPhysics = false;
        halt();
    }

    /** El premio se entrega al final, no acá. */
    @Override
    protected void dropAllDeathLoot(ServerLevel level, DamageSource source) {
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel level && deathTime >= DYING && !isRemoved()) {
            leave(level);
            level.broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    /** Deja la grieta y, para cada uno que peleó, su premio. */
    private void leave(ServerLevel level) {
        mend();
        List<Player> winners = new ArrayList<>(level.players());
        winners.addAll(guests);
        winners.stream().filter(player -> fought.contains(player.getUUID()) && player.isAlive()).forEach(player -> {
            TitanNotes.won(player, kind());
            TitanNotes.announce(player);
        });
        Vec3 spot = riftSpot();
        BlockPos rift = TitanRifts.place(level, kind(), BlockPos.containing(spot));
        for (int i = 0; i < Math.max(1, fought.size()); i++) {
            for (ItemStack reward : rewards()) {
                ItemEntity item = new ItemEntity(level, rift.getX() + 0.5, rift.getY() + 1.0, rift.getZ() + 0.5, reward, random.nextGaussian() * 0.08, 0.3, random.nextGaussian() * 0.08);
                // No se pierde: ni con el tiempo ni con el fuego.
                item.setUnlimitedLifetime();
                item.setInvulnerable(true);
                item.setGlowingTag(true);
                level.addFreshEntity(item);
            }
        }
        TitanArenas all = TitanArenas.get(level);
        TitanArenas.Site site = posted ? all.find(kind(), home()) : null;
        if (site != null) {
            all.setBeaten(site, true);
        }
    }

    // --- guardado ---

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("TitanState", state());
        tag.putInt("StateTicks", stateTicks);
        tag.putInt("Crusts", crustMask());
        if (home != null) {
            tag.put("TitanHome", NbtUtils.writeBlockPos(home));
        }
        tag.putInt("TitanRadius", radius);
        tag.putBoolean("Posted", posted);
        tag.putInt("Strength", strength);
        tag.putInt("Span", span());
        if (!ownScars.isEmpty()) {
            tag.put("Scars", ownScars.save());
        }
        ListTag names = new ListTag();
        fought.forEach(id -> names.add(NbtUtils.createUUID(id)));
        tag.put("Fought", names);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!tag.contains("TitanHome")) {
            return;
        }
        home = NbtUtils.readBlockPos(tag, "TitanHome").orElse(null);
        radius = tag.getInt("TitanRadius");
        posted = tag.getBoolean("Posted");
        strength = Math.max(1, tag.getInt("Strength"));
        setCrustMask(tag.getInt("Crusts"));
        setState(tag.getInt("TitanState"));
        stateTicks = tag.getInt("StateTicks");
        entityData.set(SPAN, Math.max(1, tag.getInt("Span")));
        ownScars.load(tag.getCompound("Scars"));
        fought.clear();
        for (Tag id : tag.getList("Fought", Tag.TAG_INT_ARRAY)) {
            fought.add(NbtUtils.loadUUID(id));
        }
    }

    // --- un cuerpo hecho de pedazos ---

    @Override
    public void setId(int id) {
        super.setId(id);
        // Al construirse, Entity llama acá antes de que existan los pedazos.
        for (int i = 0; parts != null && i < parts.length; i++) {
            parts[i].setId(id + i + 1);
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    /** Se le apunta a los pedazos. */
    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean isInWall() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    /** La luz se mide arriba del lomo: medio hundido en el piso, se vería negro. */
    @Override
    public Vec3 getLightProbePosition(float partialTick) {
        return getPosition(partialTick).add(0.0, 3.3, 0.0);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(12.0);
    }

    // --- dibujo ---

    @Override
    public Motion motion() {
        return motion;
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new TitanController(this));
    }

    /** Qué animación le toca en este momento. */
    public abstract TitanClip clip();

    /** Lo que estaba haciendo antes de esto. Solo en el cliente. */
    protected int before() {
        return before;
    }

    /** Cuánto se enciende lo que hay que pegarle, de 0 a 1. */
    public float exposedGlow(float partialTick) {
        return 0.0F;
    }

    /** Cuánto más de lo normal brilla todo lo encendido, de 0 a 1. */
    public float flash(float partialTick) {
        return 0.0F;
    }

    public float stateTime(float partialTick) {
        return stateTicks + partialTick;
    }
}
