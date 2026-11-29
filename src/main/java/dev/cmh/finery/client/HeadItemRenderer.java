package dev.cmh.finery.client;

import io.wispforest.accessories.api.client.AccessoriesRendererRegistry;
import io.wispforest.accessories.api.client.AccessoryRenderer;
import io.wispforest.accessories.api.slot.SlotReference;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.HeadFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * Draws a worn accessory the way Minecraft draws an item worn on the head (HeadFeatureRenderer): it follows the head's
 * pivot, turn and tilt. Used for items whose own renderer misplaces them through the Trinkets layer, such as Create's
 * goggles, which drifted off the face when the head tilted.
 */
public final class HeadItemRenderer implements AccessoryRenderer {
    static final HeadItemRenderer INSTANCE = new HeadItemRenderer();
    /** Items drawn natively on the head, when their mod is installed. */
    static final List<Identifier> HEAD_ITEMS = List.of(new Identifier("create", "goggles"));

    private HeadItemRenderer() {}

    /**
     * Once every mod has registered its renderers, Finery's replace theirs. Accessories builds its renderer cache when
     * the resources finish loading, after this (building it here would be too early: entity models are not loaded).
     */
    public static void register() {
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> {
            for (Identifier id : HEAD_ITEMS) {
                Registries.ITEM.getOrEmpty(id).ifPresent(item -> AccessoriesRendererRegistry.registerRenderer(item, () -> INSTANCE));
            }
        });
    }

    @Override
    public <M extends LivingEntity> void render(ItemStack stack, SlotReference reference, MatrixStack matrices, EntityModel<M> model,
                                                VertexConsumerProvider vertexConsumers, int light, float limbSwing, float limbSwingAmount,
                                                float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!(model instanceof BipedEntityModel<?> biped)) return;
        matrices.push();
        biped.head.rotate(matrices);
        HeadFeatureRenderer.translate(matrices, false);
        MinecraftClient.getInstance().getEntityRenderDispatcher().getHeldItemRenderer()
                .renderItem(reference.entity(), stack, ModelTransformationMode.HEAD, false, matrices, vertexConsumers, light);
        matrices.pop();
    }
}
