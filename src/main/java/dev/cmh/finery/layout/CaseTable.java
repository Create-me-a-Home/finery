package dev.cmh.finery.layout;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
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

    /** Other mods' slot types that stand for a slot type of the table (they join its case). */
    public static final Map<String, String> ALTERNATIVES = Map.of(
            "aether_ring", "ring", "aether_gloves", "hand", "aether_pendant", "necklace", "aether_cape", "cape",
            "aether_shield", "charm", "aether_accessory", "charm");
    /** TCLayer names the slots of Trinkets groups "trinket_group_<group>-<slot>"; the group is the body part. */
    public static final Map<String, String> TRINKET_GROUPS = Map.of(
            "head", "hat", "chest", "cape", "legs", "belt", "feet", "shoes", "hand", "hand", "offhand", "hand");
    /** Cases that are a single place on the character: only one of their items is shown at a time. */
    public static final Set<String> SINGLE_PLACE = Set.of("hat", "cape", "shoes", "face", "necklace", "hand");

    /**
     * A case: the slot shown in it (null when the player has no slot for it), its other slots in strip order, and
     * whether it is a single place on the character.
     */
    public record Cell(int column, int row, SlotRef primary, List<SlotRef> strip, boolean exclusive) {}

    private CaseTable() {}

    /**
     * @param slotCounts number of slots of each slot type the player has
     * @param typeOrder  Accessories' order of slot types, for the types that go in the {@link #REST} cell
     * @param occupied   whether a slot holds an item
     */
    public static List<Cell> build(Map<String, Integer> slotCounts, List<String> typeOrder, Predicate<SlotRef> occupied) {
        return build(slotCounts, typeOrder, occupied, ref -> true);
    }

    /**
     * @param shown whether the item of a slot is drawn on the character: a case shows its active item, the first
     *              shown one, else its first item, else its first slot
     */
    public static List<Cell> build(Map<String, Integer> slotCounts, List<String> typeOrder, Predicate<SlotRef> occupied, Predicate<SlotRef> shown) {
        Set<String> named = new HashSet<>();
        TABLE.forEach(column -> column.forEach(named::addAll));
        // Types outside the table, in Accessories' order: each joins the case of the type it stands for, or the rest.
        List<String> others = slotCounts.keySet().stream()
                .filter(type -> !named.contains(type))
                .sorted(Comparator.comparingInt((String type) -> typeOrder.contains(type) ? typeOrder.indexOf(type) : Integer.MAX_VALUE)
                        .thenComparing(Comparator.naturalOrder()))
                .toList();
        List<Cell> cells = new ArrayList<>();
        for (int c = 0; c < COLUMNS; c++) {
            for (int r = 0; r < ROWS; r++) {
                List<String> types = new ArrayList<>();
                List<String> own = TABLE.get(c).get(r);
                for (String type : own) {
                    if (!type.equals(REST)) types.add(type);
                }
                String anchor = own.get(0);
                for (String other : others) {
                    if (Objects.equals(standsFor(other), anchor.equals(REST) ? null : anchor)) types.add(other);
                }
                List<SlotRef> refs = new ArrayList<>();
                for (String type : types) {
                    for (int i = 0; i < slotCounts.getOrDefault(type, 0); i++) {
                        refs.add(new SlotRef(type, i));
                    }
                }
                SlotRef primary = refs.stream().filter(ref -> occupied.test(ref) && shown.test(ref)).findFirst()
                        .or(() -> refs.stream().filter(occupied).findFirst())
                        .orElse(refs.isEmpty() ? null : refs.get(0));
                refs.remove(primary);
                cells.add(new Cell(c, r, primary, List.copyOf(refs), SINGLE_PLACE.contains(anchor)));
            }
        }
        return cells;
    }

    /** The first type of the case a type outside the table goes to (cape for the cape-and-back case), or null for the rest. */
    static String standsFor(String type) {
        String target = ALTERNATIVES.get(type);
        if (target == null && type.startsWith("trinket_group_") && type.contains("-")) {
            target = TRINKET_GROUPS.get(type.substring("trinket_group_".length(), type.indexOf('-')));
        }
        return target;
    }
}
