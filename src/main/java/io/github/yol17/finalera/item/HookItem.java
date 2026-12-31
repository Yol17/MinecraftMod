package io.github.yol17.finalera.item;

import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.titan.TitanMeganeura;
import io.netty.buffer.ByteBuf;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * Gancho: se clava donde se apunta y, mientras se mantenga apretado, tira para allá. A la Meganeura, en el final, también se le clava: la soga sale
 * volando, la alcanza y lo va arrimando a uno. Si en el medio se cruza una rama, o ella pega un volantazo, se corta.
 */
public class HookItem extends Item {
    private static final double REACH = 32.0;
    /** Lo que avanza la soga por tick. */
    private static final double THROW = 3.2;
    public static final StreamCodec<ByteBuf, Vec3> SPOT = StreamCodec.composite(ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    /** Dónde está clavado el de cada uno. Cliente y servidor llevan su propia cuenta. */
    private static final Map<LivingEntity, Vec3> ANCHORS = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<LivingEntity, Cast> CASTS = Collections.synchronizedMap(new WeakHashMap<>());

    /** Una soga tirada a la Meganeura. */
    private static final class Cast {
        private final TitanMeganeura titan;
        private final int part;
        /** La punta mientras vuela. */
        private Vec3 tip;
        private boolean stuck;
        private int held;

        private Cast(TitanMeganeura titan, int part, Vec3 tip) {
            this.titan = titan;
            this.part = part;
            this.tip = tip;
        }

        private Vec3 goal() {
            return titan.getParts()[part].getBoundingBox().getCenter();
        }
    }

    public HookItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ANCHORS.remove(player);
        CASTS.remove(player);
        // Arriba o en las patas de la Meganeura, es para agarrarse.
        if (player.getVehicle() instanceof TitanMeganeura) {
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        Cast cast = aimed(player);
        if (cast != null) {
            CASTS.put(player, cast);
            level.playSound(player, player.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.8F, 1.0F);
            if (!level.isClientSide) {
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            }
            player.startUsingItem(hand);
            return InteractionResultHolder.consume(stack);
        }
        HitResult hit = player.pick(REACH, 1.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK) {
            level.playSound(player, player.blockPosition(), SoundEvents.FISHING_BOBBER_RETRIEVE, SoundSource.PLAYERS, 0.6F, 0.7F);
            return InteractionResultHolder.fail(stack);
        }
        ANCHORS.put(player, hit.getLocation().add(Vec3.atLowerCornerOf(((BlockHitResult) hit).getDirection().getNormal()).scale(0.6)));
        level.playSound(player, player.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 0.8F, 1.2F);
        level.playSound(player, ((BlockHitResult) hit).getBlockPos(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 0.8F);
        if (!level.isClientSide) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    /** La Meganeura a la que le apunta, si se le puede clavar y no hay nada en el medio. */
    private static Cast aimed(Player player) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getViewVector(1.0F).scale(REACH));
        HitResult wall = player.pick(REACH, 1.0F, false);
        Vec3 end = wall.getType() == HitResult.Type.MISS ? to : wall.getLocation();
        for (TitanMeganeura titan : player.level().getEntitiesOfClass(TitanMeganeura.class, player.getBoundingBox().inflate(REACH + 8.0), TitanMeganeura::canBeHooked)) {
            PartEntity<?>[] parts = titan.getParts();
            for (int i = 0; i < parts.length; i++) {
                AABB box = parts[i].getBoundingBox();
                // Un poco más grande que el cuerpo: pasa rápido.
                if (box.inflate(0.8).clip(from, end).isPresent()) {
                    return new Cast(titan, i, from);
                }
            }
        }
        return null;
    }

    /** Si está apretando el gancho, clavado o no: así se agarra uno de la Meganeura. */
    public static boolean isGripping(LivingEntity user) {
        return user.isUsingItem() && user.getUseItem().getItem() instanceof HookItem;
    }

    /** Si lo tiene clavado en algo firme en este momento. */
    public static boolean isHooked(LivingEntity user) {
        return ANCHORS.containsKey(user) && isGripping(user);
    }

    /** Si la soga lo está llevando, a donde sea. */
    public static boolean isPulled(LivingEntity user) {
        Cast cast = CASTS.get(user);
        return isHooked(user) || cast != null && cast.stuck && isGripping(user);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        Cast cast = CASTS.get(user);
        if (cast != null) {
            haul(level, user, cast);
            return;
        }
        Vec3 anchor = ANCHORS.get(user);
        if (anchor == null) {
            return;
        }
        show(level, user, anchor);
        double distance = anchor.subtract(waist(user)).length();
        user.resetFallDistance();
        if (distance < 1.6) {
            // Llegó: queda colgado, con un empujoncito para poder subirse.
            user.setDeltaMovement(user.getDeltaMovement().scale(0.4).add(0.0, 0.1, 0.0));
        } else {
            pull(user, anchor, Math.min(1.15, 0.35 + distance * 0.09));
        }
    }

    private static Vec3 waist(LivingEntity user) {
        return user.position().add(0.0, user.getBbHeight() * 0.6, 0.0);
    }

    private static void pull(LivingEntity user, Vec3 goal, double speed) {
        Vec3 way = goal.subtract(waist(user)).normalize().scale(speed);
        user.setDeltaMovement(user.getDeltaMovement().scale(0.55).add(way.scale(0.45)).add(0.0, 0.05, 0.0));
    }

    /** La soga a la Meganeura, tick a tick: vuela, se clava y arrastra. */
    private static void haul(Level level, LivingEntity user, Cast cast) {
        cast.held++;
        if (!cast.titan.isAlive() || !cast.titan.canBeHooked()) {
            cut(level, user);
            return;
        }
        Vec3 goal = cast.goal();
        if (!cast.stuck) {
            Vec3 way = goal.subtract(cast.tip);
            if (way.length() <= THROW + 1.0) {
                cast.stuck = true;
                cast.tip = goal;
                level.playSound(null, goal.x, goal.y, goal.z, SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 2.0F, 0.7F);
            } else {
                cast.tip = cast.tip.add(way.normalize().scale(THROW));
            }
            show(level, user, cast.tip);
            if (cast.held > 22) {
                cut(level, user);
            }
            return;
        }
        cast.tip = goal;
        show(level, user, goal);
        // El que decide es el servidor: el cliente solo se mueve.
        if (!level.isClientSide && (!cast.titan.isSteady() || goal.distanceTo(user.getEyePosition()) > REACH + 10.0 || isCrossed(level, user, goal))) {
            cut(level, user);
            return;
        }
        user.resetFallDistance();
        if (!level.isClientSide && goal.distanceTo(waist(user)) < 3.6 && user instanceof Player player) {
            CASTS.remove(user);
            show(level, user, null);
            cast.titan.mount(player);
            return;
        }
        // Ella no para: hay que ir más rápido.
        pull(user, goal, Math.min(1.9, 0.9 + cast.held * 0.06));
    }

    private static boolean isCrossed(Level level, LivingEntity user, Vec3 goal) {
        return level.clip(new ClipContext(user.getEyePosition(), goal, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, user)).getType() != HitResult.Type.MISS;
    }

    /** Se cortó. */
    private static void cut(Level level, LivingEntity user) {
        CASTS.remove(user);
        if (level.isClientSide) {
            return;
        }
        show(level, user, null);
        level.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 2.0F, 0.6F);
        level.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.CHAIN_BREAK, SoundSource.PLAYERS, 2.0F, 1.2F);
        ItemStack hook = user.getUseItem();
        user.stopUsingItem();
        if (user instanceof Player player && !hook.isEmpty()) {
            player.getCooldowns().addCooldown(hook.getItem(), 15);
        }
    }

    /** Dónde está la punta, para que la dibujen todas las pantallas. */
    private static void show(Level level, LivingEntity user, Vec3 tip) {
        Optional<Vec3> now = Optional.ofNullable(tip);
        if (!level.isClientSide && !user.getData(ModAttachments.ROPE).equals(now)) {
            user.setData(ModAttachments.ROPE, now);
        }
    }

    @Override
    public void onStopUsing(ItemStack stack, LivingEntity user, int left) {
        ANCHORS.remove(user);
        CASTS.remove(user);
        show(user.level(), user, null);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.finalera.hook").withStyle(ChatFormatting.GRAY));
    }
}
