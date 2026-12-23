package io.github.yol17.finalera.notebook;

import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.Era;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** Con el cuaderno encima, mirar algo nuevo durante un segundo alcanza para anotarlo. */
public final class Observer {
    private static final int EVERY = 10;
    private static final int LOOKS = 2;
    private static final double BLOCK_RANGE = 7.0;
    private static final double ANIMAL_RANGE = 24.0;
    private static final Map<ServerPlayer, Look> LOOKING = new WeakHashMap<>();

    private record Look(Page page, int times) {
    }

    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % EVERY != 0 || player.isSpectator()
                || !player.getInventory().contains(stack -> stack.is(ModItems.FIELD_NOTEBOOK.get()))) {
            return;
        }
        Era here = Era.of(player.level().dimension());
        if (here != null) {
            discover(player, Page.of(here).getFirst());
        }
        Page page = target(player, here);
        if (page == null || FieldNotes.of(player).has(page)) {
            LOOKING.remove(player);
            return;
        }
        Look last = LOOKING.get(player);
        int times = last != null && last.page == page ? last.times + 1 : 1;
        if (times > LOOKS) {
            LOOKING.remove(player);
            discover(player, page);
        } else {
            LOOKING.put(player, new Look(page, times));
        }
    }

    private static Page target(ServerPlayer player, Era here) {
        Vec3 eye = player.getEyePosition();
        Vec3 reach = player.getViewVector(1.0F).scale(ANIMAL_RANGE);
        EntityHitResult animal = ProjectileUtil.getEntityHitResult(player.level(), player, eye, eye.add(reach),
                new AABB(eye, eye.add(reach)).inflate(1.0), entity -> entity instanceof LivingEntity && Page.seen(entity, here) != null, 0.4F);
        if (animal != null && player.hasLineOfSight(animal.getEntity())) {
            return Page.seen(animal.getEntity(), here);
        }
        HitResult block = player.pick(BLOCK_RANGE, 1.0F, false);
        return block instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK ? Page.seen(player.level().getBlockState(hit.getBlockPos()), here) : null;
    }

    public static void discover(ServerPlayer player, Page page) {
        FieldNotes notes = FieldNotes.of(player);
        if (notes.has(page)) {
            return;
        }
        FieldNotes more = notes.with(page);
        player.setData(ModAttachments.FIELD_NOTES, more);
        player.displayClientMessage(Component.translatable("message.finalera.new_page", page.title().copy().withStyle(ChatFormatting.GOLD),
                more.count(page.era), Page.of(page.era).size()), true);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0F, 1.0F);
        for (Era era : Era.values()) {
            if (more.unlocked(era) && !notes.unlocked(era)) {
                player.sendSystemMessage(Component.translatable("message.finalera.era_unlocked", era.title().copy().withStyle(ChatFormatting.GOLD), era.millions));
                player.level().playSound(null, player.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.0F);
            }
        }
    }

    private Observer() {
    }
}
