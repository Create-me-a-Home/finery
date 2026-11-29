package dev.cmh.finery.mixin.client;

import dev.cmh.finery.client.ClientSlots;
import dev.cmh.finery.gui.AccessoryPanel;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Questlog draws its inventory button itself, over the accessories mode's cases. In the accessories mode the button is
 * neither drawn nor clickable; it comes back in the armour mode. Applies only when Questlog is installed, so the
 * methods are named as in the game (intermediary names: render, mouseClicked).
 */
@Pseudo
@Mixin(targets = "org.infernalstudios.questlog.client.gui.components.QuestlogOpenButton", remap = false)
public abstract class QuestlogButtonMixin {
    @Unique
    private static boolean finery$accessoriesShown() {
        return AccessoryPanel.accessoriesMode && ClientSlots.active() && MinecraftClient.getInstance().currentScreen instanceof InventoryScreen;
    }

    @Inject(method = "method_25394", at = @At("HEAD"), cancellable = true, require = 0)
    private void finery$hide(CallbackInfo ci) {
        if (finery$accessoriesShown()) ci.cancel();
    }

    @Inject(method = "method_25402", at = @At("HEAD"), cancellable = true, require = 0)
    private void finery$noClick(CallbackInfoReturnable<Boolean> cir) {
        if (finery$accessoriesShown()) cir.setReturnValue(false);
    }
}
