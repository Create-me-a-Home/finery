package dev.emi.trinkets.api;

import com.google.common.collect.Maps;
import com.google.common.collect.Multimap;
import dev.emi.trinkets.compat.WrappingTrinketsUtils;
import java.util.Map;
import java.util.UUID;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeModifier;

public class SlotAttributes {
    private static Map<String, UUID> CACHED_UUIDS = Maps.newHashMap();
    private static Map<String, SlotEntityAttribute> CACHED_ATTRIBUTES = Maps.newHashMap();

    /**
     * Adds an Entity Attribute Nodifier for slot count to the provided multimap
     */

    public static void addSlotModifier(Multimap<EntityAttribute, EntityAttributeModifier> map, String slot, UUID uuid, double amount, EntityAttributeModifier.Operation operation) {
        var data = WrappingTrinketsUtils.splitGroupInfo(slot);

        var slotType = WrappingTrinketsUtils.trinketsToAccessories_Slot(data.left(), data.right());

        io.wispforest.accessories.api.attributes.SlotAttribute.addSlotModifier(map, slotType, slotType, uuid, amount, operation);
    }

    public static UUID getUuid(SlotReference ref) {
        String key = ref.inventory().getSlotType().getGroup() + "/" + ref.inventory().getSlotType().getName() + "/" + ref.index();
        CACHED_UUIDS.putIfAbsent(key, UUID.nameUUIDFromBytes(key.getBytes()));
        return CACHED_UUIDS.get(key);
    }

    public static class SlotEntityAttribute extends EntityAttribute {
        public String slot;

        private SlotEntityAttribute(String slot) {
            super("trinkets.slot." + slot, 0);
            this.slot = slot;
        }
    }

    public static class WrappedSlotAttribute extends SlotEntityAttribute {
        private final io.wispforest.accessories.api.attributes.SlotAttribute attribute;

        public WrappedSlotAttribute(io.wispforest.accessories.api.attributes.SlotAttribute attribute){
            super(attribute.slotName());

            this.attribute = attribute;
        }

        @Override
        public double getDefaultValue() {
            return attribute.getDefaultValue();
        }

        @Override
        public boolean isTracked() {
            return attribute.isTracked();
        }

        @Override
        public EntityAttribute setTracked(boolean watch) {
            return attribute.setTracked(watch);
        }

        @Override
        public double clamp(double value) {
            return attribute.clamp(value);
        }

        @Override
        public String getTranslationKey() {
            return attribute.getTranslationKey();
        }
    }
}