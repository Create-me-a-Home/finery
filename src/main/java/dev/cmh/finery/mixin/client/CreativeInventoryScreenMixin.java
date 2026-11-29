package dev.cmh.finery.mixin.client;

import dev.cmh.finery.mixin.SlotPositionAccessor;
import dev.cmh.finery.slots.AccessorySlots;
import net.minecraft.client.gui.screen.ingame.AbstractInventoryScreen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemGroup;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The creative inventory tab copies every slot of the player's inventory menu and lays the extra ones on the hotbar
 * row; Finery's slots go off screen there (the creative inventory keeps Accessories' own button and screen).
 */
@Mixin(CreativeInventoryScreen.class)
public abstract class CreativeInventoryScreenMixin extends AbstractInventoryScreen<CreativeInventoryScreen.CreativeScreenHandler> {
    public CreativeInventoryScreenMixin(CreativeInventoryScreen.CreativeScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Inject(method = "setSelectedTab", at = @At("TAIL"))
    private void finery$hideAccessorySlots(ItemGroup group, CallbackInfo ci) {
        if (group.getType() != ItemGroup.Type.INVENTORY) return;
        for (Slot slot : this.handler.slots) {
            // A creative slot's index is its index in the player's inventory menu.
            if (slot.getIndex() >= AccessorySlots.FIRST_ACCESSORY_SLOT) {
                ((SlotPositionAccessor) slot).finery$setX(-10000);
                ((SlotPositionAccessor) slot).finery$setY(-10000);
            }
        }
    }
}
