package dev.cmh.finery.mixin;

import dev.cmh.finery.gui.FineryScreen;
import io.wispforest.accessories.Accessories;
import io.wispforest.accessories.fabric.AccessoriesInternalsClientImpl;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Accessories registers its screen for its menu here; Finery registers its own screen for the same menu instead. */
@Mixin(value = AccessoriesInternalsClientImpl.class, remap = false)
public class AccessoriesScreenRegistrationMixin {
    @Inject(method = "registerToMenuTypes", at = @At("HEAD"), cancellable = true)
    private static void finery$registerFineryScreen(CallbackInfo ci) {
        HandledScreens.register(Accessories.ACCESSORIES_MENU_TYPE, FineryScreen::new);
        ci.cancel();
    }
}
