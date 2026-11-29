package dev.cmh.finery;

import dev.cmh.finery.item.FineryItems;
import dev.cmh.finery.slots.FineryNetworking;
import net.fabricmc.api.ModInitializer;

/** Finery: Accessories' slots in the vanilla inventory. Accessories stays the engine behind them. */
public class Finery implements ModInitializer {
    @Override
    public void onInitialize() {
        FineryNetworking.registerServer();
        FineryItems.register();
    }
}
