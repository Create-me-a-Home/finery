package dev.cmh.finery.layout;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The 12 cases of the inventory's accessories mode: column 0 where the armour is, columns 1 and 2 beside the
 * character, each row at the height of its body part. A case holds one or more Accessories slot types; its other
 * slots unfold in a strip. Pure Java, no Minecraft classes, so it is unit tested.
 */
public final class CaseTable {
    /** Slot types that go in no named cell. */
    public static final String REST = "*";
    public static final int COLUMNS = 3, ROWS = 4;
    /** Slot types of each cell, by column then row. */
    public static final List<List<List<String>>> TABLE = List.of(
            List.of(List.of("hat"), List.of("cape", "back"), List.of("belt"), List.of("shoes")),
            List.of(List.of("face"), List.of("necklace"), List.of("charm"), List.of("anklet")),
            List.of(List.of("hand"), List.of("ring"), List.of("wrist"), List.of(REST)));

    /** A slot of Accessories: its slot type and its index in that type's container. */
    public record SlotRef(String slotType, int index) {}

    /** A case: the slot shown in it (null when the player has no slot for it), and its other slots in strip order. */
    public record Cell(int column, int row, SlotRef primary, List<SlotRef> strip) {}

    private CaseTable() {}

    /**
     * @param slotCounts number of slots of each slot type the player has
     * @param typeOrder  Accessories' order of slot types, for the types that go in the {@link #REST} cell
     * @param occupied   whether a slot holds an item: the first occupied slot of a cell is the one shown in it
     */
    public static List<Cell> build(Map<String, Integer> slotCounts, List<String> typeOrder, Predicate<SlotRef> occupied) {
        Set<String> named = new HashSet<>();
        TABLE.forEach(column -> column.forEach(named::addAll));
        List<String> rest = slotCounts.keySet().stream()
                .filter(type -> !named.contains(type))
                .sorted(Comparator.comparingInt((String type) -> typeOrder.contains(type) ? typeOrder.indexOf(type) : Integer.MAX_VALUE)
                        .thenComparing(Comparator.naturalOrder()))
                .toList();
        List<Cell> cells = new ArrayList<>();
        for (int c = 0; c < COLUMNS; c++) {
            for (int r = 0; r < ROWS; r++) {
                List<SlotRef> refs = new ArrayList<>();
                for (String type : TABLE.get(c).get(r)) {
                    for (String t : type.equals(REST) ? rest : List.of(type)) {
                        for (int i = 0; i < slotCounts.getOrDefault(t, 0); i++) {
                            refs.add(new SlotRef(t, i));
                        }
                    }
                }
                SlotRef primary = refs.stream().filter(occupied).findFirst().orElse(refs.isEmpty() ? null : refs.get(0));
                refs.remove(primary);
                cells.add(new Cell(c, r, primary, List.copyOf(refs)));
            }
        }
        return cells;
    }
}
