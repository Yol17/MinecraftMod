package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.block.TimeMachineBlock;
import io.github.yol17.finalera.client.TravelEffects;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.ship.Bubble;
import io.github.yol17.finalera.ship.Cargo;
import io.github.yol17.finalera.ship.Fleet;
import io.github.yol17.finalera.ship.Landing;
import io.github.yol17.finalera.ship.Shell;
import io.github.yol17.finalera.ship.Supply;
import io.github.yol17.finalera.ship.Voyage;
import io.github.yol17.finalera.world.Ending;
import io.github.yol17.finalera.world.Era;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * El núcleo. Recién construido se descontrola y tira a todos al Carbonífero. Desde ahí es una nave: se carga con lo que
 * da cada época y sube a la siguiente, con todo lo que haya en su burbuja.
 */
public class TimeMachineBlockEntity extends BlockEntity implements GeoBlockEntity {
    public static final int CHARGE_TICKS = 100;
    public static final int ACCIDENT_TICKS = 180;
    /** La que marca el reloj la primera vez. No llega nunca. */
    public static final Era FIRST_TARGET = Era.LLANURA;
    private static final int MAX_WAIT = 1200;
    private static final double REACH = 4.5;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation TRAVEL = RawAnimation.begin().thenPlay("travel");
    private static final RawAnimation FRENZY = RawAnimation.begin().thenLoop("frenzy");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    /** Nulo hasta el accidente. */
    private UUID ship;
    private int half;
    private final int[] loaded = new int[Supply.KINDS];
    /** De dónde salió, en el presente. */
    private BlockPos origin = BlockPos.ZERO;
    /** Ya volvió a casa una vez: puede ir a donde quiera. */
    private boolean free;

    /** Tierra, troncos y plantas que puso un jugador, respecto del núcleo: sin anotarlos se confunden con el paisaje. */
    private LongOpenHashSet placed = new LongOpenHashSet();
    /** Falso en las máquinas de versiones viejas, que no anotaban. */
    private boolean tracked;

    /** Recién llegada: cuánto falta para terminar de avisar cómo quedó la luz. */
    private int relight;

    /** A dónde va; nulo es el presente. */
    private Era target;
    private int charge;
    private BlockPos arrival;
    private int patience;

    public TimeMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.TIME_MACHINE.get(), pos, state);
    }

    public boolean isLit() {
        return getBlockState().getValue(TimeMachineBlock.LIT);
    }

    public boolean isCharging() {
        return charge > 0;
    }

    public boolean isShip() {
        return ship != null;
    }

    public boolean isFree() {
        return free;
    }

    public Bubble bubble() {
        return new Bubble(worldPosition, half);
    }

    public int loaded(int kind) {
        return loaded[kind];
    }

    public Era here() {
        return level == null ? null : Era.of(level.dimension());
    }

    /** La parada que sigue, o nulo si después viene el presente. */
    public Era next() {
        Era here = here();
        return here == null || here.ordinal() + 1 == Era.values().length ? null : Era.values()[here.ordinal() + 1];
    }

    /** Si el reloj deja elegir ese destino. Nulo es el presente. */
    public boolean reaches(Era era) {
        if (level == null) {
            return false;
        }
        if (!isShip()) {
            return level.dimension() == Level.OVERWORLD && era == FIRST_TARGET;
        }
        return free ? era != here() : here() != null && era == next();
    }

    /** Tiene todo lo que pide la época. */
    public boolean isSupplied() {
        if (!isShip() || free || here() == null) {
            return true;
        }
        List<Supply> needs = Supply.of(here());
        for (int i = 0; i < needs.size(); i++) {
            if (loaded[i] < needs.get(i).count()) {
                return false;
            }
        }
        return true;
    }

    public void remember(BlockPos pos, boolean put) {
        BlockPos offset = pos.subtract(worldPosition);
        if (isShip() && Math.max(Math.abs(offset.getX()), Math.abs(offset.getZ())) <= half && (put ? placed.add(offset.asLong()) : placed.remove(offset.asLong()))) {
            setChanged();
        }
    }

    /** Lo que viajaría ahora mismo. */
    public Cargo cargo(ServerLevel server) {
        return Cargo.of(server, bubble(), placed, tracked);
    }

    /** Pasa del inventario a la máquina lo que haga falta, nada más. */
    public boolean load(Player player) {
        if (!isShip() || free || here() == null || isCharging()) {
            return false;
        }
        List<Supply> needs = Supply.of(here());
        boolean any = false;
        for (int i = 0; i < needs.size(); i++) {
            for (int slot = 0; slot < player.getInventory().getContainerSize() && loaded[i] < needs.get(i).count(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (stack.is(needs.get(i).item().asItem())) {
                    int taken = Math.min(stack.getCount(), needs.get(i).count() - loaded[i]);
                    stack.shrink(taken);
                    loaded[i] += taken;
                    any = true;
                }
            }
        }
        if (any) {
            sync();
            level.playSound(null, worldPosition, isSupplied() ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return any;
    }

    /** Empieza el viaje, si se puede. En creativo no hace falta cargarla. */
    public boolean start(Player player, Era era) {
        if (!isLit() || isCharging() || !reaches(era) || !isSupplied() && !player.isCreative()) {
            return false;
        }
        target = isShip() ? era : Era.PANTANO;
        charge = length();
        patience = MAX_WAIT;
        if (level instanceof ServerLevel server) {
            ServerLevel there = destination(server);
            arrival = there == null ? null : target == null ? origin : RiftTravel.home(there, worldPosition, target);
            if (arrival != null) {
                Landing.load(there, arrival);
            }
        }
        triggerAnim("rings", "travel");
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.4F, 0.6F);
        level.playSound(null, worldPosition, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 0.7F, 0.8F);
        sync();
        return true;
    }

    private ServerLevel destination(ServerLevel server) {
        return target == null ? server.getServer().overworld() : server.getServer().getLevel(target.dimension);
    }

    /** El otro lado ya está generado, o no hay otro lado. */
    public boolean isReady(ServerLevel server) {
        ServerLevel there = destination(server);
        return there == null || arrival == null || Landing.isLoaded(there, arrival);
    }

    /** El pedido de generar el destino vence a los quince segundos: hay que repetirlo. */
    public void keepLoading(ServerLevel server) {
        ServerLevel there = destination(server);
        if (there != null && arrival != null) {
            Landing.load(there, arrival);
        }
    }

    /** Cerca de dónde va a bajar. Nulo si no está por salir. */
    public BlockPos arrival() {
        return arrival;
    }

    /** La primera vez que se deja una época, los aros tardan más y se ve cómo termina. */
    private int length() {
        return !isShip() ? ACCIDENT_TICKS : showsEnding() ? Ending.of(here()).ticks() : CHARGE_TICKS;
    }

    public boolean showsEnding() {
        return isShip() && !free && here() != null;
    }

    private double progress() {
        return 1.0 - charge / (double) length();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TimeMachineBlockEntity machine) {
        if (machine.relight > 0 && level instanceof ServerLevel here && --machine.relight % 40 == 0) {
            Landing.sendLight(here, machine.bubble());
        }
        if (!machine.isCharging() || !(level instanceof ServerLevel server)) {
            return;
        }
        ServerLevel there = machine.destination(server);
        // Con todo girando, espera a que el otro lado esté listo.
        boolean ready = machine.isReady(server);
        if (machine.charge > 1 || ready || --machine.patience <= 0) {
            machine.charge--;
        }
        if ((machine.charge + machine.patience) % 100 == 0) {
            machine.keepLoading(server);
        }
        double progress = machine.progress();
        if (machine.showsEnding() && machine.charge == 80) {
            machine.triggerAnim("rings", "frenzy");
        }
        Vec3 core = Vec3.atBottomCenterOf(pos).add(0.0, 1.95, 0.0);
        double reach = machine.isShip() ? machine.half : REACH;
        // Un remolino que se cierra sobre el núcleo.
        for (int i = 0; i < 4; i++) {
            double angle = machine.charge * 0.35 + i * Math.PI / 2.0;
            double radius = 0.8 + (1.0 - progress) * (reach - 1.0);
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, core.x + Math.cos(angle) * radius, pos.getY() + 0.2 + progress * 1.8, core.z + Math.sin(angle) * radius,
                    2, 0.05, 0.05, 0.05, 0.0);
        }
        if (machine.charge % (progress > 0.6 ? 5 : 10) == 0) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8F, (float) (0.5 + progress * 1.2));
        }
        if (!machine.isShip()) {
            machine.lose(server, core);
        }
        if (machine.charge == 0) {
            server.sendParticles(ParticleTypes.FLASH, core.x, core.y, core.z, 1, 0.0, 0.0, 0.0, 0.0);
            machine.stopTriggeredAnim("rings", "travel");
            machine.stopTriggeredAnim("rings", "frenzy");
            if (there == null || machine.arrival == null) {
                server.players().stream().filter(player -> player.blockPosition().closerThan(pos, 16.0))
                        .forEach(player -> player.displayClientMessage(Component.translatable("message.finalera.machine_broken"), true));
                machine.sync();
            } else if (machine.isShip()) {
                machine.sail(server, there);
            } else {
                machine.crash(server, there);
            }
        }
    }

    /** El primer encendido: arranca bien, y a mitad de camino los aros dejan de obedecer. */
    private void lose(ServerLevel server, Vec3 core) {
        if (charge == ACCIDENT_TICKS * 3 / 5) {
            triggerAnim("rings", "frenzy");
            server.players().stream().filter(player -> player.blockPosition().closerThan(worldPosition, 24.0))
                    .forEach(player -> player.displayClientMessage(Component.translatable("message.finalera.out_of_control"), true));
            server.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 1.6F, 0.5F);
        }
        if (charge < ACCIDENT_TICKS * 3 / 5) {
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, core.x, core.y, core.z, 6, 0.6, 0.6, 0.6, 0.4);
            server.sendParticles(ParticleTypes.LARGE_SMOKE, core.x, core.y - 1.0, core.z, 2, 0.4, 0.3, 0.4, 0.02);
            if (charge % 22 == 1) {
                LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(server);
                bolt.moveTo(core.x + (server.random.nextDouble() - 0.5) * 14.0, worldPosition.getY(), core.z + (server.random.nextDouble() - 0.5) * 14.0);
                bolt.setVisualOnly(true);
                server.addFreshEntity(bolt);
            }
        }
    }

    /** La caída. La máquina desaparece del presente y queda clavada en el pantano, hecha una concha chica. */
    private void crash(ServerLevel server, ServerLevel past) {
        AABB area = new AABB(worldPosition).inflate(REACH, 3.0, REACH);
        List<Entity> travelers = new ArrayList<>(server.getEntitiesOfClass(ServerPlayer.class, area, player -> !player.isSpectator()));
        if (travelers.isEmpty()) {
            sync();
            return;
        }
        travelers.addAll(server.getEntitiesOfClass(Dinosaur.class, area, dinosaur -> dinosaur.getOwner() != null && travelers.contains(dinosaur.getOwner())));
        travelers.forEach(Entity::stopRiding);
        UUID id = UUID.randomUUID();
        BlockPos core = settle(past, arrival, id, worldPosition);
        Fleet fleet = Fleet.get(server.getServer());
        int guests = 0;
        for (Entity traveler : travelers) {
            boolean player = traveler instanceof Player;
            if (player) {
                fleet.board(traveler.getUUID(), id);
                // Despierta mirando el núcleo.
                traveler.setYRot(125.0F);
                traveler.setXRot(8.0F);
            }
            // Los jugadores adentro; los dinosaurios, que no entran, al lado de la puerta.
            Vec3 spot = player ? Vec3.atBottomCenterOf(core.offset(1, 0, 1)) : Vec3.atBottomCenterOf(RiftTravel.safeSpot(past, core.offset(9, 0, guests++ * 4)));
            Voyage.carry(traveler, past, spot);
        }
        server.setBlockAndUpdate(worldPosition, Blocks.FIRE.defaultBlockState().canSurvive(server, worldPosition) ? Blocks.FIRE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        server.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.0F, 0.6F);
    }

    /** Arma la casita en el lugar de la caída y la deja lista para empezar a cargar. Devuelve dónde quedó el núcleo. */
    public static BlockPos settle(ServerLevel past, BlockPos near, UUID id, BlockPos origin) {
        int half = Era.of(past.dimension()).bubble();
        BlockPos core = Landing.find(past, near, half, id);
        Landing.clear(past, new Bubble(core, half));
        Shell.build(past, core);
        if (past.getBlockEntity(core) instanceof TimeMachineBlockEntity machine) {
            machine.ship = id;
            machine.origin = origin;
            machine.tracked = true;
            machine.relight = 201;
            machine.half = half;
            machine.sync();
        }
        Fleet.get(past.getServer()).moved(id, past.dimension(), core);
        return core;
    }

    /** Sube a la época que sigue con todo lo que hay en la burbuja, que allá es más grande. */
    private void sail(ServerLevel server, ServerLevel there) {
        Fleet fleet = Fleet.get(server.getServer());
        UUID id = ship;
        int wider = target == null ? half : Math.max(half, target.bubble());
        BlockPos core = Landing.find(there, arrival, wider, id);
        fleet.moved(id, there.dimension(), core);
        Cargo cargo = cargo(server);
        List<Entity> arrived = Voyage.move(server, bubble(), cargo, there, core);
        for (Entity traveler : arrived) {
            if (traveler instanceof Player) {
                fleet.board(traveler.getUUID(), id);
            }
        }
        if (there.getBlockEntity(core) instanceof TimeMachineBlockEntity machine) {
            machine.half = wider;
            machine.placed = cargo.memory();
            machine.tracked = true;
            machine.relight = 201;
            machine.free |= target == null;
            java.util.Arrays.fill(machine.loaded, 0);
            machine.sync();
        }
        for (ServerPlayer left : server.players()) {
            if (fleet.belongs(left.getUUID(), id)) {
                left.sendSystemMessage(Component.translatable("message.finalera.left_behind"));
            }
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TimeMachineBlockEntity machine) {
        if (machine.charge > 1) {
            machine.charge--;
        }
        TravelEffects.around(level, machine, machine.isCharging() ? (float) machine.progress() : 0.0F);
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
        if (ship != null) {
            tag.putUUID("Ship", ship);
            tag.putInt("Half", half);
            tag.putLong("Origin", origin.asLong());
            tag.putIntArray("Loaded", loaded);
            tag.putBoolean("Free", free);
            tag.putBoolean("Tracked", tracked);
            tag.putLongArray("Placed", placed.toLongArray());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ship = tag.hasUUID("Ship") ? tag.getUUID("Ship") : null;
        half = tag.getInt("Half");
        origin = BlockPos.of(tag.getLong("Origin"));
        free = tag.getBoolean("Free");
        tracked = tag.getBoolean("Tracked");
        placed = new LongOpenHashSet(tag.getLongArray("Placed"));
        int[] saved = tag.getIntArray("Loaded");
        for (int i = 0; i < loaded.length; i++) {
            loaded[i] = i < saved.length ? saved[i] : 0;
        }
        if (tag.contains("Charge")) {
            charge = tag.getInt("Charge");
        }
    }

    /** El viaje en curso solo le interesa a la pantalla: si se cierra el mundo a mitad de camino, se cancela. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        tag.remove("Placed");
        tag.putInt("Charge", charge);
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "rings", 20, state -> {
            if (!isLit()) {
                return PlayState.STOP;
            }
            state.setAnimation(IDLE);
            return PlayState.CONTINUE;
        }).triggerableAnim("travel", TRAVEL).triggerableAnim("frenzy", FRENZY));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }
}
