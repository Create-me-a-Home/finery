package dev.cmh.finery.mixin.client;

import dev.cmh.finery.client.ClientSlots;
import dev.cmh.finery.gui.AccessoryPanel;
import io.wispforest.accessories.client.AccessoriesClient;
import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Accessories' key (and any other request to open its screen for the player) opens the inventory in the accessories
 * mode, in creative too. Accessories' own screen stays for looking at another entity's accessories.
 */
@Mixin(value = AccessoriesClient.class, remap = false)
public abstract class AccessoriesClientMixin {
    @Inject(method = "attemptToOpenScreen(Z)Z", at = @At("HEAD"), cancellable = true)
    private static void finery$openInventory(boolean targetingLookingEntity, CallbackInfoReturnable<Boolean> cir) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (targetingLookingEntity || client.player == null || !ClientSlots.active()) return;
        AccessoryPanel.openAccessories(client);
        cir.setReturnValue(true);
    }
}
