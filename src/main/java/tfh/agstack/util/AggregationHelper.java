package tfh.agstack.util;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TieredItem;
import tfh.agstack.component.AggregatedStackComponent;
import tfh.agstack.component.ModDataComponents;
import tfh.agstack.config.ModConfig;

import java.util.ArrayList;

public class AggregationHelper {

    public record Transfer(ItemStack destination, ItemStack remainder, int moved) {}

    private static boolean eligible(ItemStack stack, ModConfig config) {
        var comp = stack.get(ModDataComponents.AGGREGATED_STACK.get());
        if (comp == null) return stack.getMaxStackSize() > 1 && !config.isBlacklisted(stack);
        if (comp.capacity() <= 1) return false;
        for (ItemStack sub : comp.subItems()) {
            if (config.isBlacklisted(sub) || sub.has(ModDataComponents.AGGREGATED_STACK.get())) return false;
        }
        return true;
    }

    public static boolean canAggregate(ItemStack a, ItemStack b) {
        if (a.isEmpty() || b.isEmpty()) return false;
        ModConfig config = ModConfig.get();
        if (!config.enabled || !eligible(a, config) || !eligible(b, config)) return false;

        // 完全相同的物品总是可以聚合
        if (a.getItem() == b.getItem()) return true;

        // 武器不同材质
        if (config.allowWeaponDifferentMaterial && isWeapon(a) && isWeapon(b)) {
            return true;
        }

        // 盔甲不同材质（必须同槽位）
        if (config.allowArmorDifferentMaterial && isArmor(a) && isArmor(b)) {
            ArmorItem armorA = (ArmorItem) a.getItem();
            ArmorItem armorB = (ArmorItem) b.getItem();
            return armorA.getEquipmentSlot() == armorB.getEquipmentSlot();
        }

        return false;
    }

    // 调用前检查物品兼容性。按件移动，只有整组转完才移动源栈的分组索引。
    public static Transfer transfer(ItemStack destination, ItemStack source, int requested, int slotLimit) {
        var target = AggregatedStackComponent.contents(destination);
        var from = AggregatedStackComponent.contents(source);
        int limit = Math.min(slotLimit, Math.min(target.capacity(), from.capacity()));
        int room = Math.min(requested, limit - target.totalCount());
        if (room <= 0) return new Transfer(destination, source, 0);

        int moved = 0;
        int removed = 0;
        var remaining = new ArrayList<ItemStack>();
        for (ItemStack group : from.subItems()) {
            int amount = Math.min(room - moved, group.getCount());
            if (amount > 0) {
                var updated = target.addSubItem(group.copyWithCount(amount));
                if (updated == target) return new Transfer(destination, source, 0);
                target = updated;
                moved += amount;
            }
            if (amount == group.getCount()) removed++;
            else remaining.add(group.copyWithCount(group.getCount() - amount));
        }
        var rest = new AggregatedStackComponent(remaining, Math.max(0, from.primaryIndex() - removed));
        return new Transfer(AggregatedStackComponent.createAggregatedStack(target),
                AggregatedStackComponent.createAggregatedStack(rest), moved);
    }

    /**
     * 判断物品是否为武器（原版工具或剑）。
     * 注：SwordItem 是 TieredItem 的子类，所以只需检查 TieredItem。
     */
    public static boolean isWeapon(ItemStack stack) {
        return stack.getItem() instanceof TieredItem;
    }

    /**
     * 判断物品是否为盔甲。
     */
    public static boolean isArmor(ItemStack stack) {
        return stack.getItem() instanceof ArmorItem;
    }
}