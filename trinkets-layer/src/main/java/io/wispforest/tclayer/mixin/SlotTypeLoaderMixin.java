package io.wispforest.tclayer.mixin;

import com.google.gson.JsonObject;
import com.llamalad7.mixinextras.sugar.Local;
import dev.emi.trinkets.api.TrinketConstants;
import dev.emi.trinkets.api.TrinketEnums;
import dev.emi.trinkets.compat.WrappingTrinketsUtils;
import dev.emi.trinkets.data.SlotLoader;
import io.wispforest.accessories.api.slot.SlotType;
import io.wispforest.accessories.data.SlotTypeLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.minecraft.util.profiler.Profiler;

@Mixin(SlotTypeLoader.class)
public abstract class SlotTypeLoaderMixin {

    @Unique private final Identifier EMPTY_TEXTURE = new Identifier(TrinketConstants.MOD_ID, "gui/slots/empty.png");

    @Inject(method = "apply(Ljava/util/Map;Lnet/minecraft/resource/ResourceManager;Lnet/minecraft/util/profiler/Profiler;)V", at = @At(value = "INVOKE", target = "Ljava/util/HashMap;<init>()V", shift = At.Shift.AFTER, ordinal = 2))
    private void injectTrinketSpecificSlots(Map<Identifier, JsonObject> data, ResourceManager resourceManager, Profiler profiler, CallbackInfo ci, @Local(name = "builders") HashMap<String, SlotTypeLoader.SlotBuilder> builders){
        for (var groupDataEntry : SlotLoader.INSTANCE.getSlots().entrySet()) {
            var groupData = groupDataEntry.getValue();
            var slots = groupData.slots;

            SlotTypeLoader.SlotBuilder builder;

            for (var entry : slots.entrySet()) {
                var accessoryType = WrappingTrinketsUtils.trinketsToAccessories_Slot(Optional.of(groupDataEntry.getKey()), entry.getKey());
                var slotData = entry.getValue();

                if (builders.containsKey(accessoryType)) {
                    builder = builders.get(accessoryType);

                    var slotsCurrentSize = builder.baseAmount;

                    if(slotsCurrentSize != null && slotData.amount > slotsCurrentSize) {
                        builder.amount(slotData.amount);
                    }
                } else {
                    builder = new SlotTypeLoader.SlotBuilder(accessoryType);

                    if (slotData.amount != -1) builder.amount(slotData.amount);

                    builder.order(slotData.order);

                    var icon = Identifier.tryParse(slotData.icon);

                    if(!EMPTY_TEXTURE.equals(icon)) builder.icon(icon);

                    builder.dropRule(TrinketEnums.convert(TrinketEnums.DropRule.valueOf(slotData.dropRule)));

                    builder.alternativeTranslation("trinkets.slot." + groupDataEntry.getKey() + "." + entry.getKey());

                    builders.put(accessoryType, builder);
                }

                for (String validatorPredicate : slotData.validatorPredicates) {
                    var location = Identifier.tryParse(validatorPredicate);

                    if(location == null) continue;

                    builder.validator(WrappingTrinketsUtils.trinketsToAccessories_Validators(location));
                }
            }
        }
    }
}
