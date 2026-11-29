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
        TextureRegion strip = GuiTextures.resolve(Element.STRIP, id -> false);
        assertEquals(new TextureRegion("minecraft:textures/gui/container/inventory.png", 0, 0, 176, 166, 4, 256, 256, 88, 10), strip);
    }

    @Test
    void override_wins() {
        TextureRegion frame = GuiTextures.resolve(Element.STRIP, id -> id.equals("finery:textures/gui/strip.png"));
        assertEquals("finery:textures/gui/strip.png", frame.texture());
        assertEquals(0, frame.u());
        assertEquals(0, frame.v());
        assertEquals(4, frame.border());
    }

    @Test
    void finery_icons_are_finery_textures() {
        assertEquals("finery:textures/gui/bubble_orange.png", GuiTextures.resolve(Element.BUBBLE_ORANGE, id -> false).texture());
    }
}
