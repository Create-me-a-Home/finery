package dev.cmh.finery.layout;

import dev.cmh.finery.layout.SlotLayout.Case;
import dev.cmh.finery.layout.SlotLayout.GroupInfo;
import dev.cmh.finery.layout.SlotLayout.Layout;
import dev.cmh.finery.layout.SlotLayout.SlotRef;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlotLayoutTest {
    /** The groups Accessories 1.0.0-beta.49 ships. */
    static List<GroupInfo> accessoriesGroups() {
        return new ArrayList<>(List.of(
                new GroupInfo("arm", 60, List.of("hand", "ring", "wrist"), "accessories:gui/group/arm"),
                new GroupInfo("chest", 80, List.of("necklace", "cape", "back"), "accessories:gui/group/chest"),
                new GroupInfo("feet", 20, List.of("shoes", "anklet"), "accessories:gui/group/feet"),
                new GroupInfo("head", 100, List.of("hat", "face"), "accessories:gui/group/head"),
                new GroupInfo("leg", 40, List.of("belt"), "accessories:gui/group/leg"),
                new GroupInfo("misc", 120, List.of("charm"), "accessories:gui/group/misc"),
                new GroupInfo("unsorted", 10, List.of(), "accessories:gui/group/unsorted")));
    }

    static Map<String, Integer> oneOfEach() {
        Map<String, Integer> counts = new HashMap<>();
        for (String type : List.of("hand", "ring", "wrist", "necklace", "cape", "back", "shoes", "anklet", "hat", "face", "belt", "charm")) {
            counts.put(type, 1);
        }
        return counts;
    }

    static List<String> names(List<Case> cases) {
        return cases.stream().map(Case::group).toList();
    }

    @Test
    void known_groups_go_to_their_column() {
        Layout layout = SlotLayout.build(accessoriesGroups(), oneOfEach(), ref -> false);
        assertEquals(List.of("head", "chest", "arm"), names(layout.left()));
        assertEquals(List.of("leg", "feet"), names(layout.right()));
        assertEquals("accessories:gui/group/head", layout.left().get(0).icon());
    }

    @Test
    void group_without_slots_is_hidden() {
        Map<String, Integer> counts = oneOfEach();
        counts.put("belt", 0);
        Layout layout = SlotLayout.build(accessoriesGroups(), counts, ref -> false);
        assertEquals(List.of("feet"), names(layout.right()));
    }

    @Test
    void single_slot_group_has_no_strip() {
        Layout layout = SlotLayout.build(accessoriesGroups(), oneOfEach(), ref -> false);
        Case leg = layout.right().get(0);
        assertEquals(new SlotRef("belt", 0), leg.primary());
        assertTrue(leg.strip().isEmpty());
    }

    @Test
    void primary_is_first_occupied() {
        Layout occupied = SlotLayout.build(accessoriesGroups(), oneOfEach(), ref -> ref.equals(new SlotRef("face", 0)));
        Case head = occupied.left().get(0);
        assertEquals(new SlotRef("face", 0), head.primary());
        assertEquals(List.of(new SlotRef("hat", 0)), head.strip());

        Layout empty = SlotLayout.build(accessoriesGroups(), oneOfEach(), ref -> false);
        assertEquals(new SlotRef("hat", 0), empty.left().get(0).primary());
        assertEquals(List.of(new SlotRef("face", 0)), empty.left().get(0).strip());
    }

    @Test
    void ring_amount_expands_strip() {
        Map<String, Integer> counts = oneOfEach();
        counts.put("ring", 2);
        Case arm = SlotLayout.build(accessoriesGroups(), counts, ref -> false).left().get(2);
        assertEquals(new SlotRef("hand", 0), arm.primary());
        assertEquals(List.of(new SlotRef("ring", 0), new SlotRef("ring", 1), new SlotRef("wrist", 0)), arm.strip());
    }

    @Test
    void unknown_group_and_orphan_types_go_to_charms() {
        List<GroupInfo> groups = accessoriesGroups();
        groups.add(new GroupInfo("aether_extra", 50, List.of("aether_ring"), "aether:gui/group"));
        Map<String, Integer> counts = oneOfEach();
        counts.put("aether_ring", 1);
        counts.put("seasonhud:calendarslot", 1);
        Layout layout = SlotLayout.build(groups, counts, ref -> false);
        assertEquals(List.of(new SlotRef("charm", 0), new SlotRef("aether_ring", 0), new SlotRef("seasonhud:calendarslot", 0)),
                layout.charms());
    }

    @Test
    void charm_rows_wrap_and_scroll() {
        List<SlotRef> charms = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            charms.add(new SlotRef("charm", i));
        }
        List<List<SlotRef>> top = SlotLayout.charmRows(charms, 0);
        assertEquals(2, top.size());
        assertEquals(9, top.get(0).size());
        assertEquals(new SlotRef("charm", 9), top.get(1).get(0));

        List<List<SlotRef>> scrolled = SlotLayout.charmRows(charms, 1);
        assertEquals(List.of(9, 7), scrolled.stream().map(List::size).toList());
        assertEquals(new SlotRef("charm", 9), scrolled.get(0).get(0));
    }

    @Test
    void layout_reflects_slot_count_change() {
        Map<String, Integer> counts = oneOfEach();
        assertEquals(2, SlotLayout.build(accessoriesGroups(), counts, ref -> false).left().get(2).strip().size());
        counts.put("ring", 3);
        assertEquals(4, SlotLayout.build(accessoriesGroups(), counts, ref -> false).left().get(2).strip().size());
    }

    @Test
    void every_slot_is_placed_exactly_once() {
        Map<String, Integer> counts = oneOfEach();
        counts.put("ring", 2);
        counts.put("extra", 3);
        Layout layout = SlotLayout.build(accessoriesGroups(), counts, ref -> false);
        List<SlotRef> all = new ArrayList<>(layout.charms());
        for (Case c : layout.left()) { all.add(c.primary()); all.addAll(c.strip()); }
        for (Case c : layout.right()) { all.add(c.primary()); all.addAll(c.strip()); }
        int expected = counts.values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(expected, all.size());
        assertEquals(expected, Set.copyOf(all).size());
    }
}
