package dev.cmh.finery.gui;

import io.wispforest.accessories.api.AccessoriesCapability;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Test only: gives the check client its accessories, and logs what the server holds when it leaves. */
public class FineryCheckServer implements ModInitializer {
    static final Logger LOG = LoggerFactory.getLogger("finery_check");
    static int lastLoggedMenu = -1;
    static final java.util.Map<java.util.UUID, Integer> pendingSetup = new java.util.HashMap<>();

    /** "id:kind" for every slot of a menu, to compare the client's and the server's menus. */
    static String describe(net.minecraft.screen.ScreenHandler menu) {
        StringBuilder sb = new StringBuilder("size=" + menu.slots.size());
        for (var slot : menu.slots) {
            if (slot instanceof io.wispforest.accessories.client.gui.AccessoriesInternalSlot s) {
                sb.append(' ').append(slot.id).append(':').append(s.isCosmetic ? "c-" : "").append(s.accessoriesContainer.getSlotName()).append('/').append(s.getIndex());
            }
        }
        return sb.toString();
    }

    @Override
    public void onInitialize() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                pendingSetup.put(handler.player.getUuid(), 40));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerManager().getPlayerList()) {
                Integer remaining = pendingSetup.get(player.getUuid());
                if (remaining == null) continue;
                if (remaining > 0) {
                    pendingSetup.put(player.getUuid(), remaining - 1);
                    continue;
                }
                pendingSetup.remove(player.getUuid());
                player.getInventory().clear();
                var capability = AccessoriesCapability.get(player);  // start each check from empty accessory slots
                if (capability != null) capability.getContainers().values().forEach(c -> {
                    for (int i = 0; i < c.getSize(); i++) { c.getAccessories().setStack(i, ItemStack.EMPTY); c.getCosmeticAccessories().setStack(i, ItemStack.EMPTY); }
                });
                // Items tagged as accessories by this test mod (data/accessories/tags/items/*.json).
                for (var item : new net.minecraft.item.Item[]{Items.CARVED_PUMPKIN, Items.GLASS_PANE, Items.GOLD_NUGGET, Items.EMERALD, Items.JACK_O_LANTERN}) {
                    player.getInventory().insertStack(new ItemStack(item));
                }
                LOG.info("FINERYSERVER gave items to {}", player.getName().getString());
            }
        });
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerManager().getPlayerList()) {
                var menu = player.currentScreenHandler;
                if (menu instanceof io.wispforest.accessories.client.AccessoriesMenu && menu.syncId != lastLoggedMenu) {
                    lastLoggedMenu = menu.syncId;
                    LOG.info("FINERYSERVER menu {}", describe(menu));
                }
            }
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            pendingSetup.remove(handler.player.getUuid());
            var capability = AccessoriesCapability.get(handler.player);
            if (capability == null) return;
            capability.getContainers().forEach((name, container) -> {
                for (int i = 0; i < container.getSize(); i++) {
                    ItemStack stack = container.getAccessories().getStack(i);
                    if (!stack.isEmpty()) LOG.info("FINERYSERVER equipped {}/{} = {}", name, i, stack.getItem());
                    ItemStack cosmetic = container.getCosmeticAccessories().getStack(i);
                    if (!cosmetic.isEmpty()) LOG.info("FINERYSERVER cosmetic {}/{} = {}", name, i, cosmetic.getItem());
                    if (!container.shouldRender(i)) LOG.info("FINERYSERVER hidden {}/{}", name, i);
                }
            });
        });
    }
}
