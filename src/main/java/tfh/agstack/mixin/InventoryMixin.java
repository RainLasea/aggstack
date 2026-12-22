package tfh.agstack.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import tfh.agstack.component.AggregatedStackComponent;
import tfh.agstack.component.ModDataComponents;
import tfh.agstack.config.ModConfig;
import tfh.agstack.util.AggregationHelper;

@Mixin(Inventory.class)
public abstract class InventoryMixin {

    @Inject(method = "removeFromSelected", at = @At("HEAD"), cancellable = true)
    private void agstack$dropSelected(boolean wholeStack, CallbackInfoReturnable<ItemStack> cir) {
        if (wholeStack) return;
        Inventory inventory = (Inventory) (Object) this;
        var comp = inventory.getSelected().get(ModDataComponents.AGGREGATED_STACK.get());
        if (comp == null || comp.isEmpty()) return;
        ItemStack primary = comp.getPrimary().copy();
        ItemStack dropped = primary.split(1);
        var remaining = primary.isEmpty() ? comp.removeSubItem(comp.primaryIndex()) : comp.withUpdatedPrimary(primary);
        inventory.setItem(inventory.selected, AggregatedStackComponent.createAggregatedStack(remaining));
        cir.setReturnValue(dropped);
    }

    @Inject(method = "add(Lnet/minecraft/world/item/ItemStack;)Z",
            at = @At("HEAD"), cancellable = true)
    private void onInsertStack(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        ModConfig config = ModConfig.get();
        if (!config.enabled || !config.autoPickupStack || stack.isEmpty()
                || stack.has(ModDataComponents.AGGREGATED_STACK.get()) || stack.getMaxStackSize() <= 1) return;
        Inventory inv = (Inventory) (Object) this;
        if (inv.player.isCreative() && !config.creativeAutoStack) return;

        int originalCount = stack.getCount();
        // 先补已有聚合槽，再尝试普通槽。同组件的普通栈交给原版合并。
        for (int pass = 0; pass < 2 && !stack.isEmpty(); pass++) {
            for (int i = 0; i < inv.items.size() && !stack.isEmpty(); i++) {
                ItemStack existing = inv.getItem(i);
                if (existing.isEmpty() || existing == stack
                        || existing.has(ModDataComponents.AGGREGATED_STACK.get()) != (pass == 0)
                        || ItemStack.isSameItemSameComponents(existing, stack)
                        || !AggregationHelper.canAggregate(existing, stack)) continue;
                var transfer = AggregationHelper.transfer(existing, stack, stack.getCount(), inv.getMaxStackSize());
                if (transfer.moved() == 0) continue;
                inv.setItem(i, transfer.destination());
                stack.shrink(transfer.moved());
            }
        }
        if (stack.getCount() < originalCount) {
            if (!stack.isEmpty()) inv.add(-1, stack);
            cir.setReturnValue(true);
        }
    }
}
