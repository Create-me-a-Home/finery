package io.wispforest.tclayer.mixin;

import dev.emi.trinkets.api.TrinketConstants;
import dev.emi.trinkets.compat.WrappingTrinketsUtils;
import io.wispforest.accessories.Accessories;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.stream.Stream;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {

    @Shadow public abstract Item getItem();

    @Shadow public abstract Stream<TagKey<Item>> streamTags();

    @Inject(method = "isIn(Lnet/minecraft/registry/tag/TagKey;)Z", at = @At(value = "HEAD"), cancellable = true)
    private void redirectTags(TagKey<Item> tag, CallbackInfoReturnable<Boolean> cir){
        var namespace = tag.id().getNamespace();

        if(!namespace.equals(Accessories.MODID) && !namespace.equals(TrinketConstants.MOD_ID)) return;

        var path = tag.id().getPath();

        var isInTag = this.getItem().getRegistryEntry().isIn(tag);
        if(namespace.equals(TrinketConstants.MOD_ID)) {
            var filteredPath = WrappingTrinketsUtils.splitGroupInfo(path);

            var accessoryTag = TagKey.of(RegistryKeys.ITEM, new Identifier(Accessories.MODID, WrappingTrinketsUtils.trinketsToAccessories_Slot(filteredPath.left(), filteredPath.right())));

            isInTag = this.getItem().getRegistryEntry().isIn(accessoryTag) || this.getItem().getRegistryEntry().isIn(tag);
        }

//        var filteredPath = TrinketConstants.filterGroup(path);

        var trinketsPath = WrappingTrinketsUtils.accessoriesToTrinkets_Slot(path);

        for (TagKey<Item> itemTagKey : this.streamTags().toList()) {
            var namespace1 = itemTagKey.id().getNamespace();
            var path1 = itemTagKey.id().getPath();

            if((namespace1.equals(TrinketConstants.MOD_ID) && path1.contains(trinketsPath)) || (namespace1.equals(Accessories.MODID) && path1.contains(path))) {
                isInTag = isInTag || this.getItem().getRegistryEntry().isIn(itemTagKey);

                if (isInTag) break;
            }
        }

        if(isInTag) cir.setReturnValue(true);
    }
}
