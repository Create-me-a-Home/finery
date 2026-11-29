package dev.cmh.finery.slots;

import dev.cmh.finery.layout.CaseTable.SlotRef;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AccessorySlotsTest {
    @Test
    void order_is_by_type_name_then_index() {
        assertEquals(List.of(new SlotRef("hat", 0), new SlotRef("ring", 0), new SlotRef("ring", 1)),
                AccessorySlots.order(Map.of("ring", 2, "hat", 1)));
    }

    @Test
    void order_skips_empty_types() {
        assertEquals(List.of(), AccessorySlots.order(Map.of("belt", 0)));
    }
}
