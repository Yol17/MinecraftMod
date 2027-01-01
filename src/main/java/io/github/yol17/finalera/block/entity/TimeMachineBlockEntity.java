package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.block.ChargeLightBlock;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.registry.ModBlocks;
import io.github.yol17.finalera.item.RiftCellItem;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.GlobalPos;
import io.github.yol17.finalera.world.EraWeather;
import io.github.yol17.finalera.ship.Migration;
import io.github.yol17.finalera.block.BridgeBlock;
import io.github.yol17.finalera.ship.CoreRifts;
import io.github.yol17.finalera.ship.Lobby;
import io.github.yol17.finalera.ship.Lookout;
import io.github.yol17.finalera.ship.Interior;
import io.github.yol17.finalera.block.TimeMachineBlock;
import io.github.yol17.finalera.client.TravelEffects;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.ship.Fleet;
import io.github.yol17.finalera.ship.Landing;
import io.github.yol17.finalera.ship.Shell;
import io.github.yol17.finalera.ship.Supply;
import io.github.yol17.finalera.ship.Voyage;
import io.github.yol17.finalera.world.Ending;
import io.github.yol17.finalera.titan.TitanRifts;
import io.github.yol17.finalera.world.Era;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * El núcleo. Recién construido se descontrola y tira a todos al Carbonífero. Desde ahí vive adentro del amonite, en {@link Interior}:
 * se carga con lo que da cada época para subir a la siguiente, y a las que ya visitó vuelve cuando quiera.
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
    /** Cuánto dura el túnel, como mínimo. */
    public static final int TRANSIT_TICKS = 130;
    private static final int PLACES = Era.values().length + 1;
    /** Nulo hasta el accidente. */
    private UUID ship;
    private final int[] loaded = new int[Supply.KINDS];
    /** Dónde está el amonite; nulo es el presente. */
    private Era era;
    /** La parada más nueva a la que llegó. */
    private int farthest;
    /** Ya volvió a casa una vez: puede ir a donde quiera. */
    private boolean free;
    /** Dónde quedó apoyada en cada época, para volver al mismo lugar. La última es el presente. */
    private final long[] places = new long[PLACES];

    /** A dónde va; nulo es el presente. */
    private Era target;
    private int charge;
    private BlockPos arrival;
    private int patience;
    /** Es la primera vez que hace ese salto. */
    private boolean forward;
    /** Lo que falta de túnel, y de qué año salió. */
    private int transit;
    private int leaving;
    /** La batería, de 0 a 100, y lo que falta descontar del viaje en curso. */
    private int energy;
    private int owed;
    /** Cuántos niveles de sala tiene construidos: cada uno le ahorra uno por ciento a cada viaje. */
    private int upgrades;
    private boolean dressed;
    /** Qué forma tiene por dentro: cero, el corazón bajo con un pasillo; uno, el lobby alto; dos, además el camarote y los enchufes del puente; tres, la pared del depósito; cuatro, el taller, el laboratorio y la galería. */
    private static final int LAYOUT = 4;
    private int layout;
    /** Qué parada marca el dial del puente, en millones de años; cero es el presente. */
    private int chosen = -1;
    /** Las de antes no conocían las celdas: hay que darle las primeras. */
    private boolean equipped = true;
    /** Ya se fijó si la concha chica de una versión anterior podía pasar a la grande. */
    private boolean stretched;
    private final Lookout lookout = new Lookout();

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

    public UUID ship() {
        return ship;
    }

    /** Entre una época y otra. */
    public boolean isInTransit() {
        return transit > 0;
    }

    public int transit() {
        return transit;
    }

    public int leaving() {
        return leaving;
    }

    public int energy() {
        return energy;
    }

    /** Más lejos, más gasta. Desde el presente la grieta tira sola para atrás y no cuesta nada. */
    public int cost(Era to) {
        if (era == null) {
            return 0;
        }
        int stop = to == null ? Era.values().length : to.ordinal();
        return Math.max(5, 15 + 5 * Math.abs(stop - era.ordinal()) - upgrades);
    }

    public int upgrades() {
        return upgrades;
    }

    public boolean affords(Era to) {
        return energy >= cost(to);
    }

    public void setEnergy(int energy) {
        this.energy = Math.clamp(energy, 0, 100);
        sync();
    }

    /** Vacía una celda en la batería. Lo que no entra queda en la celda. */
    public void feed(Player player, ItemStack cell) {
        int moved = Math.min(RiftCellItem.charge(cell), 100 - energy);
        if (moved > 0) {
            RiftCellItem.setCharge(cell, RiftCellItem.charge(cell) - moved);
            setEnergy(energy + moved);
            level.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 0.7F + energy * 0.006F);
        }
        player.displayClientMessage(Component.translatable(moved > 0 ? "message.finalera.fed" : energy >= 100 ? "message.finalera.battery_full" : "message.finalera.cell_empty", energy), true);
    }

    /** Las diez luces del piso. */
    private void gauge(ServerLevel inside) {
        for (int i = 0; i < 10; i++) {
            BlockState light = ModBlocks.CHARGE_LIGHT.get().defaultBlockState().setValue(ChargeLightBlock.LIT, energy > i * 10);
            BlockPos pos = Interior.gauge(worldPosition, i);
            if (inside.getBlockState(pos) != light) {
                inside.setBlock(pos, light, 2);
            }
            // Las mismas, en el puente.
            BlockPos high = Lobby.light(worldPosition, i);
            if (inside.getBlockState(high).is(ModBlocks.CHARGE_LIGHT.get()) && inside.getBlockState(high) != light) {
                inside.setBlock(high, light, 2);
            }
        }
    }

    public Lookout lookout() {
        return lookout;
    }

    /** El interior se acaba de armar con la forma nueva. */
    public void furnished() {
        layout = LAYOUT;
        setChanged();
    }

    /** A dónde puede ir ahora, de lo más viejo a lo más nuevo. El cero es el presente. */
    private List<Integer> options() {
        List<Integer> all = new ArrayList<>();
        for (Era any : Era.values()) {
            if (reaches(any)) {
                all.add(any.millions);
            }
        }
        if (reaches(null)) {
            all.add(0);
        }
        return all;
    }

    /** Lo que marca el dial. Si ya no se puede ir ahí, la que sigue en el viaje. Menos uno si no hay a dónde. */
    public int chosen() {
        List<Integer> all = options();
        if (all.contains(chosen)) {
            return chosen;
        }
        int next = isAtFrontier() && next() != null ? next().millions : -1;
        return all.contains(next) ? next : all.isEmpty() ? -1 : all.getLast();
    }

    /** Gira el dial del puente. */
    public void turn(Player player, int way) {
        List<Integer> all = options();
        if (all.isEmpty() || isBusy()) {
            return;
        }
        chosen = all.get(Math.floorMod(all.indexOf(chosen()) + way, all.size()));
        sync();
        level.playSound(null, Lobby.dial(worldPosition), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.BLOCKS, 0.8F, 0.7F + all.indexOf(chosen) * 0.08F);
        player.displayClientMessage(destinationName(), true);
    }

    public Component destinationName() {
        int stop = chosen();
        return stop < 0 ? Component.translatable("screen.finalera.unbuilt") : stop == 0 ? Component.translatable("message.finalera.dial_home", cost(null))
                : Component.translatable("message.finalera.dial", stop, Era.at(stop).title(), cost(Era.at(stop)));
    }

    /** La palanca del puente: sale hacia lo que marca el dial, o avisa qué falta. */
    public boolean pull(Player player) {
        int stop = chosen();
        Era to = stop <= 0 ? null : Era.at(stop);
        if (stop >= 0 && start(player, to)) {
            return true;
        }
        if (!isBusy()) {
            player.displayClientMessage(Component.translatable(stop < 0 ? "screen.finalera.unbuilt" : isForward(to) && !isSupplied() ? "message.finalera.lever_supplies" : "message.finalera.lever_energy", energy, cost(to)), true);
        }
        return false;
    }

    /** Es una de repuesto: que venga con celdas. */
    public void rescue() {
        equipped = false;
    }

    /** La deja lista en ese punto del viaje. */
    public void launch(UUID ship, Era era, int farthest, boolean free, BlockPos origin, BlockPos outside) {
        this.ship = ship;
        this.era = era;
        this.farthest = farthest;
        this.free = free;
        places[PLACES - 1] = origin.asLong();
        places[era == null ? PLACES - 1 : era.ordinal()] = outside.asLong();
        lookout.show();
        sync();
    }

    public void inherit(int[] cargo) {
        System.arraycopy(cargo, 0, loaded, 0, loaded.length);
        sync();
    }

    public int loaded(int kind) {
        return loaded[kind];
    }

    public Era here() {
        return isShip() ? era : level == null ? null : Era.of(level.dimension());
    }

    /** Está en la última parada que alcanzó: lo que se cargue sirve para la que sigue. */
    public boolean isAtFrontier() {
        return isShip() && !free && era != null && era.ordinal() == farthest;
    }

    /** La parada que sigue, o nulo si después viene el presente. */
    public Era next() {
        return farthest + 1 >= Era.values().length ? null : Era.values()[farthest + 1];
    }

    /** Un salto que nunca hizo. Los demás son gratis. */
    public boolean isForward(Era era) {
        return isShip() && !free && (era == null || era.ordinal() > farthest);
    }

    /** Si el reloj deja elegir ese destino. Nulo es el presente. */
    public boolean reaches(Era era) {
        if (level == null) {
            return false;
        }
        if (!isShip()) {
            return level.dimension() == Level.OVERWORLD && era == FIRST_TARGET;
        }
        return era != here() && (!isForward(era) || isAtFrontier() && era == next());
    }

    /** Tiene todo lo que pide la época. */
    public boolean isSupplied() {
        if (!isAtFrontier()) {
            return true;
        }
        List<Supply> needs = Supply.of(era);
        for (int i = 0; i < needs.size(); i++) {
            if (loaded[i] < needs.get(i).count()) {
                return false;
            }
        }
        return true;
    }

    /** Pasa del inventario a la máquina lo que haga falta, nada más. */
    public boolean load(Player player) {
        if (!isAtFrontier() || isBusy()) {
            return false;
        }
        boolean any = Supply.gather(player, Supply.of(here()), loaded, io.github.yol17.finalera.ship.Depot.supplier(player));
        if (any) {
            sync();
            level.playSound(null, worldPosition, isSupplied() ? SoundEvents.BEACON_POWER_SELECT : SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return any;
    }

    /** Empieza el viaje, si se puede. En creativo no hace falta cargarla. */
    public boolean start(Player player, Era era) {
        if (!isLit() || isBusy() || !reaches(era) || !player.isCreative() && (isForward(era) && !isSupplied() || isShip() && !affords(era))) {
            return false;
        }
        if (level instanceof ServerLevel server && !player.isCreative() && isForward(era) && era != null && !TitanRifts.allows(server.getServer(), era)) {
            player.displayClientMessage(Component.translatable("message.finalera.titan_rifts_missing", TitanRifts.get(server.getServer()).count(Era.PANTANO)), true);
            return false;
        }
        forward = isForward(era);
        target = isShip() ? era : Era.PANTANO;
        charge = length();
        patience = MAX_WAIT;
        if (level instanceof ServerLevel server) {
            ServerLevel there = destination(server);
            arrival = there == null ? null : landing(server, there);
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

    private boolean isBusy() {
        return isCharging() || isInTransit();
    }

    /** Donde ya estuvo, vuelve al mismo lugar. */
    private BlockPos landing(ServerLevel server, ServerLevel there) {
        long known = places[target == null ? PLACES - 1 : target.ordinal()];
        GlobalPos now = isShip() ? Fleet.get(server.getServer()).at(ship) : null;
        return known != 0L ? BlockPos.of(known) : RiftTravel.home(there, now == null ? worldPosition : now.pos(), target);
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
        return isShip() && forward && era != null;
    }

    private double progress() {
        return 1.0 - charge / (double) length();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TimeMachineBlockEntity machine) {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        if (machine.isShip()) {
            if (level.dimension() != Interior.LEVEL) {
                Migration.run(server, machine);
                return;
            }
            machine.live(server);
        }
        if (!machine.isCharging()) {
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
        double reach = REACH;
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
                machine.depart(server, there);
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
        settle(past, arrival, id, worldPosition);
        ServerLevel inside = Interior.level(server.getServer());
        BlockPos core = Interior.center(Fleet.get(server.getServer()).slot(id));
        Interior.stock(inside, core);
        Fleet fleet = Fleet.get(server.getServer());
        int guests = 0;
        for (Entity traveler : travelers) {
            boolean player = traveler instanceof Player;
            if (player) {
                fleet.board(traveler.getUUID(), id);
                // Despierta mirando el núcleo.
                traveler.setYRot(124.0F);
                traveler.setXRot(8.0F);
            }
            // Los que son demasiado altos para el corazón quedan afuera, al lado de la puerta.
            if (!player && traveler.getBbHeight() > 7.5F) {
                Voyage.carry(traveler, past, Shell.threshold(Fleet.get(server.getServer()).at(id).pos()).add(4.0 + guests++ * 4, 0.0, 0.0));
            } else {
                Voyage.carry(traveler, inside, Vec3.atBottomCenterOf(player ? core.offset(3, 0, 2) : core.offset(4, 0, -3)));
            }
        }
        server.setBlockAndUpdate(worldPosition, Blocks.FIRE.defaultBlockState().canSurvive(server, worldPosition) ? Blocks.FIRE.defaultBlockState() : Blocks.AIR.defaultBlockState());
        server.playSound(null, worldPosition, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 1.0F, 0.6F);
    }

    /** Clava el amonite en el lugar de la caída y arma lo de adentro. Devuelve dónde quedó, afuera. */
    public static BlockPos settle(ServerLevel past, BlockPos near, UUID id, BlockPos origin) {
        BlockPos outside = Landing.site(past, near, id);
        int shape = Shell.shapeOf(past.getServer());
        Shell.settle(past, outside, shape, false);
        Fleet fleet = Fleet.get(past.getServer());
        fleet.moved(id, past.dimension(), outside);
        fleet.reshape(id, shape);
        Era era = Era.of(past.dimension());
        Interior.build(Interior.level(past.getServer()), Interior.center(fleet.slot(id))).launch(id, era, era == null ? 0 : era.ordinal(), false, origin, outside);
        return outside;
    }

    /** Lo de todos los días: mirar para afuera y, si está viajando, llegar. */
    private void live(ServerLevel inside) {
        if (inside.players().stream().noneMatch(player -> Interior.area(worldPosition).contains(player.position()))) {
            transit = 0;
            energy -= owed;
            owed = 0;
            return;
        }
        if (!equipped) {
            equipped = true;
            Interior.give(inside, worldPosition, ModItems.RIFT_CELL.toStack());
            Interior.give(inside, worldPosition, ModItems.RIFT_CELL.toStack());
            setEnergy(Math.max(energy, 20));
        }
        // La carga se va gastando durante el túnel, como una pila.
        if (owed > 0 && inside.getGameTime() % 3L == 0L) {
            owed--;
            setEnergy(energy - 1);
        }
        if (inside.getGameTime() % 4L == 0L && !isBusy() && inside.getBlockEntity(Lobby.dock(worldPosition)) instanceof CellDockBlockEntity dock) {
            dock.drain(this);
        }
        if (inside.getGameTime() % 4L == 0L) {
            io.github.yol17.finalera.ship.DepotWall.tick(inside, worldPosition, io.github.yol17.finalera.ship.Depots.get(inside.getServer()).of(ship));
        }
        if (inside.getGameTime() % 5L == 0L) {
            gauge(inside);
            BlockPos lever = Lobby.lever(worldPosition);
            BlockState handle = inside.getBlockState(lever);
            if (handle.is(ModBlocks.TRAVEL_LEVER.get()) && handle.getValue(BridgeBlock.POWERED) != isBusy()) {
                inside.setBlock(lever, handle.setValue(BridgeBlock.POWERED, isBusy()), 2);
            }
        }
        if (inside.getGameTime() % 20L == 0L) {
            int built = Interior.upgrades(inside, worldPosition);
            if (built != upgrades) {
                upgrades = built;
                sync();
            }
            if (layout < LAYOUT && transit == 0 && charge == 0) {
                dressed &= layout > 0;
                int from = layout;
                layout = LAYOUT;
                setChanged();
                Lobby.renew(inside, worldPosition, from);
            }
            CoreRifts.show(inside, worldPosition, era);
            if (!dressed) {
                dressed = true;
                Interior.dressHeart(inside, worldPosition);
                setChanged();
            }
        }
        GlobalPos place = Fleet.get(inside.getServer()).at(ship);
        ServerLevel outside = place == null ? null : inside.getServer().getLevel(place.dimension());
        if (outside == null) {
            return;
        }
        if (inside.getGameTime() % 40L == 0L) {
            Lookout.keep(outside, place.pos());
            EraWeather.follow(outside);
            if (!stretched && transit == 0 && charge == 0 && Landing.isLoaded(outside, place.pos())) {
                stretched = true;
                Shell.stretch(outside, place.pos(), ship);
            }
        }
        // Sobre el final de la cuenta, el paisaje se deshace.
        if (charge > 0 && charge < 55) {
            lookout.dissolve();
        }
        // Primero se ve el túnel; el paisaje nuevo aparece al final.
        if (transit < 62) {
            lookout.tick(inside, worldPosition, outside, place.pos());
        }
        // No llega hasta que se vea algo por la ventana.
        if (transit > 1 || transit == 1 && (lookout.isFull() || --patience <= 0)) {
            transit--;
            if (transit == 0) {
                sync();
                Component welcome = era == null ? Component.translatable("message.finalera.welcome_home") : era.welcome();
                inside.players().stream().filter(player -> Interior.area(worldPosition).contains(player.position())).forEach(player -> player.displayClientMessage(welcome, true));
            }
        }
    }

    /** Mueve el amonite a la otra época. Lo de adentro, y los que están adentro, ni se enteran. */
    private void depart(ServerLevel inside, ServerLevel there) {
        Fleet fleet = Fleet.get(inside.getServer());
        GlobalPos old = fleet.at(ship);
        ServerLevel before = inside.getServer().getLevel(old.dimension());
        int stop = target == null ? PLACES - 1 : target.ordinal();
        // Donde ya estuvo no se empareja nada: puede haber algo construido alrededor.
        boolean known = places[stop] == arrival.asLong() && (stop < PLACES - 1 || free);
        BlockPos outside = known ? arrival : Landing.site(there, arrival, ship);
        int worn = fleet.shape(ship);
        int shape = Shell.shapeOf(inside.getServer());
        if (known && !Shell.fits(there, outside, shape, Shell.SMALL)) {
            // Alrededor hay algo de alguien: ahí se achica, como antes.
            shape = Shell.SMALL;
            Shell.free(there, outside);
            Shell.build(there, outside, shape);
        } else {
            Shell.settle(there, outside, shape, known);
        }
        if (before != null) {
            before.getChunk(old.pos());
            Shell.remove(before, old.pos(), worn);
            for (ServerPlayer left : before.players()) {
                if (fleet.belongs(left.getUUID(), ship)) {
                    left.sendSystemMessage(Component.translatable("message.finalera.left_behind"));
                }
            }
        }
        fleet.moved(ship, there.dimension(), outside);
        fleet.reshape(ship, shape);
        places[stop] = outside.asLong();
        leaving = era == null ? 0 : showsEnding() ? Ending.of(era).millions() : era.millions;
        if (forward) {
            farthest = Math.max(farthest, target == null ? farthest : target.ordinal());
            free |= target == null;
            java.util.Arrays.fill(loaded, 0);
        }
        owed = Math.min(energy, cost(target));
        era = target;
        forward = false;
        transit = TRANSIT_TICKS;
        patience = MAX_WAIT;
        lookout.show();
        Lookout.keep(there, outside);
        sync();
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, TimeMachineBlockEntity machine) {
        if (machine.charge > 1) {
            machine.charge--;
        }
        if (machine.transit > 1) {
            machine.transit--;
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
            tag.putInt("Era", era == null ? 0 : era.millions);
            tag.putInt("Farthest", farthest);
            tag.putLongArray("Places", places);
            tag.putIntArray("Loaded", loaded);
            tag.putBoolean("Free", free);
            tag.putInt("Energy", energy);
            tag.putInt("Owed", owed);
            tag.putInt("Upgrades", upgrades);
            tag.putBoolean("Dressed", dressed);
            tag.putInt("Layout", layout);
            tag.putInt("Chosen", chosen);
            tag.putBoolean("Equipped", equipped);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ship = tag.hasUUID("Ship") ? tag.getUUID("Ship") : null;
        era = Era.at(tag.getInt("Era"));
        farthest = tag.getInt("Farthest");
        free = tag.getBoolean("Free");
        energy = tag.getInt("Energy");
        owed = tag.getInt("Owed");
        upgrades = tag.getInt("Upgrades");
        dressed = tag.getBoolean("Dressed");
        layout = tag.contains("Layout") ? tag.getInt("Layout") : tag.getBoolean("Lobby") ? 1 : 0;
        chosen = tag.contains("Chosen") ? tag.getInt("Chosen") : -1;
        equipped = tag.getBoolean("Equipped");
        long[] spots = tag.getLongArray("Places");
        for (int i = 0; i < places.length; i++) {
            places[i] = i < spots.length ? spots[i] : 0L;
        }
        // Las de antes guardaban solo de dónde habían salido.
        if (tag.contains("Origin")) {
            places[PLACES - 1] = tag.getLong("Origin");
        }
        int[] saved = tag.getIntArray("Loaded");
        for (int i = 0; i < loaded.length; i++) {
            loaded[i] = i < saved.length ? saved[i] : 0;
        }
        if (tag.contains("Charge")) {
            charge = tag.getInt("Charge");
            forward = tag.getBoolean("Forward");
            transit = tag.getInt("Transit");
            leaving = tag.getInt("Leaving");
        }
    }

    public BlockPos origin() {
        return BlockPos.of(places[PLACES - 1]);
    }

    public int[] cargo() {
        return loaded.clone();
    }

    /** El viaje en curso solo le interesa a la pantalla: si se cierra el mundo a mitad de camino, se cancela. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveWithoutMetadata(registries);
        tag.putInt("Charge", charge);
        tag.putBoolean("Forward", forward);
        tag.putInt("Transit", transit);
        tag.putInt("Leaving", leaving);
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
