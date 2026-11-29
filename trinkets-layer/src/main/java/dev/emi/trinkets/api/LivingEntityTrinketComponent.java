package dev.emi.trinkets.api;

import dev.emi.trinkets.compat.WrappedTrinketComponent;
import dev.onyxstudios.cca.api.v3.component.sync.AutoSyncedComponent;
import io.wispforest.accessories.api.AccessoriesCapability;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Pair;

public class LivingEntityTrinketComponent extends WrappedTrinketComponent implements AutoSyncedComponent {

    public LivingEntityTrinketComponent(LivingEntity entity) {
        super(entity);
    }

    @Override
    public boolean isEquipped(Predicate<ItemStack> predicate) {
        for (Map.Entry<String, Map<String, TrinketInventory>> group : this.getInventory().entrySet()) {
            for (Map.Entry<String, TrinketInventory> slotType : group.getValue().entrySet()) {
                TrinketInventory inv = slotType.getValue();
                for (int i = 0; i < inv.size(); i++) {
                    if (predicate.test(inv.getStack(i))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    public List<Pair<SlotReference, ItemStack>> getEquipped(Predicate<ItemStack> predicate) {
        List<Pair<SlotReference, ItemStack>> list = new ArrayList<>();
        forEach((slotReference, itemStack) -> {
            if (predicate.test(itemStack)) {
                list.add(new Pair<>(slotReference, itemStack));
            }
        });
        return list;
    }

    @Override
    public void forEach(BiConsumer<SlotReference, ItemStack> consumer) {
        for (Map.Entry<String, Map<String, TrinketInventory>> group : this.getInventory().entrySet()) {
            for (Map.Entry<String, TrinketInventory> slotType : group.getValue().entrySet()) {
                TrinketInventory inv = slotType.getValue();
                for (int i = 0; i < inv.size(); i++) {
                    consumer.accept(new SlotReference(inv, i), inv.getStack(i));
                }
            }
        }
    }

    //--

    @Override
    public boolean shouldSyncWith(ServerPlayerEntity player) {
        return false;
    }
}