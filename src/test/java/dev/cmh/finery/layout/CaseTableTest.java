package dev.cmh.finery.layout;

import dev.cmh.finery.layout.CaseTable.Cell;
import dev.cmh.finery.layout.CaseTable.SlotRef;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class CaseTableTest {
    static Map<String, Integer> packCounts() {
        Map<String, Integer> counts = new HashMap<>();
        for (String type : List.of("hat", "face", "necklace", "back", "cape", "hand", "wrist", "belt", "shoes", "anklet", "charm", "calendarslot")) {
            counts.put(type, 1);
        }
        counts.put("ring", 2);
        return counts;
    }

    static Cell cell(List<Cell> cells, int column, int row) {
        return cells.stream().filter(c -> c.column() == column && c.row() == row).findFirst().orElseThrow();
    }

    @Test
    void default_types_fill_their_cells() {
        List<Cell> cells = CaseTable.build(packCounts(), List.of("calendarslot"), ref -> false);
        assertEquals(new SlotRef("hat", 0), cell(cells, 0, 0).primary());
        assertEquals(new SlotRef("cape", 0), cell(cells, 0, 1).primary());
        assertEquals(List.of(new SlotRef("back", 0)), cell(cells, 0, 1).strip());
        assertEquals(new SlotRef("belt", 0), cell(cells, 0, 2).primary());
        assertEquals(new SlotRef("charm", 0), cell(cells, 1, 2).primary());
        assertEquals(new SlotRef("ring", 0), cell(cells, 2, 1).primary());
        assertEquals(List.of(new SlotRef("ring", 1)), cell(cells, 2, 1).strip());
        assertEquals(new SlotRef("calendarslot", 0), cell(cells, 2, 3).primary());
    }

    @Test
    void unknown_types_go_to_rest_in_accessories_order() {
        List<Cell> cells = CaseTable.build(Map.of("calendarslot", 1, "aether_x", 1), List.of("aether_x", "calendarslot"), ref -> false);
        assertEquals(new SlotRef("aether_x", 0), cell(cells, 2, 3).primary());
        assertEquals(List.of(new SlotRef("calendarslot", 0)), cell(cells, 2, 3).strip());
    }

    @Test
    void unknown_type_missing_from_order_still_goes_to_rest() {
        List<Cell> cells = CaseTable.build(Map.of("zeta", 1, "alpha", 1), List.of(), ref -> false);
        assertEquals(new SlotRef("alpha", 0), cell(cells, 2, 3).primary());
        assertEquals(List.of(new SlotRef("zeta", 0)), cell(cells, 2, 3).strip());
    }

    @Test
    void cell_without_slot_has_no_primary() {
        Map<String, Integer> counts = packCounts();
        counts.remove("belt");
        List<Cell> cells = CaseTable.build(counts, List.of(), ref -> false);
        assertEquals(12, cells.size());
        assertNull(cell(cells, 0, 2).primary());
        assertEquals(List.of(), cell(cells, 0, 2).strip());
    }

    @Test
    void occupied_slot_is_shown_in_the_case() {
        List<Cell> cells = CaseTable.build(packCounts(), List.of(), new SlotRef("ring", 1)::equals);
        assertEquals(new SlotRef("ring", 1), cell(cells, 2, 1).primary());
        assertEquals(List.of(new SlotRef("ring", 0)), cell(cells, 2, 1).strip());
    }

    @Test
    void aether_alternatives_join_their_cells() {
        Map<String, Integer> counts = packCounts();
        counts.put("aether_ring", 2);
        counts.put("aether_gloves", 1);
        counts.put("aether_pendant", 1);
        counts.put("aether_cape", 1);
        counts.put("aether_shield", 1);
        counts.put("aether_accessory", 2);
        List<Cell> cells = CaseTable.build(counts, List.of("aether_accessory", "aether_shield"), ref -> false);
        assertEquals(List.of(new SlotRef("ring", 1), new SlotRef("aether_ring", 0), new SlotRef("aether_ring", 1)), cell(cells, 2, 1).strip());
        assertEquals(List.of(new SlotRef("aether_gloves", 0)), cell(cells, 2, 0).strip());
        assertEquals(List.of(new SlotRef("aether_pendant", 0)), cell(cells, 1, 1).strip());
        assertEquals(List.of(new SlotRef("back", 0), new SlotRef("aether_cape", 0)), cell(cells, 0, 1).strip());
        assertEquals(List.of(new SlotRef("aether_accessory", 0), new SlotRef("aether_accessory", 1), new SlotRef("aether_shield", 0)), cell(cells, 1, 2).strip());
    }

    @Test
    void trinket_groups_follow_their_body_part() {
        Map<String, Integer> counts = new HashMap<>(Map.of("hat", 1, "belt", 1, "hand", 1, "cape", 1, "shoes", 1));
        counts.put("trinket_group_head-mask", 1);
        counts.put("trinket_group_chest-potion", 2);
        counts.put("trinket_group_legs-quiver", 1);
        counts.put("trinket_group_feet-aglet", 1);
        counts.put("trinket_group_hand-clipboard", 1);
        counts.put("trinket_group_offhand-glove", 1);
        List<Cell> cells = CaseTable.build(counts, List.of(), ref -> false);
        assertEquals(List.of(new SlotRef("trinket_group_head-mask", 0)), cell(cells, 0, 0).strip());
        assertEquals(List.of(new SlotRef("trinket_group_chest-potion", 0), new SlotRef("trinket_group_chest-potion", 1)), cell(cells, 0, 1).strip());
        assertEquals(List.of(new SlotRef("trinket_group_legs-quiver", 0)), cell(cells, 0, 2).strip());
        assertEquals(List.of(new SlotRef("trinket_group_feet-aglet", 0)), cell(cells, 0, 3).strip());
        assertEquals(List.of(new SlotRef("trinket_group_hand-clipboard", 0), new SlotRef("trinket_group_offhand-glove", 0)), cell(cells, 2, 0).strip());
    }

    @Test
    void unknown_trinket_group_goes_to_rest() {
        List<Cell> cells = CaseTable.build(Map.of("trinket_group_calendar-calendarslot", 1), List.of(), ref -> false);
        assertEquals(new SlotRef("trinket_group_calendar-calendarslot", 0), cell(cells, 2, 3).primary());
    }

    @Test
    void exclusive_cells_are_the_single_place_ones() {
        List<Cell> cells = CaseTable.build(packCounts(), List.of(), ref -> false);
        List<String> exclusive = cells.stream().filter(Cell::exclusive).map(c -> c.column() + "," + c.row()).toList();
        assertEquals(List.of("0,0", "0,1", "0,3", "1,0", "1,1", "2,0"), exclusive);
    }

    @Test
    void the_case_shows_its_active_item_the_shown_one() {
        java.util.Set<SlotRef> occupied = java.util.Set.of(new SlotRef("cape", 0), new SlotRef("back", 0));
        List<Cell> cells = CaseTable.build(packCounts(), List.of(), occupied::contains, new SlotRef("back", 0)::equals);
        assertEquals(new SlotRef("back", 0), cell(cells, 0, 1).primary());
        assertEquals(List.of(new SlotRef("cape", 0)), cell(cells, 0, 1).strip());
    }

    @Test
    void with_nothing_shown_the_case_shows_its_first_item() {
        java.util.Set<SlotRef> occupied = java.util.Set.of(new SlotRef("back", 0));
        List<Cell> cells = CaseTable.build(packCounts(), List.of(), occupied::contains, ref -> false);
        assertEquals(new SlotRef("back", 0), cell(cells, 0, 1).primary());
    }

    @Test
    void every_slot_is_placed_once() {
        List<Cell> cells = CaseTable.build(packCounts(), List.of(), ref -> false);
        long placed = cells.stream().mapToLong(c -> (c.primary() == null ? 0 : 1) + c.strip().size()).sum();
        assertEquals(packCounts().values().stream().mapToInt(Integer::intValue).sum(), placed);
    }
}
