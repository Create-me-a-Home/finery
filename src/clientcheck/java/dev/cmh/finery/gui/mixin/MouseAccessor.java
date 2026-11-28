package dev.cmh.finery.gui.mixin;

import net.minecraft.client.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: the check moves the game's own cursor position (the window is not focused, so GLFW ignores moves). */
@Mixin(Mouse.class)
public interface MouseAccessor {
    @Accessor("x")
    void finery$setX(double x);

    @Accessor("y")
    void finery$setY(double y);
}
