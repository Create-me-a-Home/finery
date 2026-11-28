package dev.cmh.finery.gui;

import dev.cmh.finery.gui.GuiTextures.TextureRegion;

import java.util.ArrayList;
import java.util.List;

/** Cuts a texture region in nine (corners kept, edges and centre stretched) to draw it at any size. Pure Java. */
public final class NineSlice {
    /** Draw {@code uw x vh} texels from (u, v) into the {@code w x h} rectangle at (x, y). */
    public record Blit(int x, int y, int w, int h, int u, int v, int uw, int vh) {}

    private NineSlice() {}

    public static List<Blit> split(TextureRegion r, int x, int y, int width, int height) {
        int b = r.border();
        if (b == 0) {
            return List.of(new Blit(x, y, width, height, r.u(), r.v(), r.width(), r.height()));
        }
        int sw = r.width() - 2 * b, sh = r.height() - 2 * b;   // source middle
        int tw = width - 2 * b, th = height - 2 * b;           // target middle
        int[] xs = {x, x + b, x + b + tw}, ws = {b, tw, b}, us = {r.u(), r.u() + b, r.u() + b + sw}, uws = {b, sw, b};
        int[] ys = {y, y + b, y + b + th}, hs = {b, th, b}, vs = {r.v(), r.v() + b, r.v() + b + sh}, vhs = {b, sh, b};
        List<Blit> out = new ArrayList<>(9);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                if (ws[col] > 0 && hs[row] > 0) {
                    boolean centre = row == 1 && col == 1 && r.fillU() >= 0;
                    out.add(centre ? new Blit(xs[col], ys[row], ws[col], hs[row], r.fillU(), r.fillV(), 1, 1)
                                   : new Blit(xs[col], ys[row], ws[col], hs[row], us[col], vs[row], uws[col], vhs[row]));
                }
            }
        }
        return out;
    }
}
