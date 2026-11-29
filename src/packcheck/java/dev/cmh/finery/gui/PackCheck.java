package dev.cmh.finery.gui;

import dev.cmh.finery.client.ClientSlots;
import dev.cmh.finery.layout.CaseTable.Cell;
import dev.cmh.finery.slots.FineryPlayerHandler;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.client.AccessoriesClient;
import io.wispforest.accessories.client.gui.AccessoriesInternalSlot;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.registry.Registries;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Test only, for the real pack. Phase 1 (Create Style): gives test items, checks the toggle, shift-click into real
 * accessory slots (Aether, Create goggles through TCLayer, Sophisticated backpack), crafting items kept across the
 * toggle, the eye and Accessories' key, then leaves the items equipped. Phase 2 (after a reconnect, vanilla
 * textures): checks the items are still equipped, then takes back and clears everything it gave, and restores the
 * game mode. Results are lines starting with PACKCHECK in the client log.
 */
public class PackCheck implements ClientModInitializer {
    static final Logger LOG = LoggerFactory.getLogger("finery_packcheck");
    // The backpack before the cape: the cape then arrives hidden behind it (single-place case). The wrench and the
    // clipboard are accessories only through Extra Trinkets' Trinkets tags: they test the Trinkets layer in Finery.
    static final List<String> ITEMS = List.of("aether:zanite_ring", "aether:diamond_gloves", "create:goggles", "sophisticatedbackpacks:backpack",
            "aether:red_cape", "create:wrench", "create:clipboard");
    final List<Runnable> steps = new ArrayList<>();
    int wait = 300;
    double mouseX, mouseY;
    Path marker;

    @Override
    public void onInitializeClient() {
        marker = MinecraftClient.getInstance().runDirectory.toPath().resolve("finery-packcheck-phase2.txt");
        waitFor("finery slots", ClientSlots::active);
        if (read().endsWith("phase2")) phaseTwo(); else phaseOne();
        steps.add(() -> { log("done"); client().world.disconnect(); client().scheduleStop(); });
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

    void phaseOne() {
        steps.add(() -> {
            // A first run that stopped early has already saved the game mode and given the items.
            if (!Files.exists(marker)) write(client().interactionManager.getCurrentGameMode().getName());
            log("original game mode " + read() + ", accessory slots " + accessories().size());
            command("gamemode survival");
            for (String effect : List.of("resistance", "regeneration", "fire_resistance", "saturation")) command("effect give @s minecraft:" + effect + " 900 255 true");
            // Only what the check gives is written down, and only that is taken back: the player's own items stay.
            java.util.stream.Stream.concat(ITEMS.stream(), java.util.stream.Stream.of("minecraft:stick"))
                    .filter(item -> where(item).equals("nowhere"))
                    .forEach(item -> { command("give @s " + item); write(read() + System.lineSeparator() + "gave " + item); });
        });
        steps.add(() -> { AccessoryPanel.accessoriesMode = false; client().setScreen(new InventoryScreen(client().player)); });
        steps.add(() -> { moveTo(x() + AccessoryPanel.TOGGLE_X + 10, y() + AccessoryPanel.TOGGLE_Y + 9); log("gui scale " + client().getWindow().getScaleFactor()); });
        steps.add(() -> shot("market-1-armor"));
        steps.add(() -> {
            logOverlaps();
            shot("pack-1-armor");
            clickSlot(inventorySlot("minecraft:stick"), SlotActionType.PICKUP);
            clickSlot(handler().slots.get(1), SlotActionType.PICKUP);  // a stick left in the crafting grid
        });
        steps.add(this::clickToggle);
        steps.add(() -> {
            check(AccessoryPanel.accessoriesMode, "toggle did not switch to accessories");
            check(handler().slots.get(1).x == AccessoryPanel.OFFSCREEN, "crafting slot still on screen");
            for (var child : screen().children()) {
                if (child instanceof ClickableWidget w) log("widget " + w.getClass().getName() + " visible " + w.visible);
            }
            logCells();
            shot("pack-2-accessories");
        });
        for (String item : ITEMS) {
            // The player may already wear the same item elsewhere: shift-click the copy in the inventory, if any.
            steps.add(() -> { Slot copy = inventorySlotOrNull(item); if (copy != null) clickSlot(copy, SlotActionType.QUICK_MOVE); });
            steps.add(() -> log(item + " -> " + where(item)));
        }
        steps.add(() -> ((PanelHost) screen()).finery$panel().effects.forEach(row -> log("summary " + row.text().getString())));
        // Marketing captures (cropped later): the cases, an open strip, the single-place radio, the summary's tooltip.
        // The character from several angles: does each worn item stay in place when the head and body turn?
        int[][] poses = {{-90, 20}, {0, 20}, {90, 20}, {0, -60}, {0, 110}};
        for (int i = 0; i < poses.length; i++) {
            int[] pose = poses[i];
            String name = "pose-" + i;
            steps.add(() -> moveTo(x() + 51 + pose[0], y() + 20 + pose[1]));
            steps.add(() -> shot(name));
        }
        steps.add(() -> moveTo(x() - 40, y() + 120));
        steps.add(() -> shot("market-2-accessories"));
        steps.add(() -> hoverCell(2, 1));
        steps.add(() -> shot("market-3-strip"));
        steps.add(() -> hoverCell(0, 1));
        steps.add(() -> shot("market-4-radio"));
        steps.add(() -> moveTo(x() + AccessoryPanel.EFFECTS_X + 12, y() + AccessoryPanel.EFFECTS_Y + 2));
        steps.add(() -> shot("market-5-summary"));
        steps.add(() -> hoverCell(1, 0));
        steps.add(() -> shot("pack-3-equipped"));
        steps.add(() -> hoverCell(2, 1));
        steps.add(() -> shot("pack-3a-ring-strip"));
        steps.add(() -> hoverCell(0, 1));
        steps.add(() -> shot("pack-3d-cape-strip"));
        steps.add(() -> hoverCell(2, 3));
        steps.add(() -> shot("pack-3b-rest-strip"));
        // Bubble on the first item shown in a case, clicked twice (hidden, then shown again).
        steps.add(() -> {
            bubbleSlot = accessories().stream().filter(s -> s.hasStack() && s.x != AccessoryPanel.OFFSCREEN && shownNow(s)).findFirst().orElseThrow();
            log("bubble test on " + bubbleSlot.accessoriesContainer.getSlotName() + "/" + bubbleSlot.getIndex() + " " + id(bubbleSlot));
            moveTo(x() + bubbleSlot.x + 14, y() + bubbleSlot.y + 1);
        });
        steps.add(this::click);
        steps.add(() -> { check(!shownNow(bubbleSlot), "bubble did not hide the item"); shot("pack-3c-bubble"); click(); });
        steps.add(() -> check(shownNow(bubbleSlot), "bubble did not show the item again"));
        steps.add(this::clickToggle);
        steps.add(() -> {
            check(handler().slots.get(1).getStack().isOf(Registries.ITEM.get(new net.minecraft.util.Identifier("minecraft:stick"))), "stick left the crafting grid");
            log("stick still in the crafting grid");
            clickSlot(handler().slots.get(1), SlotActionType.QUICK_MOVE);
        });
        steps.add(() -> client().player.closeHandledScreen());
        steps.add(() -> log("accessories key opened " + AccessoriesClient.attemptToOpenScreen()));
        steps.add(() -> {
            check(client().currentScreen instanceof InventoryScreen && AccessoryPanel.accessoriesMode, "accessories key did not open the accessories mode");
            shot("pack-4-key");
            client().player.closeHandledScreen();
        });
        // Creative: the inventory tab's toggle.
        steps.add(() -> command("gamemode creative"));
        steps.add(() -> {
            client().setScreen(new net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen(client().player, client().player.networkHandler.getEnabledFeatures(), false));
            selectInventoryTab();
        });
        steps.add(() -> { parkMouse(); shot("market-6-creative"); });
        steps.add(() -> {
            client().setScreen(null);
            command("gamemode survival");
            write(read() + System.lineSeparator() + "phase2");
        });
    }

    void phaseTwo() {
        steps.add(() -> command("gamemode survival"));  // the server may force its default game mode on join
        steps.add(() -> { AccessoryPanel.accessoriesMode = true; client().setScreen(new InventoryScreen(client().player)); });
        steps.add(() -> {
            for (String item : ITEMS) log("after reconnect " + item + " -> " + where(item));
            // The player may wear copies of these items elsewhere (armour): only the log tells where each one is.
        });
        steps.add(this::logOthers);
        steps.add(() -> hoverCell(2, 1));
        steps.add(() -> shot("pack-5-vanilla"));
        steps.add(() -> moveTo(x() - 40, y() + 120));
        steps.add(() -> shot("market-v-accessories"));
        steps.add(() -> hoverCell(0, 1));
        steps.add(() -> shot("market-v-radio"));
        steps.add(() -> moveTo(x() + AccessoryPanel.EFFECTS_X + 12, y() + AccessoryPanel.EFFECTS_Y + 2));
        steps.add(() -> shot("market-v-summary"));
        steps.add(() -> { AccessoryPanel.accessoriesMode = false; client().setScreen(new InventoryScreen(client().player)); });
        steps.add(() -> { moveTo(x() + AccessoryPanel.TOGGLE_X + 10, y() + AccessoryPanel.TOGGLE_Y + 9); shot("market-1-armor-vanilla"); });
        steps.add(() -> { AccessoryPanel.accessoriesMode = true; client().setScreen(new InventoryScreen(client().player)); });
        for (String item : ITEMS) {
            // Back to the inventory, only an item the check gave (one the player wore before stays worn).
            steps.add(() -> { Slot slot = accessorySlotHolding(item); if (slot != null && read().contains("gave " + item)) clickSlot(slot, SlotActionType.QUICK_MOVE); });
        }
        steps.add(() -> {
            client().player.closeHandledScreen();
            read().lines().filter(line -> line.startsWith("gave ")).forEach(line -> command("clear @s " + line.substring(5) + " 1"));
            command("effect clear @s");
            String gameMode = read().lines().findFirst().orElse("survival");
            command("gamemode " + gameMode);
            try { Files.deleteIfExists(marker); } catch (IOException e) { throw new IllegalStateException(e); }
            log("cleaned up, game mode " + gameMode);
        });
    }

    // --- helpers ----------------------------------------------------------------------------------------------

    void write(String gameMode) {
        try { Files.writeString(marker, gameMode); } catch (IOException e) { throw new IllegalStateException(e); }
    }

    String read() {
        try { return Files.exists(marker) ? Files.readString(marker).trim() : ""; } catch (IOException e) { throw new IllegalStateException(e); }
    }

    void waitFor(String what, BooleanSupplier condition) {
        int[] tries = {0};
        Runnable[] step = new Runnable[1];
        step[0] = () -> {
            if (condition.getAsBoolean()) return;
            if (++tries[0] > 60) throw new IllegalStateException("timed out waiting for " + what);
            steps.add(0, step[0]);
        };
        steps.add(step[0]);
    }

    static void check(boolean ok, String failure) {
        if (!ok) throw new IllegalStateException(failure);
    }

    static void log(String message) {
        LOG.info("PACKCHECK {}", message);
    }

    static MinecraftClient client() { return MinecraftClient.getInstance(); }

    static PlayerScreenHandler handler() { return client().player.playerScreenHandler; }

    static List<AccessoriesInternalSlot> accessories() { return ((FineryPlayerHandler) handler()).finery$accessorySlots(); }

    static InventoryScreen screen() {
        if (client().currentScreen instanceof InventoryScreen s) return s;
        throw new IllegalStateException("inventory not open: " + client().currentScreen);
    }

    static int x() { return ((PanelHost) screen()).finery$x(); }
    static int y() { return ((PanelHost) screen()).finery$y(); }

    static void command(String command) {
        client().player.networkHandler.sendChatCommand(command);
    }

    static String id(Slot slot) {
        return Registries.ITEM.getId(slot.getStack().getItem()).toString();
    }

    static Slot inventorySlot(String item) {
        for (int i = PlayerScreenHandler.INVENTORY_START; i < PlayerScreenHandler.HOTBAR_END; i++) {
            if (id(handler().slots.get(i)).equals(item)) return handler().slots.get(i);
        }
        throw new IllegalStateException("no " + item + " in the inventory");
    }

    AccessoriesInternalSlot bubbleSlot;

    static boolean shownNow(AccessoriesInternalSlot slot) {
        return slot.accessoriesContainer.shouldRender(slot.getIndex());
    }

    static Slot inventorySlotOrNull(String item) {
        for (int i = PlayerScreenHandler.INVENTORY_START; i < PlayerScreenHandler.HOTBAR_END; i++) {
            if (id(handler().slots.get(i)).equals(item)) return handler().slots.get(i);
        }
        return null;
    }

    static AccessoriesInternalSlot accessorySlotHolding(String item) {
        return accessories().stream().filter(s -> id(s).equals(item)).findFirst().orElse(null);
    }

    static String where(String item) {
        AccessoriesInternalSlot slot = accessorySlotHolding(item);
        if (slot != null) return "accessory " + slot.accessoriesContainer.getSlotName() + "/" + slot.getIndex();
        for (int i = 0; i < PlayerScreenHandler.HOTBAR_END + 1; i++) {
            if (id(handler().slots.get(i)).equals(item)) return "menu slot " + i;
        }
        return "nowhere";
    }

    static boolean rendered(String item) {
        AccessoriesInternalSlot slot = accessorySlotHolding(item);
        return AccessoriesCapability.get(client().player).getContainers().get(slot.accessoriesContainer.getSlotName()).shouldRender(slot.getIndex());
    }

    static void clickSlot(Slot slot, SlotActionType action) {
        client().interactionManager.clickSlot(handler().syncId, slot.id, 0, action, client().player);
    }

    void logOverlaps() {
        int tx = x() + AccessoryPanel.TOGGLE_X, ty = y() + AccessoryPanel.TOGGLE_Y;
        int ex = x() + AccessoryPanel.COVER_X, ey = y() + AccessoryPanel.COVER_Y;
        for (var child : screen().children()) {
            if (child instanceof ClickableWidget w && w.visible) {
                boolean toggle = w.getX() < tx + AccessoryPanel.TOGGLE_W && w.getX() + w.getWidth() > tx && w.getY() < ty + AccessoryPanel.TOGGLE_H && w.getY() + w.getHeight() > ty;
                boolean effects = w.getX() < ex + AccessoryPanel.COVER_W && w.getX() + w.getWidth() > ex && w.getY() < ey + AccessoryPanel.COVER_H && w.getY() + w.getHeight() > ey;
                log("widget " + w.getClass().getName() + " at " + (w.getX() - x()) + "," + (w.getY() - y()) + " " + w.getWidth() + "x" + w.getHeight()
                        + (toggle ? " OVERLAPS TOGGLE" : "") + (effects ? " OVERLAPS EFFECTS" : ""));
            }
        }
    }

    static void logCells() {
        // The panel is private to the inventory screen; rebuild the same table from the slots for the log.
        java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
        for (AccessoriesInternalSlot s : accessories()) counts.merge(s.accessoriesContainer.getSlotName(), s.getIndex() + 1, Math::max);
        log("slot types " + counts);
        for (Cell cell : dev.cmh.finery.layout.CaseTable.build(counts, List.copyOf(counts.keySet()), ref -> false)) {
            log("cell " + cell.column() + "," + cell.row() + " " + cell.primary() + " strip " + cell.strip());
        }
    }

    /** Other mods' screen elements that are not buttons, and owo-lib layers, with their bounds where known. */
    void logOthers() {
        for (var child : screen().children()) {
            if (!(child instanceof ClickableWidget)) log("element " + child.getClass().getName());
        }
        try {
            Class<?> layers = Class.forName("io.wispforest.owo.ui.layers.Layers");
            List<?> instances = (List<?>) layers.getMethod("getInstances", net.minecraft.client.gui.screen.Screen.class).invoke(null, screen());
            for (Object instance : instances) {
                Object adapter = instance.getClass().getField("adapter").get(instance);
                Object root = adapter.getClass().getField("rootComponent").get(adapter);
                log("owo layer root " + root.getClass().getName() + " " + bounds(root));
                for (Object c : (List<?>) root.getClass().getMethod("children").invoke(root)) log("owo child " + c.getClass().getName() + " " + bounds(c));
            }
        } catch (ReflectiveOperationException e) {
            log("owo probe failed " + e);
        }
        log("frame at " + x() + "," + y());
    }

    static String bounds(Object component) throws ReflectiveOperationException {
        var type = Class.forName("io.wispforest.owo.ui.core.Component");
        return type.getMethod("x").invoke(component) + "," + type.getMethod("y").invoke(component) + " "
                + type.getMethod("width").invoke(component) + "x" + type.getMethod("height").invoke(component);
    }

    /** Selects the creative inventory tab (setSelectedTab is private; yarn name in dev, intermediary in the game). */
    static void selectInventoryTab() {
        var group = Registries.ITEM_GROUP.stream().filter(g -> g.getType() == net.minecraft.item.ItemGroup.Type.INVENTORY).findFirst().orElseThrow();
        for (String name : List.of("setSelectedTab", "method_2466")) {
            try {
                var method = net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen.class.getDeclaredMethod(name, net.minecraft.item.ItemGroup.class);
                method.setAccessible(true);
                method.invoke(client().currentScreen, group);
                return;
            } catch (ReflectiveOperationException ignored) {
            }
        }
        throw new IllegalStateException("cannot select the creative inventory tab");
    }

    /** Moves the pointer to the screen's top-left corner, away from any slot (for clean captures). */
    static void parkMouse() {
        setMouse("x", "field_1795", 2);
        setMouse("y", "field_1794", 2);
        client().currentScreen.mouseMoved(1, 1);
    }

    void hoverCell(int column, int row) {
        moveTo(x() + AccessoryPanel.COLUMN_X[column] + 8, y() + AccessoryPanel.ROW_Y[row] + 8);
    }

    void clickToggle() {
        moveTo(x() + AccessoryPanel.TOGGLE_X + 10, y() + AccessoryPanel.TOGGLE_Y + 9);
        click();
    }

    void moveTo(double x, double y) {
        var window = client().getWindow();
        double scale = window.getScaleFactor();
        GLFW.glfwSetCursorPos(window.getHandle(), x * scale, y * scale);
        setMouse("x", "field_1795", x * scale);  // yarn name in dev, intermediary name in the real game
        setMouse("y", "field_1794", y * scale);
        mouseX = x;
        mouseY = y;
        screen().mouseMoved(x, y);
    }

    static void setMouse(String dev, String intermediary, double value) {
        for (String name : List.of(dev, intermediary)) {
            try {
                var field = net.minecraft.client.Mouse.class.getDeclaredField(name);
                field.setAccessible(true);
                field.setDouble(client().mouse, value);
                return;
            } catch (ReflectiveOperationException ignored) {
            }
        }
        throw new IllegalStateException("no Mouse field " + dev);
    }

    void click() {
        screen().mouseClicked(mouseX, mouseY, 0);
        screen().mouseReleased(mouseX, mouseY, 0);
    }

    static void shot(String name) {
        ScreenshotRecorder.saveScreenshot(client().runDirectory, name + ".png", client().getFramebuffer(), text -> log("shot " + name));
    }
}
