package dev.cmh.finery.gui;

import dev.cmh.finery.layout.SlotLayout.Case;
import dev.cmh.finery.layout.SlotLayout.SlotRef;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.client.AccessoriesClient;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Test only: once in the dev server, opens the accessories screen, moves the cursor and clicks like a player
 * (equip by dragging onto body-part cases and a charm), takes screenshots, logs the equipped slots, reopens the
 * screen, then quits. Results are lines starting with FINERYCHECK in the client log.
 */
public class FineryCheckClient implements ClientModInitializer {
    static final Logger LOG = LoggerFactory.getLogger("finery_check");
    final List<Runnable> steps = new ArrayList<>();
    int wait = 200;  // ticks before the first step: time to join and load the world

    @Override
    public void onInitializeClient() {
        steps.add(() -> log("open " + AccessoriesClient.attemptToOpenScreen()));
        steps.add(() -> { log("screen " + screenName()); log("menu " + FineryCheckServer.describe(screen().getScreenHandler())); shot("finery-1-open"); });
        steps.add(() -> pick(Items.CARVED_PUMPKIN));
        steps.add(() -> hoverCase("head"));
        steps.add(() -> shot("finery-2-drag-onto-head"));
        steps.add(this::click);
        steps.add(() -> pick(Items.GLASS_PANE));
        steps.add(() -> hoverCase("head"));
        steps.add(() -> shot("finery-3-second-item-onto-head"));
        steps.add(this::click);
        steps.add(() -> pick(Items.GOLD_NUGGET));
        steps.add(() -> hoverCase("arm"));
        steps.add(this::click);
        steps.add(() -> pick(Items.EMERALD));
        steps.add(this::hoverFirstCharm);
        steps.add(this::click);
        steps.add(() -> hoverCase("head"));
        steps.add(() -> { shot("finery-4-equipped-head-open"); logEquipped("before reopen"); });
        // Eye: hover the hat (the eye shows on its top-right corner) and click it.
        steps.add(() -> { renderedBefore = hatRendered(); Slot hat = hatSlot(); moveTo(originX(screen()) + hat.x + 14, originY(screen()) + hat.y); });
        steps.add(() -> { shot("finery-6-eye-hover"); click(); });
        steps.add(() -> log("eye hat rendered " + renderedBefore + " -> " + hatRendered()));
        // Appearance mode: the hanger switches to the cosmetic slots; put the jack o'lantern on the cosmetic hat.
        steps.add(() -> { appearanceBefore = screen().appearance; clickAt(originX(screen()) + FineryScreen.HANGER_X + 5, originY(screen()) + FineryScreen.HANGER_Y + 5); });
        steps.add(() -> log("appearance " + appearanceBefore + " -> " + screen().appearance));
        steps.add(() -> pick(Items.JACK_O_LANTERN));
        steps.add(() -> hoverCase("head"));
        steps.add(this::click);
        steps.add(() -> { hoverCase("head"); log("cosmetic hat " + AccessoriesCapability.get(MinecraftClient.getInstance().player).getContainers().get("hat").getCosmeticAccessories().getStack(0).getItem()); });
        steps.add(() -> shot("finery-7-appearance"));
        steps.add(() -> clickAt(originX(screen()) + FineryScreen.HANGER_X + 5, originY(screen()) + FineryScreen.HANGER_Y + 5));
        steps.add(() -> log("appearance back " + screen().appearance));
        // Tab: Finery -> inventory (Accessories' button gone) -> Finery.
        steps.add(() -> clickAt(originX(screen()) + ToggleTab.left() + 13, originY(screen()) - 14));
        steps.add(() -> {
            var s = MinecraftClient.getInstance().currentScreen;
            long buttons = s == null ? -1 : s.children().stream().filter(e -> e instanceof net.minecraft.client.gui.widget.ButtonWidget b && b.getWidth() == 8 && b.getHeight() == 8).count();
            log("tab -> " + screenName() + ", accessories 8x8 buttons: " + buttons);
            shot("finery-8-inventory-tab");
        });
        steps.add(() -> {
            var s = MinecraftClient.getInstance().currentScreen;
            int ox = (s.width - 176) / 2, oy = (s.height - 166) / 2;
            s.mouseClicked(ox + ToggleTab.left() + 13, oy - 14, 0);
        });
        steps.add(() -> log("tab back -> " + screenName()));
        steps.add(() -> MinecraftClient.getInstance().player.closeHandledScreen());
        steps.add(() -> log("reopen " + AccessoriesClient.attemptToOpenScreen()));
        steps.add(() -> { log("screen " + screenName()); hoverCase("head"); });
        steps.add(() -> { shot("finery-5-reopened"); logEquipped("after reopen"); });
        steps.add(() -> { log("done"); MinecraftClient.getInstance().player.closeHandledScreen(); });
        steps.add(() -> { MinecraftClient.getInstance().world.disconnect(); MinecraftClient.getInstance().scheduleStop(); });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || steps.isEmpty()) return;
            if (--wait > 0) return;
            wait = 25;
            try {
                steps.remove(0).run();
            } catch (RuntimeException e) {
                log("ERROR " + e);
                steps.clear();
                client.scheduleStop();
            }
        });
    }

    static void log(String message) {
        LOG.info("FINERYCHECK {}", message);
    }

    static String screenName() {
        var screen = MinecraftClient.getInstance().currentScreen;
        return screen == null ? "none" : screen.getClass().getSimpleName();
    }

    static FineryScreen screen() {
        if (MinecraftClient.getInstance().currentScreen instanceof FineryScreen s) return s;
        throw new IllegalStateException("Finery screen not open: " + screenName());
    }

    /** Screen coordinates of the frame's top-left corner, as HandledScreen centres it. */
    static int originX(FineryScreen s) { return (s.width - FineryScreen.WIDTH) / 2; }
    static int originY(FineryScreen s) { return (s.height - FineryScreen.HEIGHT) / 2; }

    double mouseX, mouseY;
    boolean renderedBefore, appearanceBefore;

    void clickAt(double x, double y) {
        moveTo(x, y);
        click();
    }

    static Slot hatSlot() {
        return screen().baseSlots.get(new SlotRef("hat", 0));
    }

    static boolean hatRendered() {
        return AccessoriesCapability.get(MinecraftClient.getInstance().player).getContainers().get("hat").shouldRender(0);
    }

    void moveTo(double x, double y) {
        var client = MinecraftClient.getInstance();
        double scale = client.getWindow().getScaleFactor();
        GLFW.glfwSetCursorPos(client.getWindow().getHandle(), x * scale, y * scale);
        ((dev.cmh.finery.gui.mixin.MouseAccessor) client.mouse).finery$setX(x * scale);
        ((dev.cmh.finery.gui.mixin.MouseAccessor) client.mouse).finery$setY(y * scale);
        mouseX = x;
        mouseY = y;
        screen().mouseMoved(x, y);
    }

    void click() {
        FineryScreen s = screen();
        s.mouseClicked(mouseX, mouseY, 0);
        s.mouseReleased(mouseX, mouseY, 0);
        log("click at " + (int) mouseX + "," + (int) mouseY + " cursor now " + s.getScreenHandler().getCursorStack().getItem());
    }

    void pick(Item item) {
        FineryScreen s = screen();
        for (int i = 4; i < 40; i++) {
            Slot slot = s.getScreenHandler().slots.get(i);
            if (slot.getStack().isOf(item)) {
                moveTo(originX(s) + slot.x + 8, originY(s) + slot.y + 8);
                click();
                return;
            }
        }
        throw new IllegalStateException("no " + item + " in the inventory");
    }

    void hoverCase(String group) {
        FineryScreen s = screen();
        List<Case> left = s.layout.left(), right = s.layout.right();
        for (int i = 0; i < left.size(); i++) {
            if (left.get(i).group().equals(group)) { moveTo(originX(s) + FineryScreen.LEFT_X + 8, originY(s) + FineryScreen.CASE_Y + i * FineryScreen.CASE_STEP + 8); return; }
        }
        for (int i = 0; i < right.size(); i++) {
            if (right.get(i).group().equals(group)) { moveTo(originX(s) + FineryScreen.RIGHT_X + 8, originY(s) + FineryScreen.CASE_Y + i * FineryScreen.CASE_STEP + 8); return; }
        }
        throw new IllegalStateException("no case " + group + " in " + s.layout);
    }

    void hoverFirstCharm() {
        FineryScreen s = screen();
        SlotRef first = s.layout.charms().get(0);
        Slot slot = s.shownSlots().get(first);
        moveTo(originX(s) + slot.x + 8, originY(s) + slot.y + 8);
    }

    static void shot(String name) {
        var client = MinecraftClient.getInstance();
        ScreenshotRecorder.saveScreenshot(client.runDirectory, name + ".png", client.getFramebuffer(), text -> log("shot " + name));
    }

    static void logEquipped(String when) {
        var capability = AccessoriesCapability.get(MinecraftClient.getInstance().player);
        capability.getContainers().forEach((name, container) -> {
            for (int i = 0; i < container.getSize(); i++) {
                var stack = container.getAccessories().getStack(i);
                if (!stack.isEmpty()) log("equipped " + when + " " + name + "/" + i + " = " + stack.getItem());
            }
        });
    }
}
