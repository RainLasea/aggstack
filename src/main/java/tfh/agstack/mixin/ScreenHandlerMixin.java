package tfh.agstack.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tfh.agstack.component.AggregatedStackComponent;
import tfh.agstack.component.ModDataComponents;
import tfh.agstack.util.AggregationHelper;

import java.util.Set;

@Mixin(AbstractContainerMenu.class)
public abstract class ScreenHandlerMixin {

    @Shadow
    public abstract ItemStack getCarried();

    @Shadow
    public abstract void setCarried(ItemStack stack);

    @Unique
    private static final Set<Class<?>> DISALLOWED_HANDLERS = Set.of(
            CraftingMenu.class,
            AbstractFurnaceMenu.class,
            BrewingStandMenu.class,
            MerchantMenu.class,
            GrindstoneMenu.class,
            AnvilMenu.class,
            SmithingMenu.class,
            StonecutterMenu.class,
            LoomMenu.class,
            CartographyTableMenu.class
    );

    @Unique
    private boolean isAllowedContainer(AbstractContainerMenu handler) {
        for (Class<?> disallowed : DISALLOWED_HANDLERS) {
            if (disallowed.isInstance(handler)) {
                return false;
            }
        }
        return true;
    }

    @Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
    private void onSlotClick(int slotIndex, int button, ClickType actionType,
                             Player player, CallbackInfo ci) {
        AbstractContainerMenu handler = (AbstractContainerMenu) (Object) this;

        if (slotIndex < 0 || slotIndex >= handler.slots.size()) return;
        Slot slot = handler.getSlot(slotIndex);
        if (!slot.isActive() || slot.isFake() || !slot.mayPickup(player)) return;
        ItemStack stack = slot.getItem();
        ItemStack cursor = getCarried();
        var target = stack.get(ModDataComponents.AGGREGATED_STACK.get());
        var source = cursor.get(ModDataComponents.AGGREGATED_STACK.get());

        if (!(slot.container instanceof Inventory) && !isAllowedContainer(handler)) {
            if (source != null && actionType == ClickType.PICKUP) ci.cancel();
            return;
        }
        // 只处理可存放物品的普通槽位，输出槽和特殊控件由原菜单处理。
        if (stack.isEmpty() || !slot.mayPlace(stack)) return;
        if (actionType == ClickType.QUICK_MOVE && target != null && cursor.isEmpty()) {
            extractPrimary(slot, target, 1, player);
            ci.cancel();
            return;
        }
        if (actionType == ClickType.PICKUP_ALL && button == 0) {
            if (handlePickupAll(slotIndex, player, handler)) ci.cancel();
            return;
        }
        if (actionType != ClickType.PICKUP) return;
        if (button == 1 && target != null && cursor.isEmpty()) {
            extractPrimary(slot, target, Math.ceilDiv(target.getPrimary().getCount(), 2), null);
            ci.cancel();
            return;
        }
        if ((button != 0 && button != 1) || cursor.isEmpty() || !slot.mayPlace(cursor)) return;
        if (target == null && source == null && ItemStack.isSameItemSameComponents(cursor, stack)) return;
        if (!AggregationHelper.canAggregate(stack, cursor)) return;
        var transfer = AggregationHelper.transfer(stack, cursor, button == 1 ? 1 : Integer.MAX_VALUE,
                slot.getMaxStackSize(target == null ? stack : target.getPrimary()));
        if (transfer.moved() > 0 && slot.mayPlace(transfer.destination())) {
            slot.set(transfer.destination());
            setCarried(transfer.remainder());
        }
        ci.cancel();
    }

    @Unique
    private void extractPrimary(Slot slot, AggregatedStackComponent comp, int count, Player recipient) {
        ItemStack primary = comp.getPrimary().copy();
        ItemStack extracted = primary.split(count);
        var remaining = primary.isEmpty() ? comp.removeSubItem(comp.primaryIndex()) : comp.withUpdatedPrimary(primary);
        slot.set(AggregatedStackComponent.createAggregatedStack(remaining));
        if (recipient == null) setCarried(extracted);
        else recipient.getInventory().placeItemBackInInventory(extracted);
    }

    @Unique
    private boolean handlePickupAll(int slotIndex, Player player, AbstractContainerMenu handler) {
        Slot destination = handler.getSlot(slotIndex);
        boolean changed = false;
        for (Slot source : handler.slots) {
            if (source == destination || !source.isActive() || source.isFake() || !source.mayPickup(player)) continue;
            ItemStack stack = destination.getItem();
            ItemStack other = source.getItem();
            if (other.isEmpty() || stack == other || !source.mayPlace(other) || !destination.mayPlace(other)
                    || !AggregationHelper.canAggregate(stack, other)) continue;
            var comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
            int limit = destination.getMaxStackSize(comp == null ? stack : comp.getPrimary());
            var transfer = AggregationHelper.transfer(stack, other, Integer.MAX_VALUE, limit);
            if (transfer.moved() == 0 || !destination.mayPlace(transfer.destination())
                    || (!transfer.remainder().isEmpty() && !source.mayPlace(transfer.remainder()))) continue;
            destination.set(transfer.destination());
            source.set(transfer.remainder());
            changed = true;
        }
        return changed;
    }
}
