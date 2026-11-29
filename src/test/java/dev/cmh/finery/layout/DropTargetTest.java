package dev.cmh.finery.layout;

import dev.cmh.finery.layout.CaseTable.Cell;
import dev.cmh.finery.layout.CaseTable.SlotRef;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DropTargetTest {
    static final SlotRef HAT = new SlotRef("hat", 0);
    static final SlotRef FACE = new SlotRef("face", 0);
    static final SlotRef RING0 = new SlotRef("ring", 0);
    static final SlotRef RING1 = new SlotRef("ring", 1);
    static final SlotRef GLOVES = new SlotRef("hand", 0);
    static final Cell HEAD = new Cell(0, 0, HAT, List.of(FACE), true);
    static final Cell ARM = new Cell(2, 0, GLOVES, List.of(RING0, RING1), true);

    @Test
    void one_free_accepting_slot_is_direct() {
        assertEquals(new DropTarget.Direct(FACE), DropTarget.of(HEAD, FACE::equals, ref -> false));
    }

    @Test
    void two_free_accepting_slots_open_strip() {
        assertEquals(new DropTarget.OpenStrip(Set.of(RING0, RING1)),
                DropTarget.of(ARM, ref -> ref.slotType().equals("ring"), ref -> false));
    }

    @Test
    void all_accepting_slots_occupied_open_strip() {
        assertEquals(new DropTarget.OpenStrip(Set.of(RING0, RING1)),
                DropTarget.of(ARM, ref -> ref.slotType().equals("ring"), ref -> ref.slotType().equals("ring")));
    }

    @Test
    void one_free_among_occupied_accepting_slots_is_direct() {
        assertEquals(new DropTarget.Direct(RING1),
                DropTarget.of(ARM, ref -> ref.slotType().equals("ring"), RING0::equals));
    }

    @Test
    void nothing_accepts_is_none() {
        assertEquals(new DropTarget.None(), DropTarget.of(HEAD, ref -> false, ref -> false));
    }

    @Test
    void single_slot_case_free_is_direct() {
        Cell leg = new Cell(0, 2, new SlotRef("belt", 0), List.of(), false);
        assertEquals(new DropTarget.Direct(new SlotRef("belt", 0)), DropTarget.of(leg, ref -> true, ref -> false));
    }

    @Test
    void empty_cell_is_none() {
        assertEquals(new DropTarget.None(), DropTarget.of(new Cell(0, 2, null, List.of(), false), ref -> true, ref -> false));
    }
}
