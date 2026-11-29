package dev.cmh.finery.gui;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TabPlacementTest {
    @Test void preserves_default_with_no_overlap() {
        assertEquals(4, TabPlacement.choose(100, 100, List.of(new TabPlacement.Rect(104, 100, 26, 20))));
    }
    @Test void avoids_questlog_button_and_uses_next_free_tab() {
        assertEquals(32, TabPlacement.choose(100, 100, List.of(new TabPlacement.Rect(102, 74, 26, 26))));
    }
    @Test void detects_a_non_widget_element_with_a_narrow_hit_region() {
        assertEquals(32, TabPlacement.chooseByHitTest(100, 100, (x, y) -> x == 129 && y == 99));
    }
    @Test void searches_past_multiple_buttons() {
        assertEquals(60, TabPlacement.choose(100, 100, List.of(new TabPlacement.Rect(102, 74, 26, 26), new TabPlacement.Rect(132, 72, 26, 28))));
    }
}
