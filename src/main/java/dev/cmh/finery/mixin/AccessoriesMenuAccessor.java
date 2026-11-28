package dev.cmh.finery.mixin;

import io.wispforest.accessories.client.AccessoriesMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/** Accessories shows 8 slots at a time (slotToView); Finery places every slot itself, so all must be hoverable. */
@Mixin(value = AccessoriesMenu.class, remap = false)
public interface AccessoriesMenuAccessor {
    @Accessor("slotToView")
    Map<Integer, Boolean> finery$getSlotToView();
}
