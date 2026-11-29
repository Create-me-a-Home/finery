package dev.cmh.finery.layout;

import dev.cmh.finery.layout.CaseTable.Cell;
import dev.cmh.finery.layout.CaseTable.SlotRef;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/** What happens when an item is dropped on a body-part case. Pure Java, unit tested. */
public sealed interface DropTarget {
    /** The only free slot of the case that takes the item: it goes there. */
    record Direct(SlotRef slot) implements DropTarget {}

    /** Several slots (or only occupied ones) take the item: unfold the strip and highlight them. */
    record OpenStrip(Set<SlotRef> highlight) implements DropTarget {}

    /** No slot of the case takes the item. */
    record None() implements DropTarget {}

    static DropTarget of(Cell c, Predicate<SlotRef> accepts, Predicate<SlotRef> occupied) {
        List<SlotRef> slots = new ArrayList<>();
        if (c.primary() == null) {
            return new None();
        }
        slots.add(c.primary());
        slots.addAll(c.strip());
        List<SlotRef> accepting = slots.stream().filter(accepts).toList();
        List<SlotRef> free = accepting.stream().filter(occupied.negate()).toList();
        if (free.size() == 1) {
            return new Direct(free.get(0));
        }
        return accepting.isEmpty() ? new None() : new OpenStrip(Set.copyOf(accepting));
    }
}
