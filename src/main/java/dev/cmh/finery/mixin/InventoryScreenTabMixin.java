package dev.cmh.finery.mixin;

import dev.cmh.finery.gui.ToggleTab;
import dev.cmh.finery.gui.TabPlacement;
import io.wispforest.accessories.Accessories;
import io.wispforest.accessories.client.AccessoriesClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.ingame.AbstractInventoryScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** The Armor <-> Finery tab on the player's inventory, in place of Accessories' small button. */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenTabMixin extends AbstractInventoryScreen<PlayerScreenHandler> {
    public InventoryScreenTabMixin(PlayerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Unique private int finery$childCount = -1;

    @Inject(method = "init", at = @At("TAIL"))
    private void finery$hideAccessoriesButton(CallbackInfo ci) {
        finery$childCount = -1;
        // Accessories adds an 8x8 button at its configured offset (its InventoryScreenMixin); the tab replaces it.
        int bx = this.x + Accessories.getConfig().clientData.inventoryButtonXOffset;
        int by = this.y + Accessories.getConfig().clientData.inventoryButtonYOffset;
        List<Element> found = this.children().stream()
                .filter(e -> e instanceof ButtonWidget b && b.getWidth() == 8 && b.getHeight() == 8 && b.getX() == bx && b.getY() == by)
                .map(e -> (Element) e).toList();
        found.forEach(this::remove);
    }

    @Unique
    private void finery$placeTab() {
        if (finery$childCount == this.children().size()) return;
        finery$childCount = this.children().size();
        var elements = this.children().stream()
                .filter(e -> !(e instanceof ClickableWidget w) || w.visible)
                .toList();
        ToggleTab.setLeft(TabPlacement.chooseByHitTest(this.x, this.y,
                (x, y) -> elements.stream().anyMatch(e -> e.isMouseOver(x, y))));
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void finery$drawTab(DrawContext context, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        finery$placeTab();
        ToggleTab.draw(context, this.x, this.y, true);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void finery$clickTab(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        finery$placeTab();
        if (button == 0 && ToggleTab.contains(this.x, this.y, mouseX, mouseY)) {
            AccessoriesClient.attemptToOpenScreen();
            cir.setReturnValue(true);
        }
    }
}
