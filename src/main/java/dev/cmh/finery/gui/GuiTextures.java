package dev.cmh.finery.gui;

import java.util.Locale;
import java.util.function.Predicate;

/**
 * Where each piece of the Finery screen is drawn from. By default Finery has no texture of its own: it cuts the
 * vanilla inventory and creative tab textures, which a resource pack retextures, so the screen follows the pack. A
 * pack can also provide {@code assets/finery/textures/gui/<element>.png} to style an element directly. Pure Java.
 */
public final class GuiTextures {
    public static final String INVENTORY = "minecraft:textures/gui/container/inventory.png";
    public static final String TABS = "minecraft:textures/gui/container/creative_inventory/tabs.png";

    public enum Element { FRAME, SLOT, TAB_ACTIVE, TAB_INACTIVE, STRIP, EYE, EYE_OFF, HANGER, GENERIC_SLOT }

    /**
     * A region of a texture. {@code border} is the corner size for a nine-slice cut (0: no cut). For a pack's own
     * {@code finery:} texture the size is 0 here; the caller reads it from the loaded texture.
     */
    public record TextureRegion(String texture, int u, int v, int width, int height, int border,
                                int textureWidth, int textureHeight) {}

    private GuiTextures() {}

    public static String overrideId(Element element) {
        return "finery:textures/gui/" + element.name().toLowerCase(Locale.ROOT) + ".png";
    }

    public static TextureRegion resolve(Element element, Predicate<String> resourceExists) {
        TextureRegion vanilla = vanilla(element);
        String override = overrideId(element);
        if (!vanilla.texture().equals(override) && resourceExists.test(override)) {
            return new TextureRegion(override, 0, 0, 0, 0, vanilla.border(), 0, 0);
        }
        return vanilla;
    }

    private static TextureRegion vanilla(Element element) {
        return switch (element) {
            // The whole inventory background, cut in nine: its 4 px corners keep the pack's frame.
            case FRAME, STRIP -> new TextureRegion(INVENTORY, 0, 0, 176, 166, 4, 256, 256);
            // The first slot of the player's main inventory (slot at 8,84; its frame starts one pixel earlier).
            case SLOT -> new TextureRegion(INVENTORY, 7, 83, 18, 18, 0, 256, 256);
            // Middle column of the top creative tabs (26 x 32, CreativeInventoryScreen): selected row, then unselected.
            case TAB_ACTIVE -> new TextureRegion(TABS, 26, 32, 26, 32, 0, 256, 256);
            case TAB_INACTIVE -> new TextureRegion(TABS, 26, 0, 26, 32, 0, 256, 256);
            // Finery's own small icons (no vanilla equivalent).
            case EYE, EYE_OFF, HANGER, GENERIC_SLOT -> new TextureRegion(overrideId(element), 0, 0, 16, 16, 0, 16, 16);
        };
    }
}
