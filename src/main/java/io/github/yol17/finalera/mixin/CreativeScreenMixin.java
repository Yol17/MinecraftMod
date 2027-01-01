package io.github.yol17.finalera.mixin;

import io.github.yol17.finalera.client.CreativeMenu;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cada vez que el juego llena la pestaña del mod, se deja solo la sección elegida. */
@Mixin(CreativeModeInventoryScreen.class)
public class CreativeScreenMixin {
    @Inject(method = {"selectTab", "refreshCurrentTabContents"}, at = @At("RETURN"))
    private void finalera$section(CallbackInfo info) {
        CreativeMenu.fill((CreativeModeInventoryScreen) (Object) this);
    }
}
