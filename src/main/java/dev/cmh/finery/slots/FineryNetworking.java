package dev.cmh.finery.slots;

import dev.cmh.finery.layout.CaseTable.SlotRef;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.events.ContainersChangeCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * How the client and the server agree on Finery's slots. The client says it is ready (it has Finery and its
 * Accessories data); the server builds the slots and sends their list; the client builds the same list and says so;
 * the server then sends the whole inventory again. A client that never says it is ready never gets extra slots.
 */
public final class FineryNetworking {
    public static final Identifier READY = new Identifier("finery", "ready");
    public static final Identifier SLOTS = new Identifier("finery", "slots");
    public static final Identifier SYNCED = new Identifier("finery", "synced");
    /** The client's inventory mode: true in the accessories mode (shift-click fills accessories first). */
    public static final Identifier MODE = new Identifier("finery", "mode");

    private FineryNetworking() {}

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(READY, (server, player, handler, buf, sender) -> server.execute(() -> buildAndSend(player)));
        ServerPlayNetworking.registerGlobalReceiver(SYNCED, (server, player, handler, buf, sender) -> server.execute(() -> player.playerScreenHandler.syncState()));
        ServerPlayNetworking.registerGlobalReceiver(MODE, (server, player, handler, buf, sender) -> {
            boolean accessories = buf.readBoolean();
            server.execute(() -> ((FineryPlayerHandler) player.playerScreenHandler).finery$setAccessoriesFirst(accessories));
        });
        ContainersChangeCallback.EVENT.register((entity, capability, changed) -> {
            if (entity instanceof ServerPlayerEntity player && changed.containsValue(true)
                    && ((FineryPlayerHandler) player.playerScreenHandler).finery$active()) {
                buildAndSend(player);
            }
        });
    }

    static void buildAndSend(ServerPlayerEntity player) {
        List<SlotRef> refs = order(player);
        if (refs == null || !((FineryPlayerHandler) player.playerScreenHandler).finery$setAccessorySlots(player, refs)) return;
        ServerPlayNetworking.send(player, SLOTS, write(refs));
    }

    /** Finery's slots for a player, or null before Accessories has the player's data. */
    public static List<SlotRef> order(net.minecraft.entity.player.PlayerEntity player) {
        AccessoriesCapability capability = AccessoriesCapability.get(player);
        if (capability == null) return null;
        Map<String, Integer> sizes = new HashMap<>();
        capability.getContainers().forEach((name, container) -> sizes.put(name, container.getSize()));
        return AccessorySlots.order(sizes);
    }

    public static PacketByteBuf write(List<SlotRef> refs) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeVarInt(refs.size());
        refs.forEach(ref -> {
            buf.writeString(ref.slotType());
            buf.writeVarInt(ref.index());
        });
        return buf;
    }

    public static List<SlotRef> read(PacketByteBuf buf) {
        int size = buf.readVarInt();
        List<SlotRef> refs = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            refs.add(new SlotRef(buf.readString(), buf.readVarInt()));
        }
        return refs;
    }
}
