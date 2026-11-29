package dev.cmh.finery.gui;

import dev.cmh.finery.client.ClientSlots;
import dev.cmh.finery.gui.mixin.CreativeTabInvoker;
import dev.cmh.finery.gui.mixin.MouseAccessor;
import dev.cmh.finery.slots.AccessorySlots;
import dev.cmh.finery.slots.FineryPlayerHandler;
import io.wispforest.accessories.api.AccessoriesCapability;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroup;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Test only: once in the dev server, drives the inventory's accessories mode like a player (cursor moves and clicks),
 * checks each result, takes screenshots, then quits. Results are lines starting with FINERYCHECK in the client log;
 * a failed check logs FINERYCHECK ERROR and stops.
 */
public class FineryCheckClient implements ClientModInitializer {
    static final Logger LOG = LoggerFactory.getLogger("finery_check");
    final List<Runnable> steps = new ArrayList<>();
    int wait = 200;  // ticks before the first step: time to join, load the world and get the test items
    double mouseX, mouseY;
    int accessorySlots;
    boolean renderedBefore;

    @Override
    public void onInitializeClient() {
        waitFor("finery slots", ClientSlots::active);
        steps.add(() -> { accessorySlots = accessories().size(); log("slots " + handler().slots.size() + " (accessories " + accessorySlots + ")"); });
        // Toggle into the accessories mode.
        steps.add(() -> { AccessoryPanel.accessoriesMode = false; client().setScreen(new InventoryScreen(client().player)); });
        steps.add(() -> clickAt(x() + AccessoryPanel.TOGGLE_X + 10, y() + AccessoryPanel.TOGGLE_Y + 9));
        steps.add(() -> { check(AccessoryPanel.accessoriesMode, "toggle did not switch to accessories"); shot("finery-1-accessories"); });
        // Shift-click in the accessories mode fills accessories first: the carved pumpkin goes to the hat, not the
        // free helmet slot.
        steps.add(() -> quickMove(inventorySlot(Items.CARVED_PUMPKIN)));
        steps.add(() -> { checkWorn("hat", 0, Items.CARVED_PUMPKIN); check(!handler().slots.get(5).hasStack(), "the pumpkin went to the helmet"); });
        // Drop on the bubble corner of the empty face case: carrying an item, the click equips it.
        steps.add(() -> pick(Items.GLASS_PANE));
        steps.add(() -> moveTo(cellX(1) + 14, cellY(0) + 1));
        steps.add(this::click);
        steps.add(() -> { check(handler().getCursorStack().isEmpty(), "drop on the bubble corner kept the item"); checkWorn("face", 0, Items.GLASS_PANE); });
        // The summary adds up the armour too.
        steps.add(() -> {
            var rows = ((PanelHost) screen()).finery$panel().effects;
            rows.forEach(row -> log("summary " + row.text().getString()));
            check(rows.stream().anyMatch(row -> row.text().getString().contains("+6") && row.text().getString().toLowerCase().contains("armor")), "no +6 armor line in the summary");
        });
        // Single place: the cape (wool) is shown; the backpack (barrel) equipped in the same case arrives hidden.
        steps.add(() -> quickMove(inventorySlot(Items.WHITE_WOOL)));
        steps.add(() -> quickMove(inventorySlot(Items.BARREL)));
        steps.add(() -> {
            checkWorn("cape", 0, Items.WHITE_WOOL);
            checkWorn("back", 0, Items.BARREL);
            log("cape shown " + rendered("cape", 0) + ", back shown " + rendered("back", 0));
            check(rendered("cape", 0) && !rendered("back", 0), "the backpack did not arrive hidden behind the cape");
        });
        // Clicking the backpack's orange bubble shows it and hides the cape.
        steps.add(() -> moveTo(cellX(0) + 8, cellY(1) + 8));
        steps.add(() -> { Slot back = accessory("back", 0); moveTo(x() + back.x + 14, y() + back.y + 1); });
        steps.add(() -> { shot("finery-2b-radio"); click(); });
        steps.add(() -> {
            log("after radio: cape shown " + rendered("cape", 0) + ", back shown " + rendered("back", 0));
            check(!rendered("cape", 0) && rendered("back", 0), "the radio did not swap cape and backpack");
        });
        // Rings: the ring case (column 2, row 1) has two slots. A right click puts one nugget in the case's slot;
        // with one ring slot left free, a drop on the case goes straight into the strip's slot.
        steps.add(() -> pick(Items.GOLD_NUGGET));
        steps.add(() -> moveTo(cellX(2) + 8, cellY(1) + 8));
        steps.add(() -> click(1));
        steps.add(() -> checkWorn("ring", 0, Items.GOLD_NUGGET));
        steps.add(() -> moveTo(cellX(2) + 8, cellY(1) + 8));
        steps.add(() -> { shot("finery-2-strip"); click(1); });
        steps.add(() -> { checkWorn("ring", 1, Items.GOLD_NUGGET); clickSlot(firstEmptyInventorySlot(), SlotActionType.PICKUP); });  // the third nugget back
        // Shift-click into an accessory slot, then back.
        steps.add(() -> quickMove(inventorySlot(Items.EMERALD)));
        steps.add(() -> checkWorn("charm", 0, Items.EMERALD));
        steps.add(() -> quickMove(accessory("charm", 0)));
        steps.add(() -> { check(worn("charm", 0).isEmpty(), "charm not taken back"); check(inventorySlot(Items.EMERALD) != null, "emerald not back in the inventory"); });
        // An item that is a trinket only through a Trinkets tag (chest/necklace) goes to the necklace slot, and the
        // Trinkets API sees it: Trinkets mods work through the layer Finery includes.
        steps.add(() -> quickMove(inventorySlot(Items.FEATHER)));
        steps.add(() -> {
            checkWorn("necklace", 0, Items.FEATHER);
            boolean seen = dev.emi.trinkets.api.TrinketsApi.getTrinketComponent(client().player).map(c -> c.isEquipped(Items.FEATHER)).orElse(false);
            log("trinkets api sees the feather: " + seen);
            check(seen, "the Trinkets API does not see the equipped feather");
        });
        // Finery's amulet is a charm.
        steps.add(() -> quickMove(inventorySlot(dev.cmh.finery.item.FineryItems.WHISPERING_AMULET)));
        steps.add(() -> checkWorn("charm", 0, dev.cmh.finery.item.FineryItems.WHISPERING_AMULET));
        // Double-click collecting nuggets never takes the equipped ring.
        steps.add(() -> clickSlot(inventorySlot(Items.GOLD_NUGGET), SlotActionType.PICKUP));
        steps.add(() -> clickSlot(firstEmptyInventorySlot(), SlotActionType.PICKUP_ALL));
        steps.add(() -> {
            check(worn("ring", 0).isOf(Items.GOLD_NUGGET) && worn("ring", 1).isOf(Items.GOLD_NUGGET), "double-click took an equipped ring");
            clickSlot(firstEmptyInventorySlot(), SlotActionType.PICKUP);
        });
        // Bubble: hover the hat (the bubble shows on its top-right corner) and click it, with an empty cursor.
        steps.add(() -> { renderedBefore = rendered("hat", 0); moveTo(cellX(0) + 14, cellY(0) + 1); });
        steps.add(this::click);
        steps.add(() -> { boolean now = rendered("hat", 0); log("bubble hat rendered " + renderedBefore + " -> " + now); check(now != renderedBefore, "bubble did not toggle"); });
        // Back to the armour.
        steps.add(() -> clickAt(x() + AccessoryPanel.TOGGLE_X + 10, y() + AccessoryPanel.TOGGLE_Y + 9));
        steps.add(() -> {
            check(!AccessoryPanel.accessoriesMode, "toggle did not switch back");
            check(handler().slots.get(5).x == 8 && handler().slots.get(PlayerScreenHandler.OFFHAND_ID).x == 77, "armour slots not back");
            check(accessories().stream().allMatch(s -> s.x == AccessoryPanel.OFFSCREEN), "accessory slots still on screen");
            shot("finery-3-armor");
        });
        steps.add(() -> client().player.closeHandledScreen());
        // Death and respawn, then another dimension: the client gets its slots again, same as the server's.
        steps.add(() -> chat("finery:kill"));
        steps.add(() -> client().player.requestRespawn());
        waitTicks(60);
        waitFor("slots after respawn", ClientSlots::active);
        steps.add(() -> checkSameSlots("after respawn"));
        steps.add(() -> chat("finery:nether"));
        waitTicks(100);
        waitFor("slots after nether", ClientSlots::active);
        steps.add(() -> checkSameSlots("after nether"));
        // Creative inventory: Finery's slots are off screen.
        steps.add(() -> chat("finery:creative"));
        steps.add(() -> client().setScreen(new CreativeInventoryScreen(client().player, client().player.networkHandler.getEnabledFeatures(), false)));
        steps.add(() -> ((CreativeTabInvoker) client().currentScreen).finery$setSelectedTab(
                Registries.ITEM_GROUP.stream().filter(g -> g.getType() == ItemGroup.Type.INVENTORY).findFirst().orElseThrow()));
        steps.add(() -> {
            var slots = ((CreativeInventoryScreen) client().currentScreen).getScreenHandler().slots;
            long extra = slots.stream().filter(s -> s.getIndex() >= AccessorySlots.FIRST_ACCESSORY_SLOT).count();
            long shown = slots.stream().filter(s -> s.getIndex() >= AccessorySlots.FIRST_ACCESSORY_SLOT && s.x > -1000).count();
            log("creative extra slots " + extra + ", on screen " + shown);
            check(extra > 0 && shown == 0, "creative inventory shows accessory slots");
            shot("finery-4-creative");
        });
        // Creative: the inventory tab's toggle opens the accessories mode; back to the armour, the creative inventory.
        steps.add(() -> {
            var s = client().currentScreen;
            var toggle = s.children().stream().filter(e -> e instanceof net.minecraft.client.gui.widget.ButtonWidget b && b.visible
                    && b.getWidth() == AccessoryPanel.TOGGLE_W && b.getHeight() == AccessoryPanel.TOGGLE_H).map(e -> (net.minecraft.client.gui.widget.ButtonWidget) e).findFirst();
            check(toggle.isPresent(), "no toggle in the creative inventory tab");
            long small = s.children().stream().filter(e -> e instanceof net.minecraft.client.gui.widget.ButtonWidget b && b.getWidth() == 8 && b.getHeight() == 8).count();
            log("creative accessories 8x8 buttons: " + small);
            check(small == 0, "Accessories' small button is still in the creative inventory");
            toggle.get().onPress();
        });
        steps.add(() -> {
            check(client().currentScreen instanceof InventoryScreen && AccessoryPanel.accessoriesMode, "creative toggle did not open the accessories mode: " + client().currentScreen);
            shot("finery-4b-creative-accessories");
            clickAt(x() + AccessoryPanel.TOGGLE_X + 10, y() + AccessoryPanel.TOGGLE_Y + 9);
        });
        steps.add(() -> {
            check(client().currentScreen instanceof CreativeInventoryScreen, "armour toggle in creative did not go back to the creative inventory: " + client().currentScreen);
            log("creative toggle there and back");
        });
        steps.add(() -> { client().setScreen(null); chat("finery:survival"); });
        steps.add(() -> log("done"));
        steps.add(() -> { client().world.disconnect(); client().scheduleStop(); });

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

    // --- steps ------------------------------------------------------------------------------------------------

    void waitTicks(int ticks) {
        for (int i = 0; i < ticks; i += 25) steps.add(() -> {});
    }

    /** A step that repeats (up to 40 times) until the condition holds. */
    void waitFor(String what, BooleanSupplier condition) {
        int[] tries = {0};
        Runnable[] step = new Runnable[1];
        step[0] = () -> {
            if (condition.getAsBoolean()) return;
            if (++tries[0] > 40) throw new IllegalStateException("timed out waiting for " + what);
            steps.add(0, step[0]);
        };
        steps.add(step[0]);
    }

    static void check(boolean ok, String failure) {
        if (!ok) throw new IllegalStateException(failure);
    }

    static void log(String message) {
        LOG.info("FINERYCHECK {}", message);
    }

    static MinecraftClient client() {
        return MinecraftClient.getInstance();
    }

    static PlayerScreenHandler handler() {
        return client().player.playerScreenHandler;
    }

    static List<io.wispforest.accessories.client.gui.AccessoriesInternalSlot> accessories() {
        return ((FineryPlayerHandler) handler()).finery$accessorySlots();
    }

    static InventoryScreen screen() {
        if (client().currentScreen instanceof InventoryScreen s) return s;
        throw new IllegalStateException("inventory not open: " + client().currentScreen);
    }

    static int x() { return ((PanelHost) screen()).finery$x(); }
    static int y() { return ((PanelHost) screen()).finery$y(); }
    static int cellX(int column) { return x() + AccessoryPanel.COLUMN_X[column]; }
    static int cellY(int row) { return y() + AccessoryPanel.ROW_Y[row]; }

    static Slot accessory(String type, int index) {
        return accessories().stream().filter(s -> s.accessoriesContainer.getSlotName().equals(type) && s.getIndex() == index)
                .findFirst().orElseThrow(() -> new IllegalStateException("no slot " + type + "/" + index));
    }

    static ItemStack worn(String type, int index) {
        return AccessoriesCapability.get(client().player).getContainers().get(type).getAccessories().getStack(index);
    }

    static boolean rendered(String type, int index) {
        return AccessoriesCapability.get(client().player).getContainers().get(type).shouldRender(index);
    }

    static void checkWorn(String type, int index, Item item) {
        check(worn(type, index).isOf(item), type + "/" + index + " holds " + worn(type, index) + ", not " + item);
        log("worn " + type + "/" + index + " = " + item);
    }

    void checkSameSlots(String when) {
        int size = handler().slots.size();
        log("slots " + when + " " + size);
        check(accessories().size() == accessorySlots, "accessory slots " + when + ": " + accessories().size() + ", expected " + accessorySlots);
    }

    static Slot inventorySlot(Item item) {
        for (int i = PlayerScreenHandler.INVENTORY_START; i < PlayerScreenHandler.HOTBAR_END; i++) {
            if (handler().slots.get(i).getStack().isOf(item)) return handler().slots.get(i);
        }
        return null;
    }

    static Slot firstEmptyInventorySlot() {
        for (int i = PlayerScreenHandler.INVENTORY_START; i < PlayerScreenHandler.HOTBAR_END; i++) {
            if (!handler().slots.get(i).hasStack()) return handler().slots.get(i);
        }
        throw new IllegalStateException("inventory full");
    }

    static void clickSlot(Slot slot, SlotActionType action) {
        check(slot != null, "no slot to click");
        client().interactionManager.clickSlot(handler().syncId, slot.id, 0, action, client().player);
        log(action + " on slot " + slot.id + ", cursor now " + handler().getCursorStack().getItem());
    }

    static void quickMove(Slot slot) {
        clickSlot(slot, SlotActionType.QUICK_MOVE);
    }

    static void chat(String message) {
        client().player.networkHandler.sendChatMessage(message);
    }

    void pick(Item item) {
        Slot slot = inventorySlot(item);
        check(slot != null, "no " + item + " in the inventory");
        moveTo(x() + slot.x + 8, y() + slot.y + 8);
        click();
    }

    void moveTo(double x, double y) {
        var window = client().getWindow();
        double scale = window.getScaleFactor();
        GLFW.glfwSetCursorPos(window.getHandle(), x * scale, y * scale);
        ((MouseAccessor) client().mouse).finery$setX(x * scale);
        ((MouseAccessor) client().mouse).finery$setY(y * scale);
        mouseX = x;
        mouseY = y;
        screen().mouseMoved(x, y);
    }

    void clickAt(double x, double y) {
        moveTo(x, y);
        click();
    }

    void click() {
        click(0);
    }

    void click(int button) {
        screen().mouseClicked(mouseX, mouseY, button);
        screen().mouseReleased(mouseX, mouseY, button);
        log("click at " + (int) mouseX + "," + (int) mouseY + " cursor now " + handler().getCursorStack().getItem());
    }

    static void shot(String name) {
        ScreenshotRecorder.saveScreenshot(client().runDirectory, name + ".png", client().getFramebuffer(), text -> log("shot " + name));
    }
}
