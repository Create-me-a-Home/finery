package dev.cmh.finery.mixin;

import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Slot positions are final in 1.20.1; Finery moves the menu's slots on its own screen (client side only). */
@Mixin(Slot.class)
public interface SlotPositionAccessor {
    @Mutable
    @Accessor("x")
    void finery$setX(int x);

    @Mutable
    @Accessor("y")
    void finery$setY(int y);
}
