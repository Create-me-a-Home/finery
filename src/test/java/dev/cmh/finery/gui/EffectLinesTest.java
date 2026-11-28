package dev.cmh.finery.gui;

import dev.cmh.finery.gui.EffectLines.EffectLine;
import dev.cmh.finery.gui.EffectLines.WornItem;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EffectLinesTest {
    @Test
    void one_line_per_effect_with_item() {
        List<EffectLine> lines = EffectLines.collect(List.of(
                new WornItem("aether:iron_ring", List.of("+1 Armor"), List.of("Grants luck"))));
        assertEquals(List.of(new EffectLine("aether:iron_ring", "+1 Armor"), new EffectLine("aether:iron_ring", "Grants luck")), lines);
    }

    @Test
    void duplicates_removed() {
        List<EffectLine> lines = EffectLines.collect(List.of(
                new WornItem("a:ring", List.of("+1 Armor"), List.of("+1 Armor")),
                new WornItem("a:ring", List.of("+1 Armor"), List.of())));
        assertEquals(List.of(new EffectLine("a:ring", "+1 Armor")), lines);
    }

    @Test
    void items_without_lines_skipped_and_order_kept() {
        List<EffectLine> lines = EffectLines.collect(List.of(
                new WornItem("a:hat", List.of(), List.of()),
                new WornItem("a:charm", List.of(), List.of("Night vision")),
                new WornItem("a:ring", List.of("+2 Luck"), List.of())));
        assertEquals(List.of(new EffectLine("a:charm", "Night vision"), new EffectLine("a:ring", "+2 Luck")), lines);
    }

    @Test
    void blank_lines_ignored() {
        assertEquals(List.of(), EffectLines.collect(List.of(new WornItem("a:hat", List.of(" "), List.of("")))));
    }
}
