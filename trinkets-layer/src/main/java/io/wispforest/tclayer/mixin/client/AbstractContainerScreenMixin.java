package io.wispforest.tclayer.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.datafixers.util.Pair;
import io.wispforest.accessories.api.menu.AccessoriesBasedSlot;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.texture.MissingSprite;
import net.minecraft.client.texture.Sprite;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HandledScreen.class)
public class AbstractContainerScreenMixin {

    @WrapOperation(method = "drawSlot", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/DrawContext;drawSprite(IIIIILnet/minecraft/client/texture/Sprite;)V"))
    private void adjustSlotRender(DrawContext instance, int x, int y, int blitOffset, int width, int height, Sprite sprite, Operation<Void> original, @Local(argsOnly = true) Slot slot, @Local(ordinal = 0) Pair<Identifier, Identifier> pair) {
        if(slot instanceof AccessoriesBasedSlot && sprite.getContents().getId().equals(MissingSprite.getMissingSpriteId())) {
            var location = new Identifier(pair.getSecond().getNamespace(), "textures/" + pair.getSecond().getPath() + ".png");

            instance.drawTexture(location, x, y, blitOffset, 0, 0, width, height, width, height);
        } else {
            original.call(instance, x, y, blitOffset, width, height, sprite);
        }
    }
}
