package dev.cmh.finery.client;

import io.wispforest.owo.ui.core.Component;
import io.wispforest.owo.ui.core.ParentComponent;
import io.wispforest.owo.ui.layers.Layers;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;

import java.util.ArrayList;
import java.util.List;

/**
 * Hides the owo-lib layer buttons over an area of a screen (such as Numismatic Overhaul's purse), and shows them
 * again. Loaded only when owo-lib is installed.
 */
public final class OwoLayers {
    private final List<ClickableWidget> hidden = new ArrayList<>();

    public void hide(Screen screen, int x, int y, int width, int height) {
        for (var instance : Layers.getInstances(screen)) {
            hide(instance.adapter.rootComponent, x, y, width, height);
        }
    }

    private void hide(ParentComponent parent, int x, int y, int width, int height) {
        for (Component child : parent.children()) {
            if (child instanceof ParentComponent nested) {
                hide(nested, x, y, width, height);
            } else if (child instanceof ClickableWidget button && button.visible  // owo buttons are vanilla widgets
                    && child.x() < x + width && child.x() + child.width() > x && child.y() < y + height && child.y() + child.height() > y) {
                button.visible = false;
                hidden.add(button);
            }
        }
    }

    public void restore() {
        hidden.forEach(button -> button.visible = true);
        hidden.clear();
    }
}
