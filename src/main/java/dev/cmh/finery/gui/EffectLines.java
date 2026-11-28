package dev.cmh.finery.gui;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** The "active effects" summary: one line per effect of what the player wears, with the item that gives it. Pure Java. */
public final class EffectLines {
    /** An equipped item: its id, its attribute lines (as in tooltips) and its own tooltip lines. */
    public record WornItem(String itemId, List<String> attributeLines, List<String> tooltipLines) {}

    public record EffectLine(String itemId, String text) {}

    private EffectLines() {}

    public static List<EffectLine> collect(List<WornItem> worn) {
        Set<EffectLine> lines = new LinkedHashSet<>();
        for (WornItem item : worn) {
            List<String> texts = new ArrayList<>(item.attributeLines());
            texts.addAll(item.tooltipLines());
            for (String text : texts) {
                if (!text.isBlank()) {
                    lines.add(new EffectLine(item.itemId(), text.strip()));
                }
            }
        }
        return List.copyOf(lines);
    }
}
