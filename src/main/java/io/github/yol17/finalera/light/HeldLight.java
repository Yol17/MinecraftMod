package io.github.yol17.finalera.light;

import io.github.yol17.finalera.registry.ModAttachments;
import io.github.yol17.finalera.registry.ModItems;
import io.github.yol17.finalera.world.Era;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/** Cuánto alumbra lo que alguien lleva en la mano. Vale igual en el servidor y en la pantalla de cada jugador. */
public final class HeldLight {
    public static final int LANTERN = 15;
    /** Antorcha en la mano, según cuánto le queda: recién prendida, pareja y por apagarse. Siempre menos que el farol. */
    private static final int[] TORCH = {12, 10, 6};

    /** El Carbonífero tiene más oxígeno: ahí el fuego se porta distinto. */
    public static boolean isRichAir(Level level) {
        Era era = Era.of(level.dimension());
        return era == Era.PANTANO || era == Era.QUEMADO;
    }

    public static boolean isLantern(ItemStack stack) {
        return stack.is(ModItems.AMBER_LANTERN.get());
    }

    public static boolean holdsLantern(LivingEntity holder) {
        return isLantern(holder.getMainHandItem()) || isLantern(holder.getOffhandItem());
    }

    public static boolean holdsTorch(LivingEntity holder) {
        return holder.getMainHandItem().is(Items.TORCH) || holder.getOffhandItem().is(Items.TORCH);
    }

    /** De 0 a 15. Fuera del Carbonífero la antorcha en la mano no alumbra, como siempre. */
    public static int of(Player player) {
        if (player.isSpectator() || !player.isAlive()) {
            return 0;
        }
        if (holdsLantern(player)) {
            return LANTERN;
        }
        if (holdsTorch(player) && isRichAir(player.level()) && !player.isUnderWater()) {
            return TORCH[Math.clamp(player.getData(ModAttachments.TORCH_PHASE), 0, TORCH.length - 1)];
        }
        return 0;
    }

    private HeldLight() {
    }
}
