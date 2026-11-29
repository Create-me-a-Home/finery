package dev.emi.trinkets.compat;

import com.google.common.collect.Multimap;
import com.mojang.logging.LogUtils;
import dev.emi.trinkets.api.*;
import io.wispforest.accessories.api.AccessoriesAPI;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.data.EntitySlotLoader;
import io.wispforest.accessories.data.SlotGroupLoader;
import io.wispforest.accessories.data.SlotTypeLoader;
import io.wispforest.accessories.endec.NbtMapCarrier;
import io.wispforest.accessories.impl.AccessoriesHolderImpl;
import io.wispforest.accessories.impl.InstanceEndec;
import io.wispforest.endec.Endec;
import io.wispforest.endec.SerializationContext;
import io.wispforest.tclayer.ImmutableDelegatingMap;
import net.fabricmc.fabric.api.util.NbtType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.util.Pair;
import org.slf4j.Logger;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

public abstract class WrappedTrinketComponent implements TrinketComponent {

    private static final Logger LOGGER = LogUtils.getLogger();

    public final LivingEntity entity;

    public WrappedTrinketComponent(LivingEntity entity){
        this.entity = entity;
    }

    @Override
    public LivingEntity getEntity() {
        return entity;
    }

    public AccessoriesCapability capability() {
        return entity.accessoriesCapability();
    }

    @Override
    public Map<String, SlotGroup> getGroups() {
        return TrinketsApi.getEntitySlots(getEntity().getWorld(), getEntity().getType());
    }

    @Override
    public Map<String, Map<String, TrinketInventory>> getInventory() {
        var entity = this.getEntity();

        return ImmutableDelegatingMap.trinketComponentView(
                WrappingTrinketsUtils.getGroupedSlots(entity.getWorld().isClient(), entity.getType()),
                this,
                capability().getContainers(),
                () -> {
                    LOGGER.warn("Unable to get some value leading to an error, here comes the dumping data!");
                    LOGGER.warn("Entity: {}", this.getEntity());
                    LOGGER.warn("Entity Slots: {}", EntitySlotLoader.getEntitySlots(this.getEntity()));
                    LOGGER.warn("Current Containers: {}", this.getEntity().accessoriesCapability().getContainers());
                }
        );
    }

    @Override
    public void update() {}

    @Override
    public void addTemporaryModifiers(Multimap<String, EntityAttributeModifier> modifiers) {
        capability().addTransientSlotModifiers(modifiers);
    }

    @Override
    public void addPersistentModifiers(Multimap<String, EntityAttributeModifier> modifiers) {
        capability().addPersistentSlotModifiers(modifiers);
    }

    @Override
    public void removeModifiers(Multimap<String, EntityAttributeModifier> modifiers) {
        capability().removeSlotModifiers(modifiers);
    }

    @Override
    public void clearModifiers() {
        capability().clearSlotModifiers();
    }

    @Override
    public Multimap<String, EntityAttributeModifier> getModifiers() {
        return capability().getSlotModifiers();
    }

    @Override
    public boolean isEquipped(Predicate<ItemStack> predicate) {
        return capability().isEquipped(predicate);
    }

    @Override
    public List<Pair<SlotReference, ItemStack>> getEquipped(Predicate<ItemStack> predicate) {
        var equipped = capability().getEquipped(predicate);

        return equipped.stream()
                .map(slotResult -> {
                    var reference = WrappingTrinketsUtils.createTrinketsReference(slotResult.reference());

                    return reference.map(slotReference -> new Pair<>(
                            slotReference,
                            slotResult.stack()
                    )).orElse(null);
                })
                .filter(Objects::nonNull)
                .toList();
    }

    @Override
    public void forEach(BiConsumer<SlotReference, ItemStack> consumer) {
        var equipped = capability().getEquipped(stack -> true);

        equipped.forEach(slotResult -> {
            var reference = WrappingTrinketsUtils.createTrinketsReference(slotResult.reference());

            if(reference.isEmpty()) return;

            consumer.accept(
                    reference.get(),
                    slotResult.stack()
            );
        });
    }

    @Override
    public Set<TrinketInventory> getTrackingUpdates() {
        return null;
    }

    @Override
    public void clearCachedModifiers() {
        capability().clearCachedSlotModifiers();
    }

    @Override
    public void readFromNbt(NbtCompound tag) {
        var holder = this.capability().getHolder();
        if(tag.getBoolean("is_accessories_data")) {
            ((AccessoriesHolderImpl)holder)
                    .read(new NbtMapCarrier(tag.getCompound("main_data")), SerializationContext.empty());

            return;
        }

        var dropped = new ArrayList<ItemStack>();

        for (var groupKey : tag.getKeys()) {
            var groupTag = tag.getCompound(groupKey);

            for (var slotKey : groupTag.getKeys()) {
                var slotTag = groupTag.getCompound(slotKey);

                var slotName = WrappingTrinketsUtils.trinketsToAccessories_Slot(Optional.of(groupKey), slotKey);

                var slotType = SlotTypeLoader.getSlotType(this.getEntity().getWorld(), slotName);

                var list = slotTag.getList("Items", NbtType.COMPOUND)
                        .stream()
                        .map(tagEntry -> ItemStack.fromNbt((tagEntry instanceof NbtCompound compoundTag) ? compoundTag : new NbtCompound()))
                        .toList();

                if (slotType == null) {
                    dropped.addAll(list);

                    continue;
                }

                var container = this.capability().getContainer(slotType);

                if (container == null) {
                    dropped.addAll(list);

                    System.out.println("Unable to handle the given slotType as a container did not exist");

                    continue;
                }

                var accessories = container.getAccessories();

                for (var stack : list) {
                    boolean consumedStack = false;

                    for (int i = 0; i < accessories.size() && !consumedStack; i++) {
                        var currentStack = accessories.getStack(i);

                        if (!currentStack.isEmpty()) continue;

                        accessories.setStack(i, stack.copy());

                        consumedStack = true;
                    }

                    if (!consumedStack) {
                        dropped.add(stack.copy());
                    }
                }
            }
        }

        ((AccessoriesHolderImpl) holder).invalidStacks.addAll(dropped);

        var invalidStacks = ((AccessoriesHolderImpl) holder).invalidStacks;

        for (var entryRef : this.capability().getAllEquipped()) {
            if (AccessoriesAPI.canInsertIntoSlot(entryRef.stack(), entryRef.reference())) continue;

            invalidStacks.add(entryRef.stack().copy());

            entryRef.reference().setStack(ItemStack.EMPTY);
        }
    }

    @Override
    public void writeToNbt(NbtCompound tag) {
        var innerCarrier = NbtMapCarrier.of();

        ((AccessoriesHolderImpl)this.capability().getHolder())
                .write(innerCarrier, SerializationContext.empty());

        tag.put("main_data", innerCarrier.compoundTag());
        tag.putBoolean("is_accessories_data", true);
    }
}
