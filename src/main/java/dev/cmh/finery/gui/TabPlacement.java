package dev.cmh.finery.gui;

import java.util.List;
import java.util.function.BiPredicate;

/** Finds an unobstructed position along the top of the inventory for the shared Finery tab. */
public final class TabPlacement {
    public record Rect(int x, int y, int width, int height) {
        boolean overlaps(Rect other) {
            return x < other.x + other.width && x + width > other.x
                    && y < other.y + other.height && y + height > other.y;
        }
    }

    private TabPlacement() {}

    public static int choose(int frameX, int frameY, List<Rect> occupied) {
        return chooseByHitTest(frameX, frameY,
                (x, y) -> occupied.stream().anyMatch(r -> r.overlaps(new Rect(x, y, 1, 1))));
    }

    public static int chooseByHitTest(int frameX, int frameY, BiPredicate<Integer, Integer> occupied) {
        for (int left = 4; left <= 146; left += 28) {
            boolean blocked = false;
            // Check every pixel: some mods implement Element directly and expose only isMouseOver, not bounds.
            for (int x = frameX + left; x < frameX + left + 26 && !blocked; x++) {
                for (int y = frameY - 28; y < frameY; y++) {
                    if (occupied.test(x, y)) { blocked = true; break; }
                }
            }
            if (!blocked) return left;
        }
        return 4; // A full row has no clear location; preserve the original usable position.
    }
}
