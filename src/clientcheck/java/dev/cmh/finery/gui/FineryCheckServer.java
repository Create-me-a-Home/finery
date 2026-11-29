package dev.cmh.finery.gui;

import io.wispforest.accessories.api.AccessoriesCapability;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Test only: gives the check client its accessories, logs the size of its inventory menu, runs what the client asks
 * in chat ("finery:kill", "finery:nether", "finery:creative", "finery:survival"), and logs what the server holds when
 * it leaves.
 */
public class FineryCheckServer implements ModInitializer {
    static final Logger LOG = LoggerFactory.getLogger("finery_check");
    static final Map<UUID, Integer> pendingSetup = new HashMap<>();
    static final Map<UUID, Integer> loggedSize = new HashMap<>();

    @Override
    public void onInitialize() {
        // Wait a little after joining: Accessories must not sync an entity before the client has its data.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> pendingSetup.put(handler.player.getUuid(), 40));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerManager().getPlayerList()) {
                int size = player.playerScreenHandler.slots.size();
                if (!Integer.valueOf(size).equals(loggedSize.put(player.getUuid(), size))) LOG.info("FINERYSERVER slots {}", size);
                Integer remaining = pendingSetup.get(player.getUuid());
                if (remaining == null) continue;
                if (remaining > 0) {
                    pendingSetup.put(player.getUuid(), remaining - 1);
                    continue;
                }
                pendingSetup.remove(player.getUuid());
                server.getGameRules().get(GameRules.KEEP_INVENTORY).set(true, server);
                player.changeGameMode(GameMode.SURVIVAL);
                player.getInventory().clear();
                var capability = AccessoriesCapability.get(player);  // start each check from empty, shown accessory slots
                if (capability != null) capability.getContainers().values().forEach(c -> {
                    for (int i = 0; i < c.getSize(); i++) {
                        c.getAccessories().setStack(i, ItemStack.EMPTY);
                        c.getCosmeticAccessories().setStack(i, ItemStack.EMPTY);
                        if (!c.shouldRender(i)) c.renderOptions().set(i, true);
                    }
                });
                // Items tagged as accessories by this test mod (data/accessories/tags/items/*.json).
                for (Item item : new Item[]{Items.CARVED_PUMPKIN, Items.GLASS_PANE, Items.EMERALD, Items.WHITE_WOOL, Items.BARREL}) {
                    player.getInventory().insertStack(new ItemStack(item));
                }
                player.getInventory().insertStack(new ItemStack(Items.GOLD_NUGGET, 3));  // two rings, one to collect
                player.getInventory().insertStack(new ItemStack(dev.cmh.finery.item.FineryItems.WHISPERING_AMULET));
                player.getInventory().insertStack(new ItemStack(Items.FEATHER));  // a trinket only by its Trinkets tag
                player.equipStack(net.minecraft.entity.EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));  // +6 armor in the summary
                LOG.info("FINERYSERVER gave items to {}", player.getName().getString());
            }
        });
        ServerMessageEvents.CHAT_MESSAGE.register((message, player, params) -> {
            var server = player.getServer();
            switch (message.getContent().getString()) {
                case "finery:kill" -> player.kill();
                case "finery:nether" -> player.teleport(server.getWorld(World.NETHER), 0.5, 128, 0.5, 0, 0);
                case "finery:creative" -> player.changeGameMode(GameMode.CREATIVE);
                case "finery:survival" -> player.changeGameMode(GameMode.SURVIVAL);
                default -> { return; }
            }
            LOG.info("FINERYSERVER did {}", message.getContent().getString());
        });
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            var capability = AccessoriesCapability.get(handler.player);
            if (capability == null) return;
            capability.getContainers().forEach((name, container) -> {
                for (int i = 0; i < container.getSize(); i++) {
                    ItemStack stack = container.getAccessories().getStack(i);
                    if (!stack.isEmpty()) LOG.info("FINERYSERVER equipped {}/{} = {}", name, i, stack.getItem());
                    if (!container.shouldRender(i)) LOG.info("FINERYSERVER hidden {}/{}", name, i);
                }
            });
        });
    }
}
