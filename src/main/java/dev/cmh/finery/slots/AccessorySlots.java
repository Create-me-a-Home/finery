package dev.cmh.finery.slots;

import dev.cmh.finery.layout.CaseTable.SlotRef;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The accessory slots Finery adds to the player's inventory menu, after its 46 vanilla slots. Pure Java. */
public final class AccessorySlots {
    /** Index of the first accessory slot in the player's inventory menu (vanilla has 0 to 45). */
    public static final int FIRST_ACCESSORY_SLOT = 46;

    private AccessorySlots() {}

    /** The slots, by slot type name then index: the same order on the client and the server. */
    public static List<SlotRef> order(Map<String, Integer> sizes) {
        List<SlotRef> refs = new ArrayList<>();
        sizes.keySet().stream().sorted().forEach(type -> {
            for (int i = 0; i < sizes.get(type); i++) {
                refs.add(new SlotRef(type, i));
            }
        });
        return refs;
    }
}
