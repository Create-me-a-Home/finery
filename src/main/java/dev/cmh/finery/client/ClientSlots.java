package dev.cmh.finery.client;

import dev.cmh.finery.layout.CaseTable.SlotRef;
import dev.cmh.finery.slots.FineryNetworking;
import dev.cmh.finery.slots.FineryPlayerHandler;
import io.wispforest.accessories.api.AccessoriesCapability;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;

import java.util.List;

/** The client side of {@link FineryNetworking}: says it is ready once per player entity, then builds the slots. */
public final class ClientSlots {
    private static PlayerEntity readySentFor;
    private static List<SlotRef> pending;

    private ClientSlots() {}

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(FineryNetworking.SLOTS, (client, handler, buf, sender) -> {
            List<SlotRef> refs = FineryNetworking.read(buf);
            client.execute(() -> pending = refs);
        });
        ClientTickEvents.END_CLIENT_TICK.register(ClientSlots::tick);
    }

    static void tick(MinecraftClient client) {
        PlayerEntity player = client.player;
        if (player == null) {
            readySentFor = null;
            pending = null;
            return;
        }
        if (pending != null) {
            // Built once Accessories has synced the containers the server listed; until then, retried each tick.
            if (((FineryPlayerHandler) player.playerScreenHandler).finery$setAccessorySlots(player, pending)) {
                pending = null;
                ClientPlayNetworking.send(FineryNetworking.SYNCED, PacketByteBufs.empty());
            }
            return;
        }
        // Respawning and changing dimension give the client a new player entity, with a fresh inventory menu.
        if (readySentFor != player && AccessoriesCapability.get(player) != null && ClientPlayNetworking.canSend(FineryNetworking.READY)) {
            readySentFor = player;
            ClientPlayNetworking.send(FineryNetworking.READY, PacketByteBufs.empty());
        }
    }

    /** Tells the server which inventory mode is shown (shift-click order). */
    public static void sendMode(boolean accessories) {
        if (!ClientPlayNetworking.canSend(FineryNetworking.MODE)) return;
        var buf = PacketByteBufs.create();
        buf.writeBoolean(accessories);
        ClientPlayNetworking.send(FineryNetworking.MODE, buf);
    }

    /** Whether the current player has Finery's slots (the server has Finery too). */
    public static boolean active() {
        PlayerEntity player = MinecraftClient.getInstance().player;
        return player != null && ((FineryPlayerHandler) player.playerScreenHandler).finery$active();
    }
}
