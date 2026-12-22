package tfh.agstack.api;

import net.minecraft.world.item.ItemStack;
import tfh.agstack.component.AggregatedStackComponent;
import tfh.agstack.component.ModDataComponents;

import tfh.agstack.util.AggregationHelper;

import java.util.List;

public final class AggregatedStackHelper implements AggregatedStackAPI {
    public static final AggregatedStackHelper INSTANCE = new AggregatedStackHelper();

    private AggregatedStackHelper() {}

    @Override
    public boolean isAggregatedStack(ItemStack stack) {
        return stack != null && stack.has(ModDataComponents.AGGREGATED_STACK.get());
    }

    @Override
    public List<ItemStack> getSubItems(ItemStack stack) {
        AggregatedStackComponent comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
        if (comp == null || comp.subItems().isEmpty()) {
            return List.of();
        }
        return comp.subItems().stream().map(ItemStack::copy).toList();
    }

    @Override
    public ItemStack getPrimaryItem(ItemStack stack) {
        AggregatedStackComponent comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
        if (comp == null) {
            return ItemStack.EMPTY;
        }
        return comp.getPrimary().copy();
    }

    @Override
    public boolean setPrimaryItem(ItemStack stack, int index) {
        AggregatedStackComponent comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
        if (comp == null || index < 0 || index >= comp.subItems().size()) {
            return false;
        }
        if (!comp.getSubItem(index).is(stack.getItem())) return false;
        comp.withNewPrimary(index).applyToItemStack(stack);
        return true;
    }

    @Override
    public boolean addSubItem(ItemStack stack, ItemStack subItem) {
        if (stack.isEmpty() || subItem.isEmpty() || isAggregatedStack(subItem)) return false;
        if (!AggregationHelper.canAggregate(stack, subItem)) return false;
        var comp = AggregatedStackComponent.contents(stack);
        var next = comp.addSubItem(subItem);
        if (next == comp) return false;
        next.applyToItemStack(stack);
        return true;
    }

    @Override
    public ItemStack removeSubItem(ItemStack stack, int index) {
        AggregatedStackComponent comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
        if (comp == null) {
            return ItemStack.EMPTY;
        }

        ItemStack removed = comp.getSubItem(index).copy();
        AggregatedStackComponent newComp = comp.removeSubItem(index);

        if (newComp == null) {
            stack.setCount(0);
        } else {
            if (!newComp.getPrimary().is(stack.getItem())) return ItemStack.EMPTY;
            newComp.applyToItemStack(stack);
        }

        return removed;
    }

    @Override
    public int getSubItemCount(ItemStack stack) {
        AggregatedStackComponent comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
        return comp == null ? 0 : comp.getSubItemCount();
    }

    @Override
    public ItemStack createAggregatedStack(ItemStack item) {
        if (item.isEmpty()) return ItemStack.EMPTY;

        return item.copy();
    }
}
