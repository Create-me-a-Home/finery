package dev.cmh.finery.gui;

import net.minecraft.screen.slot.Slot;

/** What {@link AccessoryPanel} needs from the inventory screen it is attached to (implemented by a mixin). */
public interface PanelHost {
    int finery$x();

    int finery$y();

    Slot finery$focusedSlot();

    /** The accessories mode panel of this screen, or null when the server has no Finery. */
    AccessoryPanel finery$panel();

    /** A left or right click on a slot, as if the player clicked it. */
    void finery$click(Slot slot, int button);
}
