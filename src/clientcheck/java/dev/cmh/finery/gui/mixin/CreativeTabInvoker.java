package dev.cmh.finery.gui.mixin;

import net.minecraft.client.gui.screen.ingame.CreativeInventoryScreen;
import net.minecraft.item.ItemGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Test only: selects a creative tab, as a click on it would. */
@Mixin(CreativeInventoryScreen.class)
public interface CreativeTabInvoker {
    @Invoker("setSelectedTab")
    void finery$setSelectedTab(ItemGroup group);
}
