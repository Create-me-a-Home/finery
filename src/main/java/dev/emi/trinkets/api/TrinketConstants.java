package dev.emi.trinkets.api;

import dev.emi.trinkets.TrinketSlot;
import dev.emi.trinkets.compat.WrappingTrinketsUtils;
import io.wispforest.accessories.api.slot.SlotReference;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.util.Set;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

public class TrinketConstants {
    public static final String MOD_ID = "trinkets";
    public static final Logger LOGGER = LogManager.getLogger();

    public static boolean isValid(SlotReference slotReference, ItemStack stack){
        var ref = WrappingTrinketsUtils.createTrinketsReference(slotReference);

        if(ref.isEmpty()) return false;

        boolean res = TrinketsApi.evaluatePredicateSet(Set.of(Identifier.tryParse("trinkets:all")), stack, ref.get(), slotReference.entity());
        boolean canInsert = TrinketSlot.canInsert(stack, ref.get(), slotReference.entity());

        return res && canInsert;
    }
}
