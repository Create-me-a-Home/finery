package dev.cmh.finery.item;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.loot.v2.LootTableEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.minecraft.util.Rarity;

/** Finery's own item: the whispering amulet, a charm (data/accessories/tags/items/charm.json). */
public final class FineryItems {
    public static final Item WHISPERING_AMULET = new WhisperingAmuletItem(new Item.Settings().maxCount(1).rarity(Rarity.UNCOMMON));
    /** Fishing treasure: the amulet joins its pool as one more treasure, as rare as a name tag. */
    static final Identifier FISHING_TREASURE = new Identifier("minecraft", "gameplay/fishing/treasure");

    private FineryItems() {}

    public static void register() {
        Registry.register(Registries.ITEM, new Identifier("finery", "whispering_amulet"), WHISPERING_AMULET);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(WHISPERING_AMULET));
        LootTableEvents.MODIFY.register((resources, loot, id, table, source) -> {
            if (source.isBuiltin() && id.equals(FISHING_TREASURE)) {
                table.modifyPools(pool -> pool.with(ItemEntry.builder(WHISPERING_AMULET)));
            }
        });
    }
}
