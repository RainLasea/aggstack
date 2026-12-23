package tfh.dcstack.api;

import net.minecraft.world.item.ItemStack;
import tfh.dcstack.component.DCStackComponent;
import tfh.dcstack.component.ModDataComponents;

import tfh.dcstack.util.DCStackUtils;

import java.util.List;

public final class DCStackHelper implements DCStackAPI {
    public static final DCStackHelper INSTANCE = new DCStackHelper();

    private DCStackHelper() {}

    @Override
    public boolean isDCStack(ItemStack stack) {
        return stack != null && stack.has(ModDataComponents.DC_STACK.get());
    }

    @Override
    public List<ItemStack> getSubItems(ItemStack stack) {
        DCStackComponent comp = stack.get(ModDataComponents.DC_STACK.get());
        if (comp == null || comp.subItems().isEmpty()) {
            return List.of();
        }
        return comp.subItems().stream().map(ItemStack::copy).toList();
    }

    @Override
    public ItemStack getPrimaryItem(ItemStack stack) {
        DCStackComponent comp = stack.get(ModDataComponents.DC_STACK.get());
        if (comp == null) {
            return ItemStack.EMPTY;
        }
        return comp.getPrimary().copy();
    }

    @Override
    public boolean setPrimaryItem(ItemStack stack, int index) {
        DCStackComponent comp = stack.get(ModDataComponents.DC_STACK.get());
        if (comp == null || index < 0 || index >= comp.subItems().size()) {
            return false;
        }
        if (!comp.getSubItem(index).is(stack.getItem())) return false;
        comp.withNewPrimary(index).applyToItemStack(stack);
        return true;
    }

    @Override
    public boolean addSubItem(ItemStack stack, ItemStack subItem) {
        if (stack.isEmpty() || subItem.isEmpty() || isDCStack(subItem)) return false;
        if (!DCStackUtils.canStack(stack, subItem)) return false;
        var comp = DCStackComponent.contents(stack);
        var next = comp.addSubItem(subItem);
        if (next == comp) return false;
        next.applyToItemStack(stack);
        return true;
    }

    @Override
    public ItemStack removeSubItem(ItemStack stack, int index) {
        DCStackComponent comp = stack.get(ModDataComponents.DC_STACK.get());
        if (comp == null) {
            return ItemStack.EMPTY;
        }

        ItemStack removed = comp.getSubItem(index).copy();
        DCStackComponent newComp = comp.removeSubItem(index);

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
        DCStackComponent comp = stack.get(ModDataComponents.DC_STACK.get());
        return comp == null ? 0 : comp.getSubItemCount();
    }

    @Override
    public ItemStack createDCStack(ItemStack item) {
        if (item.isEmpty()) return ItemStack.EMPTY;

        return item.copy();
    }
}
