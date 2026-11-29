package dev.cmh.finery.layout;

import dev.cmh.finery.layout.CaseTable.Cell;
import dev.cmh.finery.layout.CaseTable.SlotRef;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Whether what a slot holds is drawn on the character. In a single-place case only one item is shown, like a radio
 * button: showing one hides the others, and an item equipped there while another is shown stays hidden. Pure Java.
 */
public final class Visibility {
    /** Green: shown. Orange: hidden because another item of its single-place case is shown. Red: hidden. */
    public enum State { GREEN, ORANGE, RED }

    private Visibility() {}

    public static State state(SlotRef ref, Cell cell, Predicate<SlotRef> shown, Predicate<SlotRef> occupied) {
        if (shown.test(ref)) return State.GREEN;
        return cell.exclusive() && !shownOthers(cell, ref, shown, occupied).isEmpty() ? State.ORANGE : State.RED;
    }

    /** The slots whose visibility to switch when the player clicks a slot's bubble. */
    public static List<SlotRef> toggles(Cell cell, SlotRef clicked, Predicate<SlotRef> shown, Predicate<SlotRef> occupied) {
        List<SlotRef> toggles = new ArrayList<>(List.of(clicked));
        if (!shown.test(clicked) && cell.exclusive()) toggles.addAll(shownOthers(cell, clicked, shown, occupied));
        return toggles;
    }

    /** Whether an item just equipped must be hidden: another item of its single-place case is already shown. */
    public static boolean hideOnEquip(Cell cell, SlotRef equipped, Predicate<SlotRef> shown, Predicate<SlotRef> occupied) {
        return cell.exclusive() && shown.test(equipped) && !shownOthers(cell, equipped, shown, occupied).isEmpty();
    }

    static List<SlotRef> shownOthers(Cell cell, SlotRef ref, Predicate<SlotRef> shown, Predicate<SlotRef> occupied) {
        List<SlotRef> slots = new ArrayList<>();
        if (cell.primary() != null) slots.add(cell.primary());
        slots.addAll(cell.strip());
        return slots.stream().filter(s -> !s.equals(ref) && occupied.test(s) && shown.test(s)).toList();
    }
}
