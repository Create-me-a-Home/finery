package dev.cmh.finery.gui;

import dev.cmh.finery.gui.GuiTextures.TextureRegion;
import dev.cmh.finery.gui.NineSlice.Blit;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NineSliceTest {
    static final TextureRegion FRAME = new TextureRegion("minecraft:textures/gui/container/inventory.png", 0, 0, 176, 166, 4, 256, 256);

    @Test
    void nine_slice_covers_target_exactly() {
        List<Blit> blits = NineSlice.split(FRAME, 10, 20, 120, 60);
        assertEquals(9, blits.size());
        Set<Long> covered = new HashSet<>();
        for (Blit b : blits) {
            for (int x = b.x(); x < b.x() + b.w(); x++) {
                for (int y = b.y(); y < b.y() + b.h(); y++) {
                    assertTrue(covered.add(((long) x << 32) | y), "overlap at " + x + "," + y);
                }
            }
        }
        assertEquals(120 * 60, covered.size());
        assertTrue(blits.contains(new Blit(10, 20, 4, 4, 0, 0, 4, 4)));
        assertTrue(blits.contains(new Blit(126, 20, 4, 4, 172, 0, 4, 4)));
        assertTrue(blits.contains(new Blit(10, 76, 4, 4, 0, 162, 4, 4)));
        assertTrue(blits.contains(new Blit(126, 76, 4, 4, 172, 162, 4, 4)));
    }

    @Test
    void no_border_is_single_blit() {
        TextureRegion slot = new TextureRegion("minecraft:textures/gui/container/inventory.png", 7, 83, 18, 18, 0, 256, 256);
        assertEquals(List.of(new Blit(0, 0, 36, 36, 7, 83, 18, 18)), NineSlice.split(slot, 0, 0, 36, 36));
    }
}
