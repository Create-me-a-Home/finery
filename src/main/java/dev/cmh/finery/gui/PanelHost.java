package dev.cmh.finery.gui;

import net.minecraft.screen.slot.Slot;

/** What {@link AccessoryPanel} needs from the inventory screen it is attached to (implemented by a mixin). */
public interface PanelHost {
    int finery$x();

    int finery$y();

    Slot finery$focusedSlot();

    /** A left or right click on a slot, as if the player clicked it. */
    void finery$click(Slot slot, int button);
}
