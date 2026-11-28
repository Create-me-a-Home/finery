package dev.cmh.finery.gui;

import dev.cmh.finery.gui.GuiTextures.Element;
import dev.cmh.finery.gui.GuiTextures.TextureRegion;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GuiTexturesTest {
    @Test
    void vanilla_region_when_no_override() {
        TextureRegion slot = GuiTextures.resolve(Element.SLOT, id -> false);
        assertEquals(new TextureRegion("minecraft:textures/gui/container/inventory.png", 7, 83, 18, 18, 0, 256, 256, -1, -1), slot);
        TextureRegion tab = GuiTextures.resolve(Element.TAB_ACTIVE, id -> false);
        assertEquals("minecraft:textures/gui/container/creative_inventory/tabs.png", tab.texture());
        assertEquals(26, tab.u());
        assertEquals(32, tab.v());
    }

    @Test
    void override_wins() {
        TextureRegion frame = GuiTextures.resolve(Element.FRAME, id -> id.equals("finery:textures/gui/frame.png"));
        assertEquals("finery:textures/gui/frame.png", frame.texture());
        assertEquals(0, frame.u());
        assertEquals(0, frame.v());
        assertEquals(4, frame.border());
    }

    @Test
    void finery_icons_are_finery_textures() {
        assertEquals("finery:textures/gui/eye.png", GuiTextures.resolve(Element.EYE, id -> false).texture());
    }
}
