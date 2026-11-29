package dev.emi.trinkets.api.client;

import dev.emi.trinkets.compat.WrappedTrinketInventory;
import dev.emi.trinkets.compat.WrappingTrinketsUtils;
import io.wispforest.accessories.Accessories;
import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import io.wispforest.accessories.api.client.DefaultAccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotReference;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public class TrinketRendererRegistry {
    private static final Map<Item, TrinketRenderer> RENDERERS = new HashMap<>();

    /**
     * Registers a trinket renderer for the provided item
     */
    public static void registerRenderer(Item item, TrinketRenderer trinketRenderer) {
        AccessoriesRendererRegistry.registerRenderer(item,
            () -> new AccessoryRenderer(){
                @Override
                public <M extends LivingEntity> void render(ItemStack stack, SlotReference ref, MatrixStack matrices, EntityModel<M> model, VertexConsumerProvider multiBufferSource, int light, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
                    matrices.push();

                    var reference = WrappingTrinketsUtils.createTrinketsReference(ref);

                    if(reference.isEmpty()) return;

                    trinketRenderer.render(stack, reference.get(), model, matrices, multiBufferSource, light, ref.entity(), limbSwing, limbSwingAmount, partialTicks, ageInTicks, netHeadYaw, headPitch);

                    matrices.pop();
                }

            }
        );

        RENDERERS.put(item, trinketRenderer);
    }

    public static Optional<TrinketRenderer> getRenderer(Item item) {
        return Optional.ofNullable(RENDERERS.get(item)).or(() -> {
            return Optional.ofNullable(AccessoriesRendererRegistry.getRender(item)).flatMap(accessoryRenderer -> {
                if(accessoryRenderer == DefaultAccessoryRenderer.INSTANCE && !Accessories.getConfig().clientData.forceNullRenderReplacement) {
                    return Optional.empty();
                }

                return Optional.of(
                        (stack, ref, contextModel, matrices, vertexConsumers, light, entity, limbAngle, limbDistance, tickDelta, animationProgress, headYaw, headPitch) -> {
                            var slotName = ((WrappedTrinketInventory) ref.inventory()).container.getSlotName();

                            var reference = SlotReference.of(entity, slotName, ref.index());

                            accessoryRenderer.render(stack, reference, matrices, contextModel, vertexConsumers, light, limbAngle, limbDistance, tickDelta, animationProgress, headYaw, headPitch);
                        }
                );
            });
        });
    }
}
