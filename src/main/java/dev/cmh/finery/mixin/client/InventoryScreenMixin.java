package dev.cmh.finery.mixin.client;

import dev.cmh.finery.client.ClientSlots;
import dev.cmh.finery.client.OwoLayers;
import dev.cmh.finery.gui.AccessoryPanel;
import dev.cmh.finery.gui.PanelHost;
import io.wispforest.accessories.Accessories;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.ingame.AbstractInventoryScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TexturedButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/** The Armor <-> Accessories toggle and Finery's accessories mode, on the player's inventory screen. */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractInventoryScreen<PlayerScreenHandler> implements PanelHost {
    @Unique private static final int VANILLA_TITLE_X = 97;
    @Unique private AccessoryPanel finery$panel;
    @Unique private ButtonWidget finery$toggle;
    @Unique private ButtonWidget finery$recipeButton;
    /** In creative, this screen was opened for the accessories mode (it goes back to the creative inventory after). */
    @Unique private boolean finery$creativeAccessories;
    /** Other mods' buttons hidden in the accessories mode, shown again in the armour mode. */
    @Unique private final List<ClickableWidget> finery$hidden = new ArrayList<>();
    /** owo-lib layer components moved off the accessories mode (null when owo-lib is not installed). */
    @Unique private OwoLayers finery$owo;

    public InventoryScreenMixin(PlayerScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Override public int finery$x() { return this.x; }
    @Override public int finery$y() { return this.y; }
    @Override public Slot finery$focusedSlot() { return this.focusedSlot; }
    @Override public AccessoryPanel finery$panel() { return finery$panel; }
    @Override public void finery$click(Slot slot, int button) { this.onMouseClick(slot, slot.id, button, SlotActionType.PICKUP); }

    /**
     * In creative, vanilla swaps this screen for the creative inventory. The accessories mode stays here (slots move,
     * clicks go through the inventory menu as in survival); back to the armour, the creative inventory returns.
     */
    @Redirect(method = "init", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerInteractionManager;hasCreativeInventory()Z"))
    private boolean finery$openForAccessories(ClientPlayerInteractionManager manager) {
        // Only an opening asked for the accessories mode (toggle, Accessories' key) stays; the inventory key does not.
        finery$creativeAccessories = AccessoryPanel.takeCreativeRequest() && ClientSlots.active();
        return manager.hasCreativeInventory() && !finery$creativeAccessories;
    }

    @Redirect(method = "handledScreenTick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerInteractionManager;hasCreativeInventory()Z"))
    private boolean finery$stayForAccessories(ClientPlayerInteractionManager manager) {
        return manager.hasCreativeInventory() && !(finery$creativeAccessories && AccessoryPanel.accessoriesMode);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void finery$init(CallbackInfo ci) {
        finery$panel = null;
        if (!ClientSlots.active()) return;  // the server has no Finery: the inventory stays as it is
        // Accessories adds an 8x8 button at its configured offset (its InventoryScreenMixin); the toggle replaces it.
        int bx = this.x + Accessories.getConfig().clientData.inventoryButtonXOffset;
        int by = this.y + Accessories.getConfig().clientData.inventoryButtonYOffset;
        List<Element> accessoriesButtons = this.children().stream()
                .filter(e -> e instanceof ButtonWidget b && b.getWidth() == 8 && b.getHeight() == 8 && b.getX() == bx && b.getY() == by)
                .map(e -> (Element) e).toList();
        accessoriesButtons.forEach(this::remove);
        finery$recipeButton = (ButtonWidget) this.children().stream()
                .filter(e -> e instanceof TexturedButtonWidget b && b.getWidth() == 20 && b.getHeight() == 18)
                .findFirst().orElse(null);
        finery$panel = new AccessoryPanel(this, this.handler);
        finery$hidden.clear();
        finery$owo = FabricLoader.getInstance().isModLoaded("owo") ? new OwoLayers() : null;
        finery$toggle = this.addDrawableChild(ButtonWidget.builder(Text.empty(), b -> {
                    finery$panel.toggle(((InventoryScreen) (Object) this).getRecipeBookWidget().isOpen(), finery$recipeButton);
                    finery$updateToggle();
                    ClientSlots.sendMode(finery$panel.on());
                })
                .dimensions(this.x + AccessoryPanel.TOGGLE_X, this.y + AccessoryPanel.TOGGLE_Y, AccessoryPanel.TOGGLE_W, AccessoryPanel.TOGGLE_H)
                .build());
        if (finery$panel.on() && ((InventoryScreen) (Object) this).getRecipeBookWidget().isOpen() && finery$recipeButton != null) {
            finery$recipeButton.onPress();  // the accessories mode has no recipe book
        }
        finery$updateToggle();
        ClientSlots.sendMode(finery$panel.on());
    }

    @Unique
    private void finery$updateToggle() {
        finery$toggle.setTooltip(Tooltip.of(Text.translatable(finery$panel.on() ? "finery.toggle.armor" : "finery.toggle.accessories")));
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void finery$beforeRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (finery$panel == null) return;
        finery$toggle.setPosition(this.x + AccessoryPanel.TOGGLE_X, this.y + AccessoryPanel.TOGGLE_Y);  // the recipe book moves the frame
        if (finery$recipeButton != null) finery$recipeButton.visible = !finery$panel.on();
        this.titleX = finery$panel.on() ? -10000 : VANILLA_TITLE_X;
        finery$hideOthers(finery$panel.on());
        finery$panel.beforeRender(mouseX, mouseY);
    }

    /**
     * In the accessories mode, other mods' buttons and owo-lib layer components in the top of the frame (cases,
     * character and summary) are hidden; they come back in the armour mode.
     */
    @Unique
    private void finery$hideOthers(boolean accessories) {
        int top = AccessoryPanel.TOP_HEIGHT;
        if (accessories) {
            for (Element child : this.children()) {
                if (child instanceof ClickableWidget w && w != finery$toggle && w != finery$recipeButton && w.visible
                        && w.getX() < this.x + this.backgroundWidth && w.getX() + w.getWidth() > this.x
                        && w.getY() < this.y + top && w.getY() + w.getHeight() > this.y) {
                    w.visible = false;
                    finery$hidden.add(w);
                }
            }
            if (finery$owo != null) finery$owo.hide(this, this.x, this.y, this.backgroundWidth, top);
        } else {
            finery$hidden.forEach(w -> w.visible = true);
            finery$hidden.clear();
            if (finery$owo != null) finery$owo.restore();
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void finery$afterRender(DrawContext context, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (finery$panel != null) finery$panel.drawTooltip(context, mouseX, mouseY);
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void finery$drawBackground(DrawContext context, float delta, int mouseX, int mouseY, CallbackInfo ci) {
        if (finery$panel != null) finery$panel.drawBackground(context);
    }

    @Inject(method = "drawForeground", at = @At("TAIL"))
    private void finery$drawForeground(DrawContext context, int mouseX, int mouseY, CallbackInfo ci) {
        if (finery$panel != null) finery$panel.drawForeground(context);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void finery$mouseClicked(double mouseX, double mouseY, int button, CallbackInfoReturnable<Boolean> cir) {
        if (finery$panel != null && !finery$toggle.isMouseOver(mouseX, mouseY) && finery$panel.mouseClicked(mouseX, mouseY, button)) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "isClickOutsideBounds", at = @At("HEAD"), cancellable = true)
    private void finery$clickOnStrip(double mouseX, double mouseY, int left, int top, int button, CallbackInfoReturnable<Boolean> cir) {
        if (finery$panel != null && finery$panel.overOpenStripScreen(mouseX, mouseY)) cir.setReturnValue(false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double amount) {
        if (finery$panel != null && finery$panel.mouseScrolled(mouseX, mouseY, amount)) return true;
        return super.mouseScrolled(mouseX, mouseY, amount);
    }
}
