package dev.cmh.finery.layout;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Where each Accessories slot goes on the Finery screen: one case per body part (an Accessories slot group) around
 * the character, whose other slots unfold in a strip, and a row of charms for everything else. Pure Java, no
 * Minecraft classes, so it is unit tested.
 */
public final class SlotLayout {
    /** Body-part groups of Accessories, by column, top to bottom. */
    public static final List<String> LEFT = List.of("head", "chest", "arm");
    public static final List<String> RIGHT = List.of("leg", "feet");
    public static final String CHARM_GROUP = "misc";
    public static final int CHARMS_PER_ROW = 9;
    public static final int VISIBLE_CHARM_ROWS = 2;

    public record GroupInfo(String name, int order, List<String> slotTypes, String icon) {}

    /** A slot of Accessories: its slot type and its index in that type's container. */
    public record SlotRef(String slotType, int index) {}

    /** A body-part case: the slot shown in the case, and the other slots of the group, in strip order. */
    public record Case(String group, String icon, SlotRef primary, List<SlotRef> strip) {}

    public record Layout(List<Case> left, List<Case> right, List<SlotRef> charms) {}

    private SlotLayout() {}

    public static Layout build(List<GroupInfo> groups, Map<String, Integer> slotCounts, Predicate<SlotRef> occupied) {
        Set<String> placed = new HashSet<>();
        List<Case> left = cases(LEFT, groups, slotCounts, occupied, placed);
        List<Case> right = cases(RIGHT, groups, slotCounts, occupied, placed);

        List<SlotRef> charms = new ArrayList<>();
        groups.stream().filter(g -> g.name().equals(CHARM_GROUP)).forEach(g -> charms.addAll(refs(g, slotCounts, placed)));
        groups.stream()
                .filter(g -> !g.name().equals(CHARM_GROUP) && !LEFT.contains(g.name()) && !RIGHT.contains(g.name()))
                .sorted(Comparator.comparingInt(GroupInfo::order))
                .forEach(g -> charms.addAll(refs(g, slotCounts, placed)));
        slotCounts.keySet().stream().filter(t -> !placed.contains(t)).sorted()  // slot types in no group
                .forEach(t -> charms.addAll(refs(new GroupInfo(t, 0, List.of(t), ""), slotCounts, placed)));
        return new Layout(left, right, charms);
    }

    /** The charm rows to show: rows of {@link #CHARMS_PER_ROW}, at most {@link #VISIBLE_CHARM_ROWS} from row {@code scroll}. */
    public static List<List<SlotRef>> charmRows(List<SlotRef> charms, int scroll) {
        List<List<SlotRef>> rows = new ArrayList<>();
        for (int i = 0; i < charms.size(); i += CHARMS_PER_ROW) {
            rows.add(charms.subList(i, Math.min(i + CHARMS_PER_ROW, charms.size())));
        }
        int first = Math.max(0, Math.min(scroll, rows.size() - VISIBLE_CHARM_ROWS));
        return rows.subList(first, Math.min(first + VISIBLE_CHARM_ROWS, rows.size()));
    }

    public static int maxCharmScroll(List<SlotRef> charms) {
        int rows = (charms.size() + CHARMS_PER_ROW - 1) / CHARMS_PER_ROW;
        return Math.max(0, rows - VISIBLE_CHARM_ROWS);
    }

    private static List<Case> cases(List<String> names, List<GroupInfo> groups, Map<String, Integer> slotCounts,
                                    Predicate<SlotRef> occupied, Set<String> placed) {
        List<Case> out = new ArrayList<>();
        for (String name : names) {
            GroupInfo group = groups.stream().filter(g -> g.name().equals(name)).findFirst().orElse(null);
            if (group == null) {
                continue;
            }
            List<SlotRef> refs = refs(group, slotCounts, placed);
            if (refs.isEmpty()) {
                continue;
            }
            SlotRef primary = refs.stream().filter(occupied).findFirst().orElse(refs.get(0));
            List<SlotRef> strip = new ArrayList<>(refs);
            strip.remove(primary);
            out.add(new Case(name, group.icon(), primary, List.copyOf(strip)));
        }
        return out;
    }

    /** The slots of a group, in its slot type order then by index; each slot type is placed once only. */
    private static List<SlotRef> refs(GroupInfo group, Map<String, Integer> slotCounts, Set<String> placed) {
        List<SlotRef> refs = new ArrayList<>();
        for (String type : group.slotTypes()) {
            if (!placed.add(type)) {
                continue;
            }
            for (int i = 0; i < slotCounts.getOrDefault(type, 0); i++) {
                refs.add(new SlotRef(type, i));
            }
        }
        return refs;
    }
}
