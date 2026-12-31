package io.github.yol17.finalera.notebook;

import io.github.yol17.finalera.FinalEra;
import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.titan.Titan;
import io.github.yol17.finalera.titan.TitanKind;
import io.github.yol17.finalera.titan.TitanMove;
import io.github.yol17.finalera.titan.TitanSecret;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.UnaryOperator;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Escribe en el cuaderno lo que se va viviendo contra un titán. Durante la pelea no avisa nada: recién brilla después. */
@EventBusSubscriber(modid = FinalEra.MOD_ID)
public final class TitanNotes {
    private static final String KEPT = "FinalEraNotebook";

    private static void change(Player player, UnaryOperator<TitanLore> how) {
        TitanLore before = TitanLore.of(player);
        TitanLore after = how.apply(before);
        if (after != before) {
            player.setData(ModAttachments.TITAN_LORE, after);
        }
    }

    public static void seen(Player player, TitanMove move) {
        change(player, lore -> lore.seen(move));
    }

    public static void dodged(Player player, TitanMove move) {
        change(player, lore -> lore.dodged(move));
    }

    public static void found(Player player, TitanSecret secret) {
        change(player, lore -> lore.found(secret));
    }

    public static void won(Player player, TitanKind titan) {
        change(player, lore -> lore.won(titan));
    }

    /** Ya terminó: si hay algo nuevo, el cuaderno brilla. */
    public static void announce(Player player) {
        // Sin nada anotado no hay nada que avisar, y preguntarlo ya le mandaría datos.
        if (player.hasData(ModAttachments.TITAN_LORE)) {
            change(player, TitanLore::glowing);
        }
    }

    public static void read(Player player) {
        change(player, TitanLore::read);
    }

    /** Cuándo murió cada uno: el juego a veces avisa dos veces de la misma muerte. */
    private static final Map<Player, Long> DIED = new WeakHashMap<>();

    /** Qué lo mató, y en qué fase. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Player player) || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        Long last = DIED.put(player, level.getGameTime());
        if (last != null && last == level.getGameTime()) {
            return;
        }
        List<Titan> near = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (entity instanceof Titan titan && titan.isAlive() && !titan.isAsleep() && titan.isInside(player)) {
                near.add(titan);
            }
        }
        for (Titan titan : near) {
            TitanMove move = titan.blame(player);
            change(player, lore -> lore.killed(titan.kind(), titan.phase(), move));
        }
    }

    /** El cuaderno no se cae al morir: si no, no estaría a mano justo cuando tiene algo nuevo. */
    @SubscribeEvent
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Player player && event.getDrops().removeIf(drop -> drop.getItem().is(ModItems.FIELD_NOTEBOOK.get()))) {
            CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
            kept.putBoolean(KEPT, true);
            player.getPersistentData().put(Player.PERSISTED_NBT_TAG, kept);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        Player player = event.getEntity();
        CompoundTag kept = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (kept.getBoolean(KEPT)) {
            kept.remove(KEPT);
            ItemStack book = ModItems.FIELD_NOTEBOOK.toStack();
            if (!player.getInventory().add(book)) {
                player.drop(book, false);
            }
        }
        announce(player);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        announce(event.getEntity());
    }

    private TitanNotes() {
    }
}
