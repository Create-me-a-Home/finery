package dev.cmh.finery.mixin.client;

import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * The server may send Finery's slots of the player's inventory before the client has built them: those updates are
 * dropped here, and the server sends the whole inventory again once the client has built its slots.
 */
@Mixin(ScreenHandler.class)
public abstract class ClientSlotGuardMixin {
    @Inject(method = "setStackInSlot", at = @At("HEAD"), cancellable = true)
    private void finery$dropUnknownSlot(int slot, int revision, ItemStack stack, CallbackInfo ci) {
        if ((Object) this instanceof PlayerScreenHandler handler && slot >= handler.slots.size()) ci.cancel();
    }

    @Inject(method = "updateSlotStacks", at = @At("HEAD"), cancellable = true)
    private void finery$dropUnknownSlots(int revision, List<ItemStack> stacks, ItemStack cursor, CallbackInfo ci) {
        if ((Object) this instanceof PlayerScreenHandler handler && stacks.size() > handler.slots.size()) {
            handler.updateSlotStacks(revision, stacks.subList(0, handler.slots.size()), cursor);
            ci.cancel();
        }
    }
}
