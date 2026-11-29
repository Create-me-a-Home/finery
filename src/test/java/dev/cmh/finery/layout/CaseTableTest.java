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
    void every_slot_is_placed_once() {
        List<Cell> cells = CaseTable.build(packCounts(), List.of(), ref -> false);
        long placed = cells.stream().mapToLong(c -> (c.primary() == null ? 0 : 1) + c.strip().size()).sum();
        assertEquals(packCounts().values().stream().mapToInt(Integer::intValue).sum(), placed);
    }
}
