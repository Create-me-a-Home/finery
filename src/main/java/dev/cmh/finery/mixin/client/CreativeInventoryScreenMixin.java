package dev.cmh.finery.mixin.client;

import dev.cmh.finery.client.ClientSlots;
import dev.cmh.finery.gui.AccessoryPanel;
import dev.cmh.finery.item.FineryItems;
import dev.cmh.finery.mixin.SlotPositionAccessor;
import dev.cmh.finery.slots.AccessorySlots;
import io.wispforest.accessories.Accessories;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.ingame.AbstractInventoryScreen;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import java.util.List;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The creative inventory tab copies every slot of the player's inventory menu and lays the extra ones on the hotbar
 * row: Finery's slots go off screen there. The inventory tab gets the Armor <-> Accessories toggle, which opens the
 * inventory in the accessories mode, in place of Accessories' small button.
 */
@Mixin(CreativeInventoryScreen.class)
public abstract class CreativeInventoryScreenMixin extends AbstractInventoryScreen<CreativeInventoryScreen.CreativeScreenHandler> {
    /** The toggle, in the inventory tab: right of the armour slots (54 and 108) and the character. */
    @Unique private static final int TOGGLE_X = 130, TOGGLE_Y = 20;
    @Unique private ButtonWidget finery$toggle;
    @Shadow private static ItemGroup selectedTab;

    public CreativeInventoryScreenMixin(CreativeInventoryScreen.CreativeScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void finery$addToggle(CallbackInfo ci) {
        finery$toggle = null;
        if (!ClientSlots.active()) return;
        // Accessories adds an 8x8 button at its configured creative offset; the toggle replaces it.
        int bx = this.x + Accessories.getConfig().clientData.creativeInventoryButtonXOffset;
        int by = this.y + Accessories.getConfig().clientData.creativeInventoryButtonYOffset;
        List<Element> accessoriesButtons = this.children().stream()
                .filter(e -> e instanceof ButtonWidget b && b.getWidth() == 8 && b.getHeight() == 8 && b.getX() == bx && b.getY() == by)
                .map(e -> (Element) e).toList();
        accessoriesButtons.forEach(this::remove);
        finery$toggle = this.addDrawableChild(AccessoryPanel.toggleButton(this.x + TOGGLE_X, this.y + TOGGLE_Y, b -> AccessoryPanel.openAccessories(this.client)));
        finery$toggle.setTooltip(Tooltip.of(Text.translatable("finery.toggle.accessories")));
        finery$toggle.visible = selectedTab.getType() == ItemGroup.Type.INVENTORY;  // then kept up by setSelectedTab
    }

    @Inject(method = "setSelectedTab", at = @At("TAIL"))
    private void finery$hideAccessorySlots(ItemGroup group, CallbackInfo ci) {
        boolean inventory = group.getType() == ItemGroup.Type.INVENTORY;
        if (finery$toggle != null) finery$toggle.visible = inventory;
        if (!inventory) return;
        for (Slot slot : this.handler.slots) {
            // A creative slot's index is its index in the player's inventory menu.
            if (slot.getIndex() >= AccessorySlots.FIRST_ACCESSORY_SLOT) {
                ((SlotPositionAccessor) slot).finery$setX(-10000);
                ((SlotPositionAccessor) slot).finery$setY(-10000);
            }
        }
    }

    @Inject(method = "drawForeground", at = @At("TAIL"))
    private void finery$drawToggleIcon(DrawContext context, int mouseX, int mouseY, CallbackInfo ci) {
        if (finery$toggle != null && finery$toggle.visible) {
            context.drawItem(new ItemStack(FineryItems.WHISPERING_AMULET), TOGGLE_X + 2, TOGGLE_Y + 1);
        }
    }
}
