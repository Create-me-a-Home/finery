package dev.cmh.finery.slots;

import dev.cmh.finery.layout.CaseTable.SlotRef;
import io.wispforest.accessories.client.gui.AccessoriesInternalSlot;
import net.minecraft.entity.player.PlayerEntity;

import java.util.List;

/** Implemented by the player's inventory menu ({@code PlayerScreenHandler}) through a Finery mixin. */
public interface FineryPlayerHandler {
    /**
     * Replaces Finery's accessory slots by one slot per ref, in that order.
     *
     * @return false, and nothing changed, if a ref has no matching Accessories container slot yet
     */
    boolean finery$setAccessorySlots(PlayerEntity player, List<SlotRef> refs);

    /** Finery's accessory slots, in menu order; empty until the client and the server agreed on them. */
    List<AccessoriesInternalSlot> finery$accessorySlots();

    /** Whether Finery's slots were built (possibly zero of them): the player has the accessories mode. */
    boolean finery$active();

    /** Shift-click fills accessory slots before the armour (the player's inventory is in the accessories mode). */
    void finery$setAccessoriesFirst(boolean accessoriesFirst);
}
