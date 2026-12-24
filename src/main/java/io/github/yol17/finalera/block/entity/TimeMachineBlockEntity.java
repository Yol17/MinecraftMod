package io.github.yol17.finalera.block.entity;

import io.github.yol17.finalera.block.TimeMachineBlock;
import io.github.yol17.finalera.entity.Dinosaur;
import io.github.yol17.finalera.notebook.FieldNotes;
import io.github.yol17.finalera.registry.ModBlockEntities;
import io.github.yol17.finalera.rift.RiftTravel;
import io.github.yol17.finalera.world.Era;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/** Junta velocidad durante cuatro segundos y se lleva a los que estén cerca, con sus dinosaurios. */
public class TimeMachineBlockEntity extends BlockEntity implements GeoBlockEntity {
    public static final int CHARGE_TICKS = 80;
    private static final int MAX_WAIT = 400;
    private static final double REACH = 4.5;
    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation TRAVEL = RawAnimation.begin().thenPlay("travel");

    private final AnimatableInstanceCache animations = GeckoLibUtil.createInstanceCache(this);
    private Era target;
    private int charge;
    /** Lugar de llegada que se está generando, y cuánto más se lo espera. */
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

    /** Empieza el viaje si esa parada ya está abierta para el jugador. */
    public boolean start(Player player, Era era) {
        if (!isLit() || isCharging() || level == null || level.dimension() != Level.OVERWORLD || !FieldNotes.canTravel(player, era)) {
            return false;
        }
        target = era;
        charge = CHARGE_TICKS;
        patience = MAX_WAIT;
        arrival = level instanceof ServerLevel server ? RiftTravel.prepare(server, worldPosition, era) : null;
        triggerAnim("rings", "travel");
        level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1.4F, 0.6F);
        level.playSound(null, worldPosition, SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 0.7F, 0.8F);
        return true;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, TimeMachineBlockEntity machine) {
        if (!machine.isCharging() || !(level instanceof ServerLevel server)) {
            return;
        }
        // Con todo girando, espera a que el otro lado esté listo.
        if (machine.charge > 1 || machine.isReady(server) || --machine.patience <= 0) {
            machine.charge--;
        }
        double progress = 1.0 - machine.charge / (double) CHARGE_TICKS;
        Vec3 core = Vec3.atBottomCenterOf(pos).add(0.0, 1.95, 0.0);
        // Un remolino que se cierra sobre el núcleo.
        for (int i = 0; i < 4; i++) {
            double angle = machine.charge * 0.35 + i * Math.PI / 2.0;
            double radius = 0.8 + (1.0 - progress) * (REACH - 1.0);
            server.sendParticles(ParticleTypes.REVERSE_PORTAL, core.x + Math.cos(angle) * radius, pos.getY() + 0.2 + progress * 1.8, core.z + Math.sin(angle) * radius,
                    1, 0.05, 0.05, 0.05, 0.0);
        }
        if (machine.charge % 10 == 0) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 0.8F, (float) (0.5 + progress * 1.2));
        }
        if (machine.charge == 0) {
            server.sendParticles(ParticleTypes.FLASH, core.x, core.y, core.z, 1, 0.0, 0.0, 0.0, 0.0);
            machine.travel(server);
        }
    }

    private boolean isReady(ServerLevel server) {
        ServerLevel past = server.getServer().getLevel(target.dimension);
        return past == null || arrival == null || past.hasChunk(arrival.getX() >> 4, arrival.getZ() >> 4);
    }

    private void travel(ServerLevel server) {
        stopTriggeredAnim("rings", "travel");
        AABB area = new AABB(worldPosition).inflate(REACH, 3.0, REACH);
        List<Entity> travelers = new ArrayList<>(server.getEntitiesOfClass(ServerPlayer.class, area, player -> !player.isSpectator()));
        if (travelers.isEmpty()) {
            return;
        }
        travelers.addAll(server.getEntitiesOfClass(Dinosaur.class, area, dinosaur -> dinosaur.getOwner() != null && travelers.contains(dinosaur.getOwner())));
        travelers.forEach(Entity::stopRiding);
        for (Entity traveler : travelers) {
            DimensionTransition trip = RiftTravel.travel(server, traveler, worldPosition, target);
            if (trip != null) {
                traveler.changeDimension(trip);
            } else if (traveler instanceof Player player) {
                player.displayClientMessage(Component.translatable("message.finalera.machine_broken"), true);
            }
        }
        server.playSound(null, worldPosition, SoundEvents.ENDERMAN_TELEPORT, SoundSource.BLOCKS, 1.0F, 0.5F);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "rings", 20, state -> {
            if (!isLit()) {
                return PlayState.STOP;
            }
            state.setAnimation(IDLE);
            return PlayState.CONTINUE;
        }).triggerableAnim("travel", TRAVEL));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animations;
    }
}
