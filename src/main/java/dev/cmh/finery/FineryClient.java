package dev.cmh.finery;

import dev.cmh.finery.client.ClientSlots;
import dev.cmh.finery.client.HeadItemRenderer;
import net.fabricmc.api.ClientModInitializer;

/** Finery's client side: the accessories mode of the inventory. */
public class FineryClient implements ClientModInitializer {
    public static final String MOD_ID = "finery";

    @Override
    public void onInitializeClient() {
        ClientSlots.register();
        HeadItemRenderer.register();
    }
}
