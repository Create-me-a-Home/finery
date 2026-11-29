package dev.cmh.finery.mixin;

import dev.cmh.finery.layout.CaseTable.SlotRef;
import dev.cmh.finery.slots.FineryPlayerHandler;
import io.wispforest.accessories.api.AccessoriesCapability;
import io.wispforest.accessories.api.AccessoriesContainer;
import io.wispforest.accessories.client.gui.AccessoriesInternalSlot;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

import static dev.cmh.finery.slots.AccessorySlots.FIRST_ACCESSORY_SLOT;

/**
 * Adds Accessories' slots to the player's inventory menu, after its 46 vanilla slots, on the client and the server
 * alike. The slots are Accessories' own slot class over Accessories' containers: Accessories still decides what
 * goes where and stores everything.
 */
@Mixin(PlayerScreenHandler.class)
public abstract class PlayerScreenHandlerMixin extends ScreenHandler implements FineryPlayerHandler {
    @Unique private static final int OFFSCREEN = -10000;
    @Unique private final List<AccessoriesInternalSlot> finery$slots = new ArrayList<>();
    @Unique private boolean finery$active;
    @Unique private boolean finery$accessoriesFirst;

    protected PlayerScreenHandlerMixin(ScreenHandlerType<?> type, int syncId) {
        super(type, syncId);
    }

    @Override
    public boolean finery$setAccessorySlots(PlayerEntity player, List<SlotRef> refs) {
        AccessoriesCapability capability = AccessoriesCapability.get(player);
        if (capability == null) return false;
        List<AccessoriesInternalSlot> built = new ArrayList<>();
        for (SlotRef ref : refs) {
            AccessoriesContainer container = capability.getContainers().get(ref.slotType());
            if (container == null || ref.index() >= container.getSize()) return false;
            built.add(new AccessoriesInternalSlot(0, container, false, ref.index(), OFFSCREEN, OFFSCREEN));
        }
        ScreenHandlerAccessor self = (ScreenHandlerAccessor) this;
        while (slots.size() > FIRST_ACCESSORY_SLOT) {
            int last = slots.size() - 1;
            slots.remove(last);
            self.finery$getTrackedStacks().remove(last);
            self.finery$getPreviousTrackedStacks().remove(last);
        }
        built.forEach(this::addSlot);
        finery$slots.clear();
        finery$slots.addAll(built);
        finery$active = true;
        return true;
    }

    @Override
    public List<AccessoriesInternalSlot> finery$accessorySlots() {
        return finery$slots;
    }

    @Override
    public boolean finery$active() {
        return finery$active;
    }

    @Override
    public void finery$setAccessoriesFirst(boolean accessoriesFirst) {
        finery$accessoriesFirst = accessoriesFirst;
    }

    /**
     * Shift-click: from an accessory slot to the inventory; from the inventory, into the first free accessory slot
     * that takes the item. In the armour mode a free armour or offhand slot comes first (vanilla handles those and
     * the rest); in the accessories mode, the accessory slots come first.
     */
    @Inject(method = "quickMove", at = @At("HEAD"), cancellable = true)
    private void finery$quickMove(PlayerEntity player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (finery$slots.isEmpty() || index < PlayerScreenHandler.INVENTORY_START) return;
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return;
        ItemStack stack = slot.getStack();
        ItemStack old = stack.copy();
        if (index >= FIRST_ACCESSORY_SLOT) {
            if (!insertItem(stack, PlayerScreenHandler.INVENTORY_START, PlayerScreenHandler.HOTBAR_END, false)) {
                cir.setReturnValue(ItemStack.EMPTY);
                return;
            }
        } else if (index < PlayerScreenHandler.HOTBAR_END) {
            EquipmentSlot equipment = MobEntity.getPreferredEquipmentSlot(stack);
            boolean freeArmor = equipment.getType() == EquipmentSlot.Type.ARMOR && !slots.get(8 - equipment.getEntitySlotId()).hasStack();
            boolean freeOffhand = equipment == EquipmentSlot.OFFHAND && !slots.get(PlayerScreenHandler.OFFHAND_ID).hasStack();
            if ((!finery$accessoriesFirst && (freeArmor || freeOffhand)) || !finery$insertIntoAccessory(stack)) return;
        } else {
            return;
        }
        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        if (stack.getCount() == old.getCount()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        slot.onTakeItem(player, stack);
        cir.setReturnValue(old);
    }

    @Unique
    private boolean finery$insertIntoAccessory(ItemStack stack) {
        for (AccessoriesInternalSlot target : finery$slots) {
            if (!target.hasStack() && target.canInsert(stack)) {
                target.setStack(stack.split(Math.min(stack.getCount(), target.getMaxItemCount(stack))));
                return true;
            }
        }
        return false;
    }

    /** Double-click collecting never takes an equipped accessory. */
    @Inject(method = "canInsertIntoSlot(Lnet/minecraft/item/ItemStack;Lnet/minecraft/screen/slot/Slot;)Z", at = @At("HEAD"), cancellable = true)
    private void finery$noCollectFromAccessories(ItemStack stack, Slot slot, CallbackInfoReturnable<Boolean> cir) {
        if (slot instanceof AccessoriesInternalSlot) cir.setReturnValue(false);
    }
}
