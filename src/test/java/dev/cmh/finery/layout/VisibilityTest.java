package dev.cmh.finery.layout;

import dev.cmh.finery.layout.CaseTable.Cell;
import dev.cmh.finery.layout.CaseTable.SlotRef;
import dev.cmh.finery.layout.Visibility.State;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VisibilityTest {
    static final SlotRef CAPE = new SlotRef("cape", 0);
    static final SlotRef BACK = new SlotRef("back", 0);
    static final SlotRef RING0 = new SlotRef("ring", 0);
    static final SlotRef RING1 = new SlotRef("ring", 1);
    static final Cell CAPE_CASE = new Cell(0, 1, CAPE, List.of(BACK), true);
    static final Cell RING_CASE = new Cell(2, 1, RING0, List.of(RING1), false);
    static final Set<SlotRef> BOTH = Set.of(CAPE, BACK, RING0, RING1);

    @Test
    void shown_item_is_green() {
        assertEquals(State.GREEN, Visibility.state(CAPE, CAPE_CASE, Set.of(CAPE)::contains, BOTH::contains));
    }

    @Test
    void hidden_item_behind_a_shown_one_of_a_single_place_case_is_orange() {
        assertEquals(State.ORANGE, Visibility.state(BACK, CAPE_CASE, Set.of(CAPE)::contains, BOTH::contains));
    }

    @Test
    void hidden_item_with_nothing_shown_is_red() {
        assertEquals(State.RED, Visibility.state(BACK, CAPE_CASE, ref -> false, BOTH::contains));
    }

    @Test
    void hidden_item_of_a_shared_case_is_red_even_with_another_shown() {
        assertEquals(State.RED, Visibility.state(RING1, RING_CASE, Set.of(RING0)::contains, BOTH::contains));
    }

    @Test
    void clicking_an_orange_item_shows_it_and_hides_the_shown_one() {
        assertEquals(List.of(BACK, CAPE), Visibility.toggles(CAPE_CASE, BACK, Set.of(CAPE)::contains, BOTH::contains));
    }

    @Test
    void clicking_a_green_item_hides_only_it() {
        assertEquals(List.of(CAPE), Visibility.toggles(CAPE_CASE, CAPE, Set.of(CAPE)::contains, BOTH::contains));
    }

    @Test
    void clicking_in_a_shared_case_toggles_only_that_slot() {
        assertEquals(List.of(RING1), Visibility.toggles(RING_CASE, RING1, Set.of(RING0)::contains, BOTH::contains));
    }

    @Test
    void item_equipped_where_another_is_shown_is_hidden() {
        assertTrue(Visibility.hideOnEquip(CAPE_CASE, BACK, Set.of(CAPE, BACK)::contains, BOTH::contains));
        assertFalse(Visibility.hideOnEquip(CAPE_CASE, BACK, Set.of(BACK)::contains, BOTH::contains));
        assertFalse(Visibility.hideOnEquip(RING_CASE, RING1, Set.of(RING0, RING1)::contains, BOTH::contains));
    }
}
