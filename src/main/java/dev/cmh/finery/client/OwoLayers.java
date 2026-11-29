package dev.cmh.finery.client;

import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.Component;
import io.wispforest.owo.ui.layers.Layers;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.List;

/**
 * Takes owo-lib layer components (such as Numismatic Overhaul's purse) off an area of a screen, and puts them back.
 * Loaded only when owo-lib is installed.
 */
public final class OwoLayers {
    private final List<Runnable> restore = new ArrayList<>();

    /** Removes the layer components that overlap the area (screen coordinates); nothing if already done. */
    public void hide(Screen screen, int x, int y, int width, int height) {
        if (!restore.isEmpty()) return;
        for (var instance : Layers.getInstances(screen)) {
            if (!(instance.adapter.rootComponent instanceof FlowLayout root)) continue;
            for (Component child : new ArrayList<>(root.children())) {
                if (child.x() < x + width && child.x() + child.width() > x && child.y() < y + height && child.y() + child.height() > y) {
                    int index = root.children().indexOf(child);
                    root.removeChild(child);
                    restore.add(() -> {
                        root.child(Math.min(index, root.children().size()), child);
                        instance.dispatchLayoutUpdates();
                    });
                }
            }
        }
    }

    public void restore() {
        // Put back in reverse order so each component returns to its own index.
        for (int i = restore.size() - 1; i >= 0; i--) restore.get(i).run();
        restore.clear();
    }
}
